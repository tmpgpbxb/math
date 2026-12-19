/* 狗屁数学 · 网页版 (静态单页应用) */
(function () {
  'use strict';

  const $ = (sel, root) => (root || document).querySelector(sel);
  const $$ = (sel, root) => Array.from((root || document).querySelectorAll(sel));
  const BASE = '../';
  const DATA = BASE + 'data/';
  const cache = {};

  /* ---- 镜像优先：jsDelivr 等 CDN → GitHub Pages 兜底 ---- */
  const GH_ROOT = 'https://tmpgpbxb.github.io/math/';
  const MIRROR_ROOTS = [
    'https://cdn.jsdelivr.net/gh/tmpgpbxb/math@main/',
    'https://fastly.jsdelivr.net/gh/tmpgpbxb/math@main/',
    'https://gcore.jsdelivr.net/gh/tmpgpbxb/math@main/',
    'https://raw.githubusercontent.com/tmpgpbxb/math/main/'
  ];
  let ASSET_BASE = null;
  function probeOne(base) {
    return new Promise((resolve, reject) => {
      const ctrl = new AbortController();
      const t = setTimeout(() => { try { ctrl.abort(); } catch (e) {} reject(new Error('timeout')); }, 4500);
      fetch(base + 'data/version.json?probe=' + Date.now(), { cache: 'no-store', signal: ctrl.signal })
        .then(r => { clearTimeout(t); if (r.ok) resolve(base); else reject(new Error('HTTP ' + r.status)); })
        .catch(e => { clearTimeout(t); reject(e); });
    });
  }
  const probePromise = (async () => {
    try { ASSET_BASE = await Promise.any(MIRROR_ROOTS.map(probeOne)); }
    catch (e) { ASSET_BASE = GH_ROOT; }
    return ASSET_BASE;
  })();
  function assetCandidates(rel) {
    const clean = String(rel).replace(/^\.\.\//, '').replace(/^\.\//, '').replace(/^\/+/, '');
    const bases = [];
    if (ASSET_BASE) bases.push(ASSET_BASE);
    MIRROR_ROOTS.forEach(b => { if (!bases.includes(b)) bases.push(b); });
    if (!bases.includes(GH_ROOT)) bases.push(GH_ROOT);
    const urls = bases.map(b => b + clean);
    try {
      const local = new URL(BASE + clean, location.href).href;
      if (!urls.includes(local)) urls.push(local);
    } catch (e) {}
    return urls;
  }
  function assetRel(href) {
    if (!href) return null;
    try {
      const abs = new URL(href, location.href);
      const m = abs.href.match(/\/(apk|pdfs|videos)\/([^?#]+)/);
      if (!m) return null;
      const ours = /tmpgpbxb\.github\.io\/math\//.test(abs.href) ||
        /jsdelivr\.net\/gh\/tmpgpbxb\/math@/.test(abs.href) ||
        /raw\.githubusercontent\.com\/tmpgpbxb\/math\//.test(abs.href) ||
        abs.origin === location.origin;
      if (!ours) return null;
      return m[1] + '/' + m[2] + (abs.hash || '');
    } catch (e) { return null; }
  }
  async function firstWorkingAssetUrl(rel) {
    await probePromise;
    const urls = assetCandidates(rel);
    for (const u of urls) {
      try {
        const ctrl = new AbortController();
        const t = setTimeout(() => ctrl.abort(), 4500);
        const r = await fetch(u, { method: 'HEAD', cache: 'no-store', signal: ctrl.signal });
        clearTimeout(t);
        if (r.ok) return u;
      } catch (e) {}
    }
    return urls[urls.length - 1];
  }
  function esc(s) {
    return String(s == null ? '' : s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  }
  async function fetchJSON(path) {
    if (cache[path]) return cache[path];
    await probePromise;
    const rel = String(path).replace(/^\.\.\//, '').replace(/^\.\//, '');
    const urls = assetCandidates(rel);
    let lastErr = null;
    for (const u of urls) {
      try {
        const ctrl = new AbortController();
        const t = setTimeout(() => ctrl.abort(), 12000);
        const res = await fetch(u, { cache: 'no-store', signal: ctrl.signal });
        clearTimeout(t);
        if (!res.ok) throw new Error('HTTP ' + res.status);
        const data = await res.json();
        cache[path] = data;
        return data;
      } catch (e) { lastErr = e; }
    }
    throw (lastErr || new Error('加载失败'));
  }
  let toastTimer;
  function toast(msg) {
    let t = $('.toast');
    if (!t) { t = document.createElement('div'); t.className = 'toast'; document.body.appendChild(t); }
    t.textContent = msg;
    t.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => t.classList.remove('show'), 1900);
  }

  /* ---------------- modal ---------------- */
  function openModal(title) {
    $('#modalTitle').textContent = title || '';
    const body = $('#modalBody');
    body.innerHTML = '';
    $('#modal').classList.remove('hidden');
    document.body.style.overflow = 'hidden';
    return body;
  }
  function closeModal() {
    $('#modal').classList.add('hidden');
    document.body.style.overflow = '';
  }
  document.addEventListener('click', e => {
    if (e.target.closest('[data-close]')) closeModal();
  });
  document.addEventListener('keydown', e => { if (e.key === 'Escape') closeModal(); });

  /* ---------------- router ---------------- */
  const VIEWS = ['home', 'board', 'practice', 'video', 'books', 'knowledge', 'exercises'];
  let current = 'home';
  function showView(name, push) {
    if (!VIEWS.includes(name)) name = 'home';
    current = name;
    $$('.view').forEach(v => v.classList.toggle('active', v.id === 'view-' + name));
    $$('.tab').forEach(t => t.classList.toggle('active', t.dataset.view === name));
    if (name === 'board') setTimeout(() => Board.resize(), 30);
    const at = document.querySelector('.tab.active');
    if (at && at.scrollIntoView) { try { at.scrollIntoView({ block: 'nearest', inline: 'center' }); } catch (e) {} }
    if (push !== false) {
      try { history.replaceState(null, '', '#' + name); } catch (e) {}
    }
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }
  document.addEventListener('click', e => {
    const dv = e.target.closest('[data-view]');
    if (dv) { showView(dv.dataset.view); }
  });
  window.addEventListener('hashchange', () => {
    const h = location.hash.replace('#', '');
    if (VIEWS.includes(h) && h !== current) showView(h, false);
  });

  /* ============================================================
     数学画板
     ============================================================ */
  const Board = (function () {
    const TYPES = { SEG: 'seg', LINE: 'line', RAY: 'ray', CIRCLE: 'circle', POLY: 'poly', ANGLE: 'angle', PAR: 'par', PERP: 'perp' };
    const TOOLS = [
      ['point', '点'], ['segment', '线段'], ['line', '直线'], ['ray', '射线'], ['circle', '圆'],
      ['triangle', '三角形'], ['angle', '角'], ['midpoint', '中点'], ['parallel', '平行'], ['perp', '垂直'],
      ['move', '移动'], ['delete', '删除']
    ];
    const S = {
      mode: 'point', pts: [], shapes: [], pending: [], refShape: -1, nextName: 0,
      undo: [], redo: [], scale: 48, ox: 0, oy: 0, snapGrid: true,
      down: null, cur: null, pressing: false, moved: false, draggingPoint: false, panning: false,
      dragCreate: false, dragIndex: -1, dragUndoSaved: false, green: false,
      canvas: null, ctx: null, w: 0, h: 0, dpr: 1, inited: false
    };

    function sx(x) { return S.ox + x * S.scale; }
    function sy(y) { return S.oy - y * S.scale; }
    function wx(x) { return (x - S.ox) / S.scale; }
    function wy(y) { return (S.oy - y) / S.scale; }
    function snap(v) { return S.snapGrid ? Math.round(v * 2) / 2 : v; }
    function len(a, b) { return Math.hypot(a.x - b.x, a.y - b.y); }
    function angleAt(v, a, b) {
      let a1 = Math.atan2(a.y - v.y, a.x - v.x), a2 = Math.atan2(b.y - v.y, b.x - v.x);
      let d = Math.abs(a1 - a2); if (d > Math.PI) d = 2 * Math.PI - d;
      return d * 180 / Math.PI;
    }
    function pal() {
      return S.green
        ? { main: '#2e7d32', aux: '#1b5e20', accent: '#1b5e20', pending: 'rgba(46,125,50,.55)' }
        : { main: '#005fb8', aux: '#7b1fa2', accent: '#2e7d32', pending: 'rgba(0,95,184,.55)' };
    }
    function nameFor(i) { const c = String.fromCharCode(65 + (i % 26)); const r = Math.floor(i / 26); return r ? c + r : c; }

    function snapshot() {
      return {
        pts: S.pts.map(p => ({ x: p.x, y: p.y, name: p.name })),
        shapes: S.shapes.map(s => ({ t: s.t, p: s.p.slice() })),
        nextName: S.nextName, scale: S.scale, ox: S.ox, oy: S.oy
      };
    }
    function saveUndo() {
      S.undo.push(snapshot());
      if (S.undo.length > 80) S.undo.shift();
      S.redo = [];
    }
    function restore(s) {
      S.pts = s.pts.map(p => ({ x: p.x, y: p.y, name: p.name }));
      S.shapes = s.shapes.map(x => ({ t: x.t, p: x.p.slice() }));
      S.nextName = s.nextName; S.scale = s.scale; S.ox = s.ox; S.oy = s.oy;
      S.pending = []; S.refShape = -1;
    }
    function undo() { if (!S.undo.length) return; S.redo.push(snapshot()); restore(S.undo.pop()); draw(); }
    function redo() { if (!S.redo.length) return; S.undo.push(snapshot()); restore(S.redo.pop()); draw(); }
    function clearAll() { saveUndo(); S.pts = []; S.shapes = []; S.pending = []; S.refShape = -1; S.nextName = 0; draw(); }
    function zoomBy(f) { S.scale = Math.max(18, Math.min(140, S.scale * f)); draw(); }
    function setMode(m) { S.mode = m; S.pending = []; S.refShape = -1; $$('#boardTools .tool').forEach(b => b.classList.toggle('active', b.dataset.mode === m)); draw(); }

    function pointAt(x, y) {
      let best = -1, bestD = 26;
      for (let i = 0; i < S.pts.length; i++) {
        const p = S.pts[i];
        const d = Math.hypot(sx(p.x) - x, sy(p.y) - y);
        if (d < bestD) { bestD = d; best = i; }
      }
      return best;
    }
    function distToSeg(px, py, ax, ay, bx, by) {
      const dx = bx - ax, dy = by - ay, l2 = dx * dx + dy * dy;
      if (l2 === 0) return Math.hypot(px - ax, py - ay);
      let t = ((px - ax) * dx + (py - ay) * dy) / l2;
      t = Math.max(0, Math.min(1, t));
      return Math.hypot(px - (ax + t * dx), py - (ay + t * dy));
    }
    function distToLine(px, py, ax, ay, bx, by) {
      const dx = bx - ax, dy = by - ay, l = Math.hypot(dx, dy);
      if (!l) return 1e9;
      return Math.abs((px - ax) * dy - (py - ay) * dx) / l;
    }
    function shapeAt(x, y) {
      for (let i = S.shapes.length - 1; i >= 0; i--) {
        const sh = S.shapes[i];
        if (sh.p.some(id => id < 0 || id >= S.pts.length)) continue;
        const P = id => S.pts[id];
        if (sh.t === TYPES.SEG) {
          const a = P(sh.p[0]), b = P(sh.p[1]);
          if (distToSeg(x, y, sx(a.x), sy(a.y), sx(b.x), sy(b.y)) < 16) return i;
        } else if (sh.t === TYPES.LINE || sh.t === TYPES.RAY) {
          const a = P(sh.p[0]), b = P(sh.p[1]);
          if (distToLine(x, y, sx(a.x), sy(a.y), sx(b.x), sy(b.y)) < 16) return i;
        } else if (sh.t === TYPES.PAR || sh.t === TYPES.PERP) {
          const a = P(sh.p[0]), b = P(sh.p[1]), c = P(sh.p[2]);
          let dx = b.x - a.x, dy = b.y - a.y;
          if (sh.t === TYPES.PERP) { dx = -(b.y - a.y); dy = b.x - a.x; }
          const l = Math.hypot(dx, dy) * S.scale;
          if (l && Math.abs((x - sx(c.x)) * dy + (y - sy(c.y)) * dx) / l < 16) return i;
        } else if (sh.t === TYPES.CIRCLE) {
          const a = P(sh.p[0]), b = P(sh.p[1]);
          if (Math.abs(Math.hypot(sx(a.x) - x, sy(a.y) - y) - len(a, b) * S.scale) < 16) return i;
        } else if (sh.t === TYPES.POLY) {
          for (let j = 0; j < sh.p.length; j++) {
            const a = P(sh.p[j]), b = P(sh.p[(j + 1) % sh.p.length]);
            if (distToSeg(x, y, sx(a.x), sy(a.y), sx(b.x), sy(b.y)) < 16) return i;
          }
        } else if (sh.t === TYPES.ANGLE) {
          const a = P(sh.p[0]), v = P(sh.p[1]), b = P(sh.p[2]);
          if (distToSeg(x, y, sx(v.x), sy(v.y), sx(a.x), sy(a.y)) < 16 ||
              distToSeg(x, y, sx(v.x), sy(v.y), sx(b.x), sy(b.y)) < 16) return i;
        }
      }
      return -1;
    }
    function addPoint(px, py) {
      const ex = pointAt(px, py);
      if (ex >= 0) return ex;
      S.pts.push({ x: snap(wx(px)), y: snap(wy(py)), name: nameFor(S.nextName++) });
      return S.pts.length - 1;
    }

    function handleTap(x, y) {
      const M = S.mode;
      if (M === 'move') return;
      if (M === 'delete') {
        const pi = pointAt(x, y);
        if (pi >= 0) {
          saveUndo();
          S.shapes = S.shapes.filter(sh => !sh.p.includes(pi));
          S.pts.splice(pi, 1);
          S.shapes.forEach(sh => { sh.p = sh.p.map(id => id > pi ? id - 1 : id); });
          S.pending = []; S.refShape = -1; draw(); return;
        }
        const si = shapeAt(x, y);
        if (si >= 0) { saveUndo(); S.shapes.splice(si, 1); draw(); }
        return;
      }
      if (M === 'point') { saveUndo(); addPoint(x, y); draw(); return; }
      if (M === 'midpoint') {
        const i = pointAt(x, y);
        if (i < 0) return;
        if (!S.pending.length) { S.pending = [i]; draw(); return; }
        const j = S.pending[0];
        if (j === i) return;
        saveUndo();
        const a = S.pts[j], b = S.pts[i];
        S.pts.push({ x: snap((a.x + b.x) / 2), y: snap((a.y + b.y) / 2), name: nameFor(S.nextName++) });
        S.pending = []; draw(); return;
      }
      if (M === 'parallel' || M === 'perp') {
        if (S.refShape < 0) {
          const si = shapeAt(x, y);
          if (si >= 0 && S.shapes[si].p.length >= 2) { S.refShape = si; draw(); }
          return;
        }
        const ref = S.shapes[S.refShape];
        saveUndo();
        const c = addPoint(x, y);
        S.shapes.push({ t: M === 'parallel' ? TYPES.PAR : TYPES.PERP, p: [ref.p[0], ref.p[1], c] });
        S.refShape = -1; S.pending = []; draw(); return;
      }
      if (M === 'triangle' || M === 'angle') {
        const ex = pointAt(x, y);
        if (ex >= 0 && S.pending.includes(ex)) return;
        saveUndo();
        const i = addPoint(x, y);
        S.pending.push(i);
        if (S.pending.length === 3) {
          S.shapes.push({ t: M === 'triangle' ? TYPES.POLY : TYPES.ANGLE, p: S.pending.slice() });
          S.pending = [];
        }
        draw(); return;
      }
      // 2-point shapes
      const ex = pointAt(x, y);
      if (S.pending.length && S.pending[0] === ex) return;
      saveUndo();
      const i = addPoint(x, y);
      S.pending.push(i);
      if (S.pending.length === 2) {
        const map = { segment: TYPES.SEG, line: TYPES.LINE, ray: TYPES.RAY, circle: TYPES.CIRCLE };
        S.shapes.push({ t: map[M], p: S.pending.slice() });
        S.pending = [];
      }
      draw();
    }

    function createByDrag(x1, y1, x2, y2) {
      const M = S.mode;
      if (!['segment', 'line', 'ray', 'circle'].includes(M)) return;
      saveUndo();
      let a;
      if (S.pending.length) a = S.pending[0];
      else a = addPoint(x1, y1);
      S.pts.push({ x: snap(wx(x2)), y: snap(wy(y2)), name: nameFor(S.nextName++) });
      const b = S.pts.length - 1;
      const map = { segment: TYPES.SEG, line: TYPES.LINE, ray: TYPES.RAY, circle: TYPES.CIRCLE };
      S.shapes.push({ t: map[M], p: [a, b] });
      S.pending = []; S.refShape = -1;
    }

    function drawInfinite(ctx, a, b, ray, paint) {
      const dx = b.x - a.x, dy = b.y - a.y;
      const L = Math.hypot(dx, dy);
      if (L < 1e-6) return;
      const k = 2000 * S.scale / L;
      ctx.beginPath();
      if (ray) {
        ctx.moveTo(sx(a.x), sy(a.y));
        ctx.lineTo(sx(a.x) + dx * k, sy(a.y) - dy * k);
      } else {
        ctx.moveTo(sx(a.x) - dx * k, sy(a.y) + dy * k);
        ctx.lineTo(sx(a.x) + dx * k, sy(a.y) - dy * k);
      }
      ctx.strokeStyle = paint.color;
      ctx.lineWidth = paint.width;
      ctx.setLineDash(paint.dash || []);
      ctx.stroke();
      ctx.setLineDash([]);
    }

    function drawShape(ctx, sh) {
      const P = id => S.pts[id];
      if (sh.p.some(id => id < 0 || id >= S.pts.length)) return;
      const palC = pal();
      const blue = { color: palC.main, width: 2.4, dash: [] };
      const aux = { color: palC.aux, width: 2, dash: [7, 5] };
      ctx.font = '12px "Noto Sans SC", system-ui, sans-serif';
      ctx.fillStyle = '#43474e';
      if (sh.t === TYPES.SEG) {
        const a = P(sh.p[0]), b = P(sh.p[1]);
        ctx.beginPath(); ctx.moveTo(sx(a.x), sy(a.y)); ctx.lineTo(sx(b.x), sy(b.y));
        ctx.strokeStyle = blue.color; ctx.lineWidth = blue.width; ctx.stroke();
        ctx.fillText(len(a, b).toFixed(2), (sx(a.x) + sx(b.x)) / 2 + 4, (sy(a.y) + sy(b.y)) / 2 - 5);
      } else if (sh.t === TYPES.LINE || sh.t === TYPES.RAY) {
        drawInfinite(ctx, P(sh.p[0]), P(sh.p[1]), sh.t === TYPES.RAY, blue);
      } else if (sh.t === TYPES.CIRCLE) {
        const a = P(sh.p[0]), b = P(sh.p[1]), r = len(a, b) * S.scale;
        ctx.beginPath(); ctx.arc(sx(a.x), sy(a.y), r, 0, Math.PI * 2);
        ctx.strokeStyle = blue.color; ctx.lineWidth = blue.width; ctx.stroke();
        ctx.fillText('r=' + len(a, b).toFixed(2), sx(a.x) - 16, sy(a.y) - r - 6);
      } else if (sh.t === TYPES.POLY) {
        ctx.beginPath();
        sh.p.forEach((id, i) => { const p = P(id); if (i === 0) ctx.moveTo(sx(p.x), sy(p.y)); else ctx.lineTo(sx(p.x), sy(p.y)); });
        ctx.closePath(); ctx.strokeStyle = blue.color; ctx.lineWidth = blue.width; ctx.stroke();
        let area = 0;
        for (let i = 0; i < sh.p.length; i++) {
          const a = P(sh.p[i]), b = P(sh.p[(i + 1) % sh.p.length]);
          area += a.x * b.y - b.x * a.y;
        }
        area = Math.abs(area) / 2;
        let cx = 0, cy = 0; sh.p.forEach(id => { cx += P(id).x; cy += P(id).y; });
        cx /= sh.p.length; cy /= sh.p.length;
        ctx.fillStyle = palC.accent;
        ctx.fillText('S=' + area.toFixed(2), sx(cx) - 12, sy(cy) + 4);
      } else if (sh.t === TYPES.ANGLE) {
        const a = P(sh.p[0]), v = P(sh.p[1]), b = P(sh.p[2]);
        ctx.beginPath(); ctx.moveTo(sx(v.x), sy(v.y)); ctx.lineTo(sx(a.x), sy(a.y));
        ctx.moveTo(sx(v.x), sy(v.y)); ctx.lineTo(sx(b.x), sy(b.y));
        ctx.strokeStyle = blue.color; ctx.lineWidth = blue.width; ctx.stroke();
        const a1 = Math.atan2(a.y - v.y, a.x - v.x), a2 = Math.atan2(b.y - v.y, b.x - v.x);
        let diff = a2 - a1; while (diff > Math.PI) diff -= 2 * Math.PI; while (diff < -Math.PI) diff += 2 * Math.PI;
        ctx.beginPath(); ctx.arc(sx(v.x), sy(v.y), 22, -a1, -a1 - diff, diff > 0);
        ctx.strokeStyle = palC.accent; ctx.lineWidth = 1.8; ctx.stroke();
        ctx.fillStyle = palC.accent;
        ctx.fillText(angleAt(v, a, b).toFixed(1) + '°', sx(v.x) + 26, sy(v.y) - 14);
      } else if (sh.t === TYPES.PAR || sh.t === TYPES.PERP) {
        const a = P(sh.p[0]), b = P(sh.p[1]), c = P(sh.p[2]);
        let dx = b.x - a.x, dy = b.y - a.y;
        if (sh.t === TYPES.PERP) { dx = -(b.y - a.y); dy = b.x - a.x; }
        const L = Math.hypot(dx, dy);
        if (L < 1e-6) return;
        const k = 2000 * S.scale / L;
        ctx.beginPath();
        ctx.moveTo(sx(c.x) - dx * k, sy(c.y) + dy * k);
        ctx.lineTo(sx(c.x) + dx * k, sy(c.y) - dy * k);
        ctx.strokeStyle = aux.color; ctx.lineWidth = aux.width; ctx.setLineDash(aux.dash); ctx.stroke(); ctx.setLineDash([]);
      }
    }

    function drawPreview(ctx) {
      const M = S.mode;
      if (!S.pressing && !S.pending.length) return;
      if (!S.cur) return;
      const start = S.pending.length ? S.pts[S.pending[S.pending.length - 1]] : { x: wx(S.down.x), y: wy(S.down.y) };
      const cur = { x: wx(S.cur.x), y: wy(S.cur.y) };
      const dashed = { color: '#7e8796', width: 1.6, dash: [6, 5] };
      ctx.font = '12px system-ui, sans-serif';
      if (M === 'segment' && (S.pressing || S.dragCreate)) {
        drawInfinite(ctx, start, cur, false, { color: 'transparent', width: 0 });
        ctx.beginPath(); ctx.moveTo(sx(start.x), sy(start.y)); ctx.lineTo(sx(cur.x), sy(cur.y));
        ctx.strokeStyle = dashed.color; ctx.lineWidth = dashed.width; ctx.setLineDash(dashed.dash); ctx.stroke(); ctx.setLineDash([]);
      } else if ((M === 'line' || M === 'ray') && (S.pressing || S.dragCreate)) {
        drawInfinite(ctx, start, cur, M === 'ray', dashed);
      } else if (M === 'circle' && (S.pressing || S.dragCreate)) {
        ctx.beginPath(); ctx.arc(sx(start.x), sy(start.y), len(start, cur) * S.scale, 0, Math.PI * 2);
        ctx.strokeStyle = dashed.color; ctx.lineWidth = dashed.width; ctx.setLineDash(dashed.dash); ctx.stroke(); ctx.setLineDash([]);
      } else if (M === 'angle' && S.pending.length === 2 && S.pressing) {
        const a = S.pts[S.pending[0]], v = S.pts[S.pending[1]];
        ctx.beginPath();
        ctx.moveTo(sx(v.x), sy(v.y)); ctx.lineTo(sx(a.x), sy(a.y));
        ctx.moveTo(sx(v.x), sy(v.y)); ctx.lineTo(sx(cur.x), sy(cur.y));
        ctx.strokeStyle = dashed.color; ctx.lineWidth = dashed.width; ctx.setLineDash(dashed.dash); ctx.stroke(); ctx.setLineDash([]);
      }
    }

    function draw() {
      const ctx = S.ctx;
      if (!ctx) return;
      ctx.setTransform(S.dpr, 0, 0, S.dpr, 0, 0);
      ctx.clearRect(0, 0, S.w, S.h);
      // grid
      ctx.strokeStyle = getComputedStyle(document.body).getPropertyValue('--outline-variant').trim() || '#e3e7ef';
      ctx.lineWidth = 1;
      ctx.beginPath();
      const step = S.scale;
      for (let x = ((S.ox % step) + step) % step; x < S.w; x += step) { ctx.moveTo(x, 0); ctx.lineTo(x, S.h); }
      for (let y = ((S.oy % step) + step) % step; y < S.h; y += step) { ctx.moveTo(0, y); ctx.lineTo(S.w, y); }
      ctx.stroke();
      // axes
      ctx.strokeStyle = '#9aa1ae'; ctx.lineWidth = 1.4;
      ctx.beginPath(); ctx.moveTo(0, S.oy); ctx.lineTo(S.w, S.oy); ctx.moveTo(S.ox, 0); ctx.lineTo(S.ox, S.h); ctx.stroke();
      // shapes
      S.shapes.forEach(sh => drawShape(ctx, sh));
      // pending highlights
      S.pending.forEach(id => {
        const p = S.pts[id]; if (!p) return;
        ctx.beginPath(); ctx.arc(sx(p.x), sy(p.y), 12, 0, Math.PI * 2);
        ctx.strokeStyle = pal().pending; ctx.lineWidth = 2; ctx.stroke();
      });
      drawPreview(ctx);
      // delete mode rings
      if (S.mode === 'delete') {
        ctx.strokeStyle = 'rgba(186,26,26,.5)'; ctx.lineWidth = 1.5;
        S.pts.forEach(p => { ctx.beginPath(); ctx.arc(sx(p.x), sy(p.y), 14, 0, Math.PI * 2); ctx.stroke(); });
      }
      // points
      S.pts.forEach(p => {
        ctx.beginPath(); ctx.arc(sx(p.x), sy(p.y), 5.5, 0, Math.PI * 2);
        ctx.fillStyle = pal().main; ctx.fill();
        ctx.beginPath(); ctx.arc(sx(p.x), sy(p.y), 2.2, 0, Math.PI * 2);
        ctx.fillStyle = '#fff'; ctx.fill();
        ctx.fillStyle = '#1a1c20'; ctx.font = 'bold 12px "Noto Sans SC", system-ui, sans-serif';
        ctx.fillText(p.name, sx(p.x) + 8, sy(p.y) - 8);
      });
      if (!S.pts.length && !S.shapes.length) {
        ctx.fillStyle = '#73777f';
        ctx.font = '14px "Noto Sans SC", system-ui, sans-serif';
        ctx.textAlign = 'center';
        ctx.fillText('点一下或按住拖动画图：点 / 线段 / 直线 / 圆 / 三角形…', S.w / 2, S.h / 2 - 26);
        ctx.fillText('选「移动」可拖动顶点、拖动空白处平移画布', S.w / 2, S.h / 2 + 2);
        ctx.textAlign = 'left';
      }
    }

    function pos(e) {
      const r = S.canvas.getBoundingClientRect();
      return { x: e.clientX - r.left, y: e.clientY - r.top };
    }
    function onDown(e) {
      e.preventDefault();
      S.canvas.setPointerCapture && S.canvas.setPointerCapture(e.pointerId);
      const p = pos(e);
      S.down = { ...p }; S.cur = { ...p };
      S.pressing = true; S.moved = false; S.draggingPoint = false; S.panning = false;
      S.dragCreate = false; S.dragIndex = -1; S.dragUndoSaved = false;
      if (S.mode === 'move') {
        const hit = pointAt(p.x, p.y);
        if (hit >= 0) { S.draggingPoint = true; S.dragIndex = hit; }
      }
    }
    function onMove(e) {
      if (!S.pressing) return;
      e.preventDefault();
      const p = pos(e);
      S.cur = { ...p };
      if (!S.moved && Math.hypot(p.x - S.down.x, p.y - S.down.y) > 8) {
        S.moved = true;
        if (S.mode === 'move' && !S.draggingPoint) S.panning = true;
        if (['segment', 'line', 'ray', 'circle'].includes(S.mode)) S.dragCreate = true;
      }
      if (S.draggingPoint && S.dragIndex >= 0) {
        if (!S.dragUndoSaved) { saveUndo(); S.dragUndoSaved = true; }
        const pt = S.pts[S.dragIndex];
        pt.x = snap(wx(p.x)); pt.y = snap(wy(p.y));
      } else if (S.panning) {
        S.ox += p.x - S.down.x; S.oy += p.y - S.down.y;
        S.down = { ...p };
      }
      if (S.draggingPoint || S.panning || S.dragCreate || (S.pending.length && S.pressing)) draw();
    }
    function onUp(e) {
      if (!S.pressing) return;
      S.pressing = false;
      const p = pos(e);
      S.cur = { ...p };
      if (S.draggingPoint) { S.draggingPoint = false; }
      else if (S.panning) { S.panning = false; }
      else if (S.dragCreate && S.moved) { createByDrag(S.down.x, S.down.y, p.x, p.y); }
      else if (!S.moved) { handleTap(p.x, p.y); }
      S.dragCreate = false; S.dragIndex = -1;
      draw();
    }
    function onCancel() { S.pressing = false; S.dragCreate = false; S.draggingPoint = false; S.panning = false; draw(); }

    function resize() {
      if (!S.canvas) return;
      const st = S.canvas.parentElement;
      const w = st.clientWidth, h = st.clientHeight;
      if (!w || !h) return;
      const dpr = window.devicePixelRatio || 1;
      S.w = w; S.h = h; S.dpr = dpr;
      S.canvas.width = Math.round(w * dpr);
      S.canvas.height = Math.round(h * dpr);
      if (!S.inited) { S.ox = w / 2; S.oy = h / 2; S.inited = true; }
      else { S.ox = Math.max(20, Math.min(w - 20, S.ox)); S.oy = Math.max(20, Math.min(h - 20, S.oy)); }
      draw();
    }

    function init() {
      S.canvas = $('#boardCanvas');
      if (!S.canvas) return;
      S.ctx = S.canvas.getContext('2d');
      // tool buttons
      const tb = $('#boardTools');
      tb.innerHTML = TOOLS.map(([m, n]) => `<button class="tool${m === 'point' ? ' active' : ''}" data-mode="${m}">${n}</button>`).join('');
      tb.addEventListener('click', e => {
        const b = e.target.closest('.tool'); if (!b) return;
        setMode(b.dataset.mode);
        const hints = { angle: '角：依次点 A、顶点、B', midpoint: '依次点两个已有的点', parallel: '先点一条线段/直线，再点一个点', perp: '先点一条线段/直线，再点一个点', delete: '点选顶点或图形删除' };
        if (hints[b.dataset.mode]) toast(hints[b.dataset.mode]);
      });
      // actions
      const acts = $('#boardActions');
      acts.innerHTML = `
        <button class="btn tonal small" id="bUndo"><span class="material-symbols-rounded">undo</span>撤销</button>
        <button class="btn tonal small" id="bRedo"><span class="material-symbols-rounded">redo</span>重做</button>
        <button class="btn danger small" id="bClear"><span class="material-symbols-rounded">delete</span>清空</button>
        <button class="btn outlined small" id="bZoomIn">放大</button>
        <button class="btn outlined small" id="bZoomOut">缩小</button>
        <button class="btn outlined small" id="bSnap">网格吸附：开</button>
        <button class="btn outlined small" id="bTheme"><span class="material-symbols-rounded">park</span>绿化带主题：关</button>`;
      $('#bUndo').onclick = undo;
      $('#bRedo').onclick = redo;
      $('#bClear').onclick = () => { if (S.pts.length || S.shapes.length) clearAll(); };
      $('#bZoomIn').onclick = () => zoomBy(1.25);
      $('#bZoomOut').onclick = () => zoomBy(0.8);
      $('#bSnap').onclick = () => {
        S.snapGrid = !S.snapGrid;
        $('#bSnap').textContent = '网格吸附：' + (S.snapGrid ? '开' : '关');
      };
      $('#bTheme').onclick = () => {
        S.green = !S.green;
        $('#bTheme').textContent = '绿化带主题：' + (S.green ? '开' : '关');
        toast(S.green ? '绿化带主题已开启（合作伙伴：绿化带食品供应无限公司）' : '已恢复默认蓝色主题');
        draw();
      };
      S.canvas.addEventListener('pointerdown', onDown);
      S.canvas.addEventListener('pointermove', onMove);
      S.canvas.addEventListener('pointerup', onUp);
      S.canvas.addEventListener('pointercancel', onCancel);
      S.canvas.addEventListener('wheel', e => {
        e.preventDefault();
        zoomBy(e.deltaY < 0 ? 1.1 : 0.9);
      }, { passive: false });
      window.addEventListener('resize', () => { if (current === 'board') resize(); });
      new ResizeObserver(() => { if (current === 'board') resize(); }).observe(S.canvas.parentElement);
    }

    return { init, resize, show: resize, setMode, undo, redo, clearAll, zoomBy };
  })();

  /* ============================================================
     题库
     ============================================================ */
  const Practice = {
    all: [], list: [], topic: null, idx: 0, correct: 0, answered: false, loaded: false,
    async load() {
      if (this.loaded) return;
      // 题库已加密，仅官方发布版（release）App 可解密；网页版不再提供明文。
      this.loaded = true;
      $('#practiceProgress').textContent = '🔒 题库已加密保护：仅官方发布版 App（release）可解密';
      const chips = $('#practiceChips');
      if (chips) chips.innerHTML = '';
      $('#practiceBody').innerHTML = '<div class="note" style="padding:18px 20px;border-radius:18px;background:var(--md-sys-color-surface-container);line-height:1.9">' +
        '题库共 10000+ 题（简单 / 中等 / 进阶三档，支持跳题与随机跳题）、另有 31 省 × 3 难度 × 2 套 = 186 套考试模拟卷（只给题目，作答后按答案关键词给分，支持语音说出关键词）。<br>' +
        '试题资源已使用 AES-256-GCM 加密，并通过官方发布签名校验；<b>只有官方发布版 APK（release）才能解密</b>。网页版不再提供题库/试卷明文，请下载 <a href="apk/gpbxb-math.apk"><b>官方 APK</b></a> 在应用内使用。</div>';
    },
    buildChips() {
      const topics = [...new Set(this.all.map(q => q.topic || '其他'))];
      const box = $('#practiceChips');
      box.innerHTML = '';
      [null, ...topics].forEach(t => {
        const b = document.createElement('button');
        b.className = 'chip' + (t === null ? ' active' : '');
        b.textContent = t === null ? '全部' : t;
        b.onclick = () => { this.applyTopic(t); };
        box.appendChild(b);
      });
    },
    applyTopic(t) {
      this.topic = t;
      this.list = t === null ? this.all.slice() : this.all.filter(q => (q.topic || '其他') === t);
      this.idx = 0; this.correct = 0; this.answered = false;
      $$('#practiceChips .chip').forEach((b, i) => b.classList.toggle('active',
        (t === null && i === 0) || (t !== null && b.textContent === t)));
      this.render();
    },
    render() {
      const body = $('#practiceBody');
      const prog = $('#practiceProgress');
      const n = this.list.length;
      if (!n) { prog.textContent = '该分类暂无题目'; body.innerHTML = ''; return; }
      if (this.idx >= n) {
        prog.textContent = `已完成 · 共 ${n} 题`;
        body.innerHTML = `<div class="q-card"><p class="q-text">本次答对 ${this.correct} / ${n} 题，继续加油。</p><button class="btn filled" id="qRestart">重新开始</button></div>`;
        $('#qRestart').onclick = () => { this.idx = 0; this.correct = 0; this.answered = false; this.render(); };
        return;
      }
      const q = this.list[this.idx];
      this.answered = false;
      prog.textContent = (this.topic ? this.topic + ' · ' : '') + `第 ${this.idx + 1} / ${n} 题 · 已答对 ${this.correct} 题`;
      body.innerHTML = `<div class="q-card">
          <p class="q-text">${esc(q.q)}</p>
          <div id="qOpts">${(q.options || []).map((o, i) => `<button class="opt" data-i="${i}">${'ABCD'[i]}. ${esc(o)}</button>`).join('')}</div>
          <div class="q-explain hidden" id="qExplain"></div>
          <div class="q-actions"><span class="spacer"></span><button class="btn filled hidden" id="qNext">${this.idx + 1 === n ? '查看结果' : '下一题'}</button></div>
        </div>`;
      $$('#qOpts .opt').forEach(btn => {
        btn.onclick = () => {
          if (this.answered) return;
          this.answered = true;
          const pick = Number(btn.dataset.i);
          const ans = q.answer;
          $$('#qOpts .opt').forEach((b, i) => {
            b.disabled = true;
            if (i === ans) b.classList.add('correct');
            if (i === pick && pick !== ans) b.classList.add('wrong');
          });
          let ok = pick === ans;
          if (ok) this.correct++;
          const ex = $('#qExplain');
          ex.classList.remove('hidden');
          ex.innerHTML = (ok ? '<b>✔ 回答正确。</b>' : '<b style="color:var(--error)">✘ 回答错误。</b>') + esc(q.explain || '');
          const nx = $('#qNext');
          nx.classList.remove('hidden');
          nx.onclick = () => { this.idx++; this.render(); };
          $('#practiceProgress').textContent = (this.topic ? this.topic + ' · ' : '') + `第 ${this.idx + 1} / ${n} 题 · 已答对 ${this.correct} 题`;
        };
      });
    }
  };

  /* ============================================================
     视频
     ============================================================ */
  const Video = {
    all: [], cat: null, current: null, loaded: false,
    async load() {
      if (this.loaded) return;
      try {
        const d = await fetchJSON(DATA + 'lessons.json');
        this.all = d.lessons || [];
        this.loaded = true;
        this.buildChips();
        this.renderList();
      } catch (e) { $('#videoList').innerHTML = '<p class="note">视频列表加载失败：' + esc(e.message) + '</p>'; }
    },
    buildChips() {
      const cats = [...new Set(this.all.map(l => l.category || '其他'))];
      const box = $('#videoChips');
      box.innerHTML = '';
      [null, ...cats].forEach(c => {
        const b = document.createElement('button');
        b.className = 'chip' + (c === null ? ' active' : '');
        b.textContent = c === null ? '全部' : c;
        b.onclick = () => { this.cat = c; this.renderList(); };
        box.appendChild(b);
      });
    },
    filtered() { return this.cat === null ? this.all : this.all.filter(l => (l.category || '其他') === this.cat); },
    renderList() {
      $$('#videoChips .chip').forEach((b, i) => b.classList.toggle('active',
        (this.cat === null && i === 0) || (this.cat !== null && b.textContent === this.cat)));
      const list = this.filtered();
      const box = $('#videoList');
      box.innerHTML = list.map((l, i) => `<div class="card video-row" data-i="${i}">
          <h4><span class="material-symbols-rounded play-ic">play_circle</span> ${esc(l.title)}</h4>
          <p>${esc(l.desc || '')}</p>
          <div class="meta">${esc(l.category || '')} · 点击播放</div>
        </div>`).join('');
      $$('#videoList .video-row').forEach(el => {
        el.onclick = () => this.play(list[Number(el.dataset.i)]);
      });
    },
    play(lesson) {
      this.current = lesson;
      const box = $('#videoPlayer');
      const candidates = assetCandidates(lesson.url);
      const src = candidates[0];
      box.classList.remove('hidden');
      box.innerHTML = `<h4>${esc(lesson.title)}</h4>
        <div class="vp-wrap">
          <video id="vp" controls playsinline preload="metadata" src="${esc(src)}"></video>
          <div class="vp-buffer" id="vpBuffer"><span class="material-symbols-rounded">hourglass_top</span><span>缓冲中…</span></div>
        </div>
        <div class="vp-foot"><span>${esc(lesson.desc || '')}</span>
        <a class="btn outlined small" href="${esc(src)}" target="_blank" rel="noopener" data-asset="${esc(lesson.url)}"><span class="material-symbols-rounded">download</span>下载视频</a></div>`;
      const v = $('#vp');
      const buf = $('#vpBuffer');
      const showBuf = () => buf.classList.add('show');
      const hideBuf = () => buf.classList.remove('show');
      v.addEventListener('waiting', showBuf);
      v.addEventListener('loadstart', showBuf);
      v.addEventListener('canplay', hideBuf);
      v.addEventListener('playing', hideBuf);
      v.addEventListener('seeked', hideBuf);
      let srcIdx = 0;
      v.addEventListener('error', () => {
        if (srcIdx < candidates.length - 1) {
          srcIdx += 1;
          buf.innerHTML = '<span class="material-symbols-rounded">hourglass_top</span><span>镜像不可用，正在切换下载源…</span>';
          buf.classList.add('show');
          v.src = candidates[srcIdx];
          try { const p = v.play(); if (p && p.catch) p.catch(function () {}); } catch (e) {}
          return;
        }
        buf.innerHTML = '<span class="material-symbols-rounded">error</span><span>视频加载失败，请稍后重试</span>';
        buf.classList.add('show');
      });
      try {
        const p = v.play();
        if (p && p.catch) p.catch(function () {});
      } catch (e) {}
      box.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    }
  };

  /* ============================================================
     课本
     ============================================================ */
  const BOOK_KEYS = ['7a', '7b', '8a', '8b', '9a', '9b'];
  const Books = {
    list: [], loaded: false,
    async load() {
      if (this.loaded) return;
      try {
        const d = await fetchJSON(DATA + 'books.json');
        this.list = d.books || [];
        this.loaded = true;
        const box = $('#bookList');
        box.innerHTML = this.list.map((b, i) => `<div class="card" data-i="${i}">
            <h4><span class="material-symbols-rounded" style="color:var(--primary)">menu_book</span> ${esc(b.title)}</h4>
            <p>${esc(b.desc || '')}</p>
            <div class="meta">PDF 在线阅读 · 分章原文 · 逐页文字</div>
            <div class="q-actions" style="margin-top:10px">
              <a class="btn filled small" href="${esc(BASE + b.url)}" target="_blank" rel="noopener"><span class="material-symbols-rounded">picture_as_pdf</span>PDF 阅读</a>
              <button class="btn tonal small" data-act="chapters" data-i="${i}"><span class="material-symbols-rounded">segment</span>分章原文</button>
              <button class="btn outlined small" data-act="pages" data-i="${i}"><span class="material-symbols-rounded">article</span>逐页文字</button>
            </div>
          </div>`).join('');
        box.addEventListener('click', e => {
          const b = e.target.closest('[data-act]');
          if (!b) return;
          const i = Number(b.dataset.i);
          if (b.dataset.act === 'chapters') this.openChapters(i);
          if (b.dataset.act === 'pages') this.openPages(i);
        });
      } catch (e) { $('#bookList').innerHTML = '<p class="note">课本列表加载失败：' + esc(e.message) + '</p>'; }
    },
    async openChapters(i) {
      const key = BOOK_KEYS[i];
      const book = this.list[i];
      let body;
      try { const d = await fetchJSON(DATA + 'bookchapters/' + key + '.json'); body = d.chapters || []; }
      catch (e) { toast('加载分章原文失败：' + e.message); return; }
      const m = openModal(book.title + ' · 分章原文');
      const nav = document.createElement('div');
      nav.className = 'chapter-nav';
      const view = document.createElement('div');
      view.className = 'prose';
      m.appendChild(nav); m.appendChild(view);
      const show = idx => {
        view.textContent = body[idx].text || '';
        $$('.chip', nav).forEach((c, k) => c.classList.toggle('active', k === idx));
        m.scrollTop = 0;
      };
      body.forEach((ch, idx) => {
        const b = document.createElement('button');
        b.className = 'chip' + (idx === 0 ? ' active' : '');
        b.textContent = ch.title;
        b.onclick = () => show(idx);
        nav.appendChild(b);
      });
      if (body.length) show(0);
      const pdf = document.createElement('p');
      pdf.className = 'note';
      pdf.style.marginTop = '12px';
      pdf.innerHTML = `<a href="${esc(BASE + book.url)}" target="_blank" rel="noopener">在 PDF 中查看原文 ↗</a>（文字为 AI 视觉逐页识别，公式与图形仍建议对照 PDF 原文）`;
      m.appendChild(pdf);
    },
    async openPages(i) {
      const key = BOOK_KEYS[i];
      const book = this.list[i];
      let pages, pageOffset = 0;
      try { const d = await fetchJSON(DATA + 'booktext/' + key + '.json'); pages = d.pages || []; pageOffset = d.offset || 0; }
      catch (e) { toast('加载逐页文字失败：' + e.message); return; }
      let idx = 0;
      const m = openModal(book.title + ' · 逐页文字');
      const bar = document.createElement('div');
      bar.className = 'q-actions';
      const prev = document.createElement('button'); prev.className = 'btn tonal small'; prev.textContent = '上一页';
      const next = document.createElement('button'); next.className = 'btn filled small'; next.textContent = '下一页';
      const label = document.createElement('span'); label.className = 'note';
      bar.appendChild(prev); bar.appendChild(label); bar.appendChild(next);
      const view = document.createElement('div'); view.className = 'prose';
      m.appendChild(bar); m.appendChild(view);
      const show = () => {
        view.textContent = pages[idx] || '（本页无文字）';
        const printed = idx + 1 - pageOffset;
        label.textContent = `第 ${printed > 0 ? printed : idx + 1} / ${pages.length - pageOffset} 页`;
        prev.disabled = idx === 0; next.disabled = idx >= pages.length - 1;
        m.scrollTop = 0;
      };
      prev.onclick = () => { if (idx > 0) { idx--; show(); } };
      next.onclick = () => { if (idx < pages.length - 1) { idx++; show(); } };
      show();
      const pdf = document.createElement('p');
      pdf.className = 'note'; pdf.style.marginTop = '12px';
      pdf.innerHTML = `<a href="${esc(BASE + book.url)}#page=${idx + 1}" target="_blank" rel="noopener">在 PDF 中对照查看 ↗</a>`;
      m.appendChild(pdf);
    }
  };

  /* ============================================================
     知识清单
     ============================================================ */
  const Knowledge = {
    data: null,
    async load() {
      if (this.data) return;
      try {
        const d = await fetchJSON(DATA + 'knowledge.json');
        this.data = d;
        const box = $('#knowledgeList');
        box.innerHTML = '';
        (d.grades || []).forEach(g => {
          const h = document.createElement('div');
          h.className = 'grade-head';
          h.innerHTML = `<span class="material-symbols-rounded">auto_stories</span>${esc(g.grade)}（${(g.chapters || []).length} 章）`;
          box.appendChild(h);
          (g.chapters || []).forEach(ch => {
            const c = document.createElement('div');
            c.className = 'card';
            c.style.marginBottom = '8px';
            c.innerHTML = `<h4>${esc(ch.title)}</h4><p>${esc((ch.content || '').slice(0, 70))}…</p><div class="meta">${(ch.exercises || []).length} 道课后练习</div>`;
            c.onclick = () => this.openChapter(g, ch);
            box.appendChild(c);
          });
        });
      } catch (e) { $('#knowledgeList').innerHTML = '<p class="note">知识清单加载失败：' + esc(e.message) + '</p>'; }
    },
    openChapter(g, ch) {
      const m = openModal(ch.title);
      const content = document.createElement('div');
      content.className = 'prose';
      content.textContent = ch.content || '';
      m.appendChild(content);
      const exs = ch.exercises || [];
      if (exs.length) {
        const h = document.createElement('h4');
        h.style.margin = '16px 0 8px';
        h.textContent = '【课后练习】';
        m.appendChild(h);
        exs.forEach((e, i) => {
          const card = document.createElement('div');
          card.className = 'q-card';
          card.style.marginBottom = '8px';
          card.innerHTML = `<p class="q-text" style="font-size:.98rem">${i + 1}. ${esc(e.q)}</p>` +
            (e.options || []).map((o, k) => `<div class="opt${k === e.answer ? ' correct' : ''}" style="cursor:default">${'ABCD'[k]}. ${esc(o)}</div>`).join('') +
            `<div class="q-explain"><b>答案：${'ABCD'[e.answer]}</b>　${esc(e.explain || '')}</div>`;
          m.appendChild(card);
        });
      }
      const bar = document.createElement('div');
      bar.className = 'q-actions';
      bar.innerHTML = `<button class="btn tonal small" id="kTextbook"><span class="material-symbols-rounded">menu_book</span>看课本原文</button>
        <a class="btn outlined small" href="${BASE}pdfs/bsd2024-${esc(g.key)}.pdf" target="_blank" rel="noopener"><span class="material-symbols-rounded">picture_as_pdf</span>打开课本 PDF</a>`;
      m.appendChild(bar);
      $('#kTextbook').onclick = async () => {
        try {
          const d = await fetchJSON(DATA + 'bookchapters/' + g.key + '.json');
          const chs = d.chapters || [];
          const found = chs.find(c => c.title === ch.title) || chs[0];
          if (!found) { toast('未找到该章原文'); return; }
          const mm = openModal(ch.title + ' · 课本原文');
          const tv = document.createElement('div');
          tv.className = 'prose';
          tv.textContent = found.text || '';
          mm.appendChild(tv);
        } catch (e) { toast('加载原文失败：' + e.message); }
      };
    }
  };

  /* ============================================================
     课后习题 + 参考答案
     ============================================================ */
  const Exercises = {
    books: [], answers: {}, keys: [], active: '7a', ready: false,
    async load() {
      if (this.ready) return;
      // 习题原文与教师用书答案已加密，仅官方发布版（release）App 可解密。
      this.ready = true;
      const chips = $('#exerciseBookChips');
      if (chips) chips.innerHTML = '';
      $('#exerciseList').innerHTML = '<div class="note" style="padding:18px 20px;border-radius:18px;background:var(--md-sys-color-surface-container);line-height:1.9">' +
        '🔒 课本习题原文（551 页）与教师用书参考答案（143 节）已使用 AES-256-GCM 加密，并通过官方发布签名校验；<b>只有官方发布版 APK（release）才能解密</b>。<br>' +
        '网页版不再提供习题/答案明文。请下载 <a href="apk/gpbxb-math.apk"><b>官方 APK</b></a>，在 App 的“习题答案”中查看。</div>';
    },
    buildChips() {
      const box = $('#exerciseBookChips');
      box.innerHTML = '';
      this.books.forEach(b => {
        const c = document.createElement('button');
        c.className = 'chip' + (b.key === this.active ? ' active' : '');
        c.textContent = '北师大版 ' + b.title;
        c.onclick = () => { this.active = b.key; this.buildChips(); this.renderBook(b.key); };
        box.appendChild(c);
      });
    },
    answerMaps(key) {
      const bySection = {}, byPage = {};
      const ab = this.answers[key];
      if (ab && ab.sections) {
        ab.sections.forEach(s => {
          const label = s.section || '';
          if (bySection[label] == null) bySection[label] = s.text || '';
          if (s.studentPage != null && byPage[s.studentPage] == null) byPage[s.studentPage] = s.text || '';
        });
      }
      return { bySection, byPage, sections: (ab && ab.sections) || [] };
    },
    renderBook(key) {
      const book = this.books.find(b => b.key === key) || { title: key, exercises: [] };
      const maps = this.answerMaps(key);
      const list = book.exercises || [];
      const box = $('#exerciseList');
      let html = `<p class="note" style="margin:4px 0 10px">共 ${list.length} 处习题 · 教师用书答案 ${maps.sections.length} 处（文字已由 AI 视觉逐页重新识别，公式与图形仍建议对照 PDF 原文）</p>`;
      list.forEach((it, i) => {
        const ans = (it.section && maps.bySection[it.section]) || maps.byPage[it.page] || '';
        const label = '第 ' + it.page + ' 页' + (it.section ? ' · ' + it.section : '') + (ans ? ' · 有答案' : '');
        html += `<div class="card" data-kind="ex" data-i="${i}">
          <h4>${esc(label)}${ans ? '<span class="badge">有答案</span>' : ''}</h4>
          <p>${esc((it.text || '').replace(/\s+/g, ' ').slice(0, 70))}…</p>
        </div>`;
      });
      if (maps.sections.length) {
        html += `<div class="grade-head" style="margin-top:18px"><span class="material-symbols-rounded">fact_check</span>教师用书 · 参考答案（${maps.sections.length} 处）</div>`;
        maps.sections.forEach((s, i) => {
          html += `<div class="card" data-kind="ans" data-i="${i}">
            <h4>${esc(s.section)} 参考答案 · 教师用书第 ${s.teacherPage} 页</h4>
            <p>${esc((s.text || '').replace(/\s+/g, ' ').slice(0, 60))}…</p>
          </div>`;
        });
      }
      box.innerHTML = html;
      box.onclick = e => {
        const card = e.target.closest('.card'); if (!card) return;
        const i = Number(card.dataset.i);
        if (card.dataset.kind === 'ex') {
          const it = list[i];
          const ans = (it.section && maps.bySection[it.section]) || maps.byPage[it.page] || '';
          const m = openModal('第 ' + it.page + ' 页' + (it.section ? ' · ' + it.section : ''));
          const tv = document.createElement('div'); tv.className = 'prose'; tv.textContent = it.text || '';
          m.appendChild(tv);
          if (ans) {
            const ab = document.createElement('div'); ab.className = 'answer-block';
            ab.innerHTML = `<h4>【参考答案 · 教师用书】</h4>`;
            const av = document.createElement('div'); av.className = 'prose'; av.textContent = ans;
            ab.appendChild(av); m.appendChild(ab);
          } else {
            const p = document.createElement('p'); p.className = 'note'; p.style.marginTop = '10px';
            p.textContent = '这段习题暂未匹配到教师用书答案，可在下方“教师用书·参考答案”里查找。';
            m.appendChild(p);
          }
        } else {
          const s = maps.sections[i];
          const m = openModal(s.section + ' · 参考答案（教师用书）');
          const tv = document.createElement('div'); tv.className = 'prose'; tv.textContent = s.text || '';
          m.appendChild(tv);
        }
      };
    }
  };

  /* ---------------- init ---------------- */
  Board.init();
  // 资源下载：镜像优先，逐个 HEAD 探测，失败自动回退 GitHub Pages
  document.addEventListener('click', function (e) {
    const a = e.target.closest && e.target.closest('a[data-asset], a[href*="apk/"], a[href*="pdfs/"], a[href*="videos/"]');
    if (!a) return;
    const rel = a.getAttribute('data-asset') || assetRel(a.getAttribute('href'));
    if (!rel) return;
    if (e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
    e.preventDefault();
    let win = null;
    if (a.target === '_blank') { try { win = window.open('about:blank', '_blank'); } catch (err) {} }
    firstWorkingAssetUrl(rel).then(function (url) {
      if (win && !win.closed) { try { win.location.href = url; } catch (err) { window.open(url, '_blank'); } }
      else { window.location.href = url; }
    });
  }, true);
  document.addEventListener('click', e => {
    const dv = e.target.closest('[data-view]');
    if (dv) { showView(dv.dataset.view); }
  });
  // per-view lazy loads
  const loaded = {};
  function onView(name) {
    if (name === 'practice' && !loaded.practice) { loaded.practice = true; Practice.load(); }
    if (name === 'video' && !loaded.video) { loaded.video = true; Video.load(); }
    if (name === 'books' && !loaded.books) { loaded.books = true; Books.load(); }
    if (name === 'knowledge' && !loaded.knowledge) { loaded.knowledge = true; Knowledge.load(); }
    if (name === 'exercises' && !loaded.exercises) { loaded.exercises = true; Exercises.load(); }
    if (name === 'board') setTimeout(() => Board.resize(), 30);
  }
  const origShow = showView;
  // wrap by listening to hash/current changes: simplest, call onView in showView via tab clicks
  const _show = showView;
  function showViewWrapped(name, push) { _show(name, push); onView(name); }
  // re-bind tab clicks to wrapped version
  document.addEventListener('click', e => {
    const dv = e.target.closest('[data-view]');
    if (dv) { /* handled above */ }
  });
  // override: patch event handler by reassigning? (the listeners above call showView directly)
  // Simpler: monkey patch showView through hash changes is not enough; call onView after current change:
  // We re-register click handlers here (capture phase) and stop the earlier ones by checking flag.
  // To keep it simple, replace the earlier click listeners behavior: both run; onView will be called here too.
  window.__dshOnView = onView;
  window.__dshProbe = probePromise;
  document.addEventListener('click', e => {
    const dv = e.target.closest('[data-view]');
    if (dv) onView(dv.dataset.view);
  });

  // hash init
  const initial = location.hash.replace('#', '');
  showViewWrapped(VIEWS.includes(initial) ? initial : 'home', false);
  onView(VIEWS.includes(initial) ? initial : 'home');
})();
