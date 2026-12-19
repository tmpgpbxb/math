# -*- coding: utf-8 -*-
"""Add mirror-first asset loading + GitHub Pages fallback to the web app."""
import io
import os

P = r"C:\goupibxb\mathapp\site\web\app.js"
s = io.open(P, encoding="utf-8").read()

OLD_HEAD = """  const BASE = '../';
  const DATA = BASE + 'data/';
  const cache = {};

  function esc(s) {
    return String(s == null ? '' : s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  }
  async function fetchJSON(path) {
    if (cache[path]) return cache[path];
    const res = await fetch(path, { cache: 'no-cache' });
    if (!res.ok) throw new Error('HTTP ' + res.status);
    const data = await res.json();
    cache[path] = data;
    return data;
  }"""

NEW_HEAD = """  const BASE = '../';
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
    const clean = String(rel).replace(/^\\.\\.\\//, '').replace(/^\\.\\//, '').replace(/^\\/+/, '');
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
      const m = abs.href.match(/\\/(apk|pdfs|videos)\\/([^?#]+)/);
      if (!m) return null;
      const ours = /tmpgpbxb\\.github\\.io\\/math\\//.test(abs.href) ||
        /jsdelivr\\.net\\/gh\\/tmpgpbxb\\/math@/.test(abs.href) ||
        /raw\\.githubusercontent\\.com\\/tmpgpbxb\\/math\\//.test(abs.href) ||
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
    const rel = String(path).replace(/^\\.\\.\\//, '').replace(/^\\.\\//, '');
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
  }"""

assert OLD_HEAD in s, "head anchor missing"
s = s.replace(OLD_HEAD, NEW_HEAD, 1)

# video: candidates + automatic fallback on error
OLD_VID = """      this.current = lesson;
      const box = $('#videoPlayer');
      const src = BASE + lesson.url;
      box.classList.remove('hidden');
      box.innerHTML = `<h4>${esc(lesson.title)}</h4>
        <div class="vp-wrap">
          <video id="vp" controls playsinline preload="metadata" src="${esc(src)}"></video>
          <div class="vp-buffer" id="vpBuffer"><span class="material-symbols-rounded">hourglass_top</span><span>缓冲中…</span></div>
        </div>
        <div class="vp-foot"><span>${esc(lesson.desc || '')}</span>
        <a class="btn outlined small" href="${esc(src)}" target="_blank" rel="noopener"><span class="material-symbols-rounded">download</span>下载视频</a></div>`;
      const v = $('#vp');
      const buf = $('#vpBuffer');
      const showBuf = () => buf.classList.add('show');
      const hideBuf = () => buf.classList.remove('show');
      v.addEventListener('waiting', showBuf);
      v.addEventListener('loadstart', showBuf);
      v.addEventListener('canplay', hideBuf);
      v.addEventListener('playing', hideBuf);
      v.addEventListener('seeked', hideBuf);
      v.addEventListener('error', () => {
        buf.innerHTML = '<span class="material-symbols-rounded">error</span><span>视频加载失败，请稍后重试</span>';
        buf.classList.add('show');
      });"""

NEW_VID = """      this.current = lesson;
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
      });"""

assert OLD_VID in s, "video anchor missing"
s = s.replace(OLD_VID, NEW_VID, 1)

# init: mirror-aware asset download clicks (with fallback) + probe
OLD_INIT = """  /* ---------------- init ---------------- */
  Board.init();
  document.addEventListener('click', e => {"""
NEW_INIT = """  /* ---------------- init ---------------- */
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
  document.addEventListener('click', e => {"""

assert OLD_INIT in s, "init anchor missing"
s = s.replace(OLD_INIT, NEW_INIT, 1)

# expose probe for debugging
s = s.replace("  window.__dshOnView = onView;", "  window.__dshOnView = onView;\n  window.__dshProbe = probePromise;", 1)

io.open(P, "w", encoding="utf-8", newline="\n").write(s)
print("app.js mirror patch ok; len", len(s))
