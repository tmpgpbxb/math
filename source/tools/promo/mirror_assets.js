<script>
/* tmpgpbxb asset mirror loader: try jsDelivr/Fastly/Gcore/raw mirrors first, fall back to origin on failure. */
(function(){
  try{
    if (location.hostname !== 'tmpgpbxb.github.io') return;
    var parts = location.pathname.split('/').filter(Boolean);
    var repo = parts[0];
    if (!repo) return;
    var MIRRORS = [
      'https://cdn.jsdelivr.net/gh/tmpgpbxb/' + repo + '@main/',
      'https://fastly.jsdelivr.net/gh/tmpgpbxb/' + repo + '@main/',
      'https://gcore.jsdelivr.net/gh/tmpgpbxb/' + repo + '@main/',
      'https://raw.githubusercontent.com/tmpgpbxb/' + repo + '/main/'
    ];
    function relOf(u){
      if (!u) return null;
      if (u.indexOf(location.origin + '/') === 0) {
        var q = u.substring(location.origin.length + 1).split('/');
        var at = q.indexOf(repo);
        return at >= 0 ? q.slice(at + 1).join('/') : q.join('/');
      }
      if (!/^(https?:|data:|blob:|\/\/|#)/i.test(u)) return u.replace(/^\.?\//, '');
      return null;
    }
    function isLocal(u){ return !!relOf(u); }
    function chain(u){ var rel = u.replace(/^\.?\//, ''); var out = []; for (var i=0;i<MIRRORS.length;i++) out.push(MIRRORS[i] + rel); out.push(u); return out; }
    function urlsFor(el, def){
      // If element has data-mirror="repo/relative/path", try mirrors of that path first, then the origin URL.
      var rel = el.getAttribute('data-mirror');
      if (rel) { var c = chain(rel); c.pop(); c.push(el.getAttribute('src') || def || ''); return c; }
      return chain(el.getAttribute('src') || def || '');
    }
    var imgs = document.querySelectorAll('img[src]');
    for (var i=0;i<imgs.length;i++){
      var im = imgs[i], s = im.getAttribute('src');
      var rp = relOf(s);
      if (!rp || im.hasAttribute('data-no-mirror')) continue;
      (function(el, urls, idx){
        if (idx >= urls.length){ el.src = urls[urls.length-1]; return; }
        var done = false;
        var timer = setTimeout(function(){ if (done) return; done = true; tryNext(); }, 7000);
        function tryNext(){ if (el.dataset.mirrorDone) return; el.dataset.mirrorDone = '1'; el.onerror = null; el.onload = null; el.onerror = function(){ el.dataset.mirrorDone=''; tryIdx(urls, idx+1); }; el.onload = function(){ el.dataset.mirrorDone=''; }; el.src = urls[idx]; }
        function tryIdx(u, k){ if (k >= u.length){ el.src = u[u.length-1]; return; } var d2=false; var t2=setTimeout(function(){ if (d2) return; d2=true; tryIdx(u,k+1); }, 7000); var prevErr = el.onerror; el.onerror = function(){ clearTimeout(t2); if (d2) return; d2=true; tryIdx(u,k+1); }; el.onload = function(){ clearTimeout(t2); d2=true; }; el.src = u[k]; }
        clearTimeout(timer);
        el.onerror = function(){ tryIdx(urls, idx+1); };
        el.onload = function(){};
        el.src = urls[idx];
      })(im, chain(rp), 0);
    }
    var vids = document.querySelectorAll('video');
    for (var v=0; v<vids.length; v++){
      (function(vid){
        var sources = vid.querySelectorAll('source[src]');
        for (var k=0;k<sources.length;k++){
          (function(srcEl){
            var s = srcEl.getAttribute('src');
            var dmem = srcEl.getAttribute('data-mirror');
            var rp = relOf(s);
            if (!rp && !dmem) return;
            var urls = dmem ? (function(){ var c = chain(dmem); c.pop(); c.push(s); return c; })() : chain(rp), idx = 0;
            function next(){ idx++; if (idx < urls.length){ srcEl.src = urls[idx]; vid.load(); } }
            function arm(){ var t = setTimeout(function(){ if (vid.readyState < 1) next(); }, 7000); srcEl.onerror = function(){ clearTimeout(t); next(); }; }
            srcEl.src = urls[0]; arm(); vid.load();
          })(sources[k]);
        }
        var poster = vid.getAttribute('poster');
        var prp = relOf(poster);
        if (prp){
          (function(p){ var urls = chain(prp), idx = 0; var probe = new Image(); probe.onload = function(){ vid.setAttribute('poster', probe.src); }; probe.onerror = function(){ idx++; if (idx < urls.length) probe.src = urls[idx]; }; probe.src = urls[0]; })(poster);
        }
      })(vids[v]);
    }

    // CSS background images on elements (site themes), mirror-first with origin fallback.
    try{
      var all = document.querySelectorAll('body *');
      for (var e=0; e<all.length; e++){
        var el = all[e];
        var bg = '';
        try { bg = getComputedStyle(el).backgroundImage || ''; } catch (x) { continue; }
        if (!bg || bg.indexOf('url(') < 0) continue;
        var mm = bg.match(/url\(["']?([^"')]+)["']?\)/);
        if (!mm) continue;
        var brp = relOf(mm[1]);
        if (!brp) continue;
        if (bg.indexOf('url(', bg.indexOf(mm[0]) + mm[0].length) >= 0) continue;
        (function(node, orig){
          var urls = chain(brp), idx = 0;
          var probe = new Image();
          probe.onload = function(){ node.style.backgroundImage = 'url("' + probe.src + '")'; };
          probe.onerror = function(){ idx++; if (idx < urls.length) probe.src = urls[idx]; };
          probe.src = urls[0];
        })(el, mm[1]);
      }
    }catch(x){}
  }catch(e){}
})();
</script>