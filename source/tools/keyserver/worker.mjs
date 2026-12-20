// GPBX key server (Cloudflare Worker) — client signature auth + server-side master key.
// POST /v1/key {cert, apk, nonce, ts, proof}; GET /v1/key?... ; GET /k/<cert>/<apk>/<nonce>/<ts>/<proof>
// proof = hex(HMAC-SHA256(AUTH_SECRET, "gpbxb-key-v1|"+nonce+"|"+ts+"|"+cert+"|"+apk))
// wrap = base64(iv(12)||AES-GCM(masterKey)), key = HKDF-SHA256(AUTH_SECRET, salt=nonce, info="gpbxb-key-wrap-v1")
// AAD = "gpbxb-key-v1|"+nonce+"|"+ts+"|"+cert+"|"+apk
const enc = new TextEncoder();
function hexToBytes(h){ const o = new Uint8Array(h.length/2); for (let i=0;i<o.length;i++) o[i]=parseInt(h.substr(i*2,2),16); return o; }
function bytesToHex(b){ return Array.from(b).map(x=>x.toString(16).padStart(2,'0')).join(''); }
function b64(buf){ let s=''; const b=new Uint8Array(buf); for (let i=0;i<b.length;i++) s+=String.fromCharCode(b[i]); return btoa(s); }
function safeEq(a,b){ if (typeof a!=='string'||typeof b!=='string'||a.length!==b.length) return false; let r=0; for (let i=0;i<a.length;i++) r|=a.charCodeAt(i)^b.charCodeAt(i); return r===0; }
function json(obj, status, extra){
  const h = {'content-type':'application/json; charset=utf-8', 'access-control-allow-origin':'*', 'access-control-allow-headers':'content-type', 'cache-control':'no-store'};
  if (extra) Object.assign(h, extra);
  return new Response(JSON.stringify(obj), {status: status||200, headers: h});
}
async function hmacHex(secretHex, msg){
  const k = await crypto.subtle.importKey('raw', hexToBytes(secretHex), {name:'HMAC', hash:'SHA-256'}, false, ['sign']);
  const sig = await crypto.subtle.sign('HMAC', k, enc.encode(msg));
  return bytesToHex(new Uint8Array(sig));
}
async function wrapAes(authHex, nonceHex){
  const ikm = await crypto.subtle.importKey('raw', hexToBytes(authHex), 'HKDF', false, ['deriveKey']);
  return crypto.subtle.deriveKey({name:'HKDF', hash:'SHA-256', salt:hexToBytes(nonceHex), info:enc.encode('gpbxb-key-wrap-v1')}, ikm, {name:'AES-GCM', length:256}, false, ['encrypt']);
}
export default {
  async fetch(req, env){
    const url = new URL(req.url);
    if (req.method === 'OPTIONS') return json({}, 204);
    if (url.pathname === '/v1/health') return json({ok:true, v:'1.2', ts: Math.floor(Date.now()/1000), keyId: env.KEY_ID||'k1'});
    let b;
    if (url.pathname.startsWith('/k/')) {
      const seg = url.pathname.split('/').filter(Boolean);
      if (seg.length !== 6) return json({error:'bad_path'}, 400);
      b = {cert: seg[1], apk: seg[2], nonce: seg[3], ts: seg[4], proof: seg[5]};
    } else if (url.pathname === '/v1/key' && (req.method === 'POST' || req.method === 'GET')) {
      if (req.method === 'GET') {
        b = {cert: url.searchParams.get('cert'), apk: url.searchParams.get('apk'), nonce: url.searchParams.get('nonce'), ts: url.searchParams.get('ts'), proof: url.searchParams.get('proof')};
      } else {
        try { b = await req.json(); } catch (e) { return json({error:'bad_json'}, 400); }
      }
    } else {
      return json({error:'not_found'}, 404);
    }
    const cert = String(b.cert||'').toLowerCase();
    const apk = String(b.apk||'').toLowerCase();
    const nonce = String(b.nonce||'').toLowerCase();
    const ts = Number(b.ts||0);
    const proof = String(b.proof||'').toLowerCase();
    if (cert !== String(env.CERT_SHA256||'').toLowerCase() || cert.length !== 64) return json({error:'cert'}, 403);
    const allowed = String(env.APK_SHA256S||'').toLowerCase().split(',').map(x=>x.trim()).filter(Boolean);
    if (!allowed.length || !allowed.includes(apk)) return json({error:'apk'}, 403);
    if (!/^[0-9a-f]{32,64}$/.test(nonce)) return json({error:'nonce'}, 400);
    const now = Math.floor(Date.now()/1000);
    if (!Number.isFinite(ts) || Math.abs(now - ts) > 120) return json({error:'ts'}, 403);
    const msg = 'gpbxb-key-v1|' + nonce + '|' + ts + '|' + cert + '|' + apk;
    const want = await hmacHex(env.AUTH_SECRET, msg);
    if (!safeEq(want, proof)) return json({error:'proof'}, 403);
    if (env.REPLAY){
      const k = 'n:' + nonce;
      if (await env.REPLAY.get(k)) return json({error:'replay'}, 409);
      await env.REPLAY.put(k, '1', {expirationTtl: 300});
    } else {
      return json({error:'replay_store_missing'}, 500);
    }
    if (!/^[0-9a-f]{64}$/.test(String(env.MASTER_KEY||''))) return json({error:'server_key'}, 500);
    const raw = hexToBytes(String(env.MASTER_KEY).toLowerCase());
    const aes = await wrapAes(String(env.AUTH_SECRET).toLowerCase(), nonce);
    const iv = crypto.getRandomValues(new Uint8Array(12));
    const ct = new Uint8Array(await crypto.subtle.encrypt({name:'AES-GCM', iv, additionalData: enc.encode(msg)}, aes, raw));
    const out = new Uint8Array(12 + ct.length); out.set(iv, 0); out.set(ct, 12);
    return json({v:1, keyId: env.KEY_ID||'k1', nonce, ts, wrap: b64(out)});
  }
};