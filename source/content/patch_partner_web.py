# -*- coding: utf-8 -*-
"""Integrate partner into web board: green theme toggle + credit line."""
import io
import os
import shutil

WEB = r"C:\goupibxb\mathapp\site\web"
JS = os.path.join(WEB, "app.js")
HTML = os.path.join(WEB, "index.html")
CSS = os.path.join(WEB, "style.css")
ASSETS = os.path.join(WEB, "assets")
os.makedirs(ASSETS, exist_ok=True)
shutil.copy2(r"C:\goupibxb\mathapp\content\partner\logo-greenbelt.svg", os.path.join(ASSETS, "logo-greenbelt.svg"))

# ---- app.js ----
s = io.open(JS, encoding="utf-8").read()
s = s.replace("dragCreate: false, dragIndex: -1, dragUndoSaved: false,",
              "dragCreate: false, dragIndex: -1, dragUndoSaved: false, green: false,")
s = s.replace("    function nameFor(i) {", '''    function pal() {
      return S.green
        ? { main: '#2e7d32', aux: '#1b5e20', accent: '#1b5e20', pending: 'rgba(46,125,50,.55)' }
        : { main: '#005fb8', aux: '#7b1fa2', accent: '#2e7d32', pending: 'rgba(0,95,184,.55)' };
    }
    function nameFor(i) {''')
s = s.replace("      const blue = { color: '#005fb8', width: 2.4, dash: [] };\n      const aux = { color: '#7b1fa2', width: 2, dash: [7, 5] };",
              "      const P = pal();\n      const blue = { color: P.main, width: 2.4, dash: [] };\n      const aux = { color: P.aux, width: 2, dash: [7, 5] };")
s = s.replace("        ctx.fillStyle = '#2e7d32';\n        ctx.fillText('S='", "        ctx.fillStyle = P.accent;\n        ctx.fillText('S='")
s = s.replace("        ctx.strokeStyle = '#2e7d32'; ctx.lineWidth = 1.8; ctx.stroke();\n        ctx.fillStyle = '#2e7d32';",
              "        ctx.strokeStyle = P.accent; ctx.lineWidth = 1.8; ctx.stroke();\n        ctx.fillStyle = P.accent;")
s = s.replace("        ctx.strokeStyle = 'rgba(0,95,184,.55)'; ctx.lineWidth = 2; ctx.stroke();",
              "        ctx.strokeStyle = pal().pending; ctx.lineWidth = 2; ctx.stroke();")
s = s.replace("        ctx.fillStyle = '#005fb8'; ctx.fill();", "        ctx.fillStyle = pal().main; ctx.fill();")
s = s.replace('''<button class="btn outlined small" id="bSnap">网格吸附：开</button>`;''',
              '''<button class="btn outlined small" id="bSnap">网格吸附：开</button>
        <button class="btn outlined small" id="bTheme"><span class="material-symbols-rounded">park</span>绿化带主题：关</button>`;''')
s = s.replace('''      $('#bSnap').onclick = () => {
        S.snapGrid = !S.snapGrid;
        $('#bSnap').textContent = '网格吸附：' + (S.snapGrid ? '开' : '关');
      };''', '''      $('#bSnap').onclick = () => {
        S.snapGrid = !S.snapGrid;
        $('#bSnap').textContent = '网格吸附：' + (S.snapGrid ? '开' : '关');
      };
      $('#bTheme').onclick = () => {
        S.green = !S.green;
        $('#bTheme').textContent = '绿化带主题：' + (S.green ? '开' : '关');
        toast(S.green ? '绿化带主题已开启（合作伙伴：绿化带食品供应无限公司）' : '已恢复默认蓝色主题');
        draw();
      };''')
io.open(JS, "w", encoding="utf-8", newline="\n").write(s)
print("app.js patched; pal:", "function pal()" in s, "bTheme:", "bTheme" in s)

# ---- index.html ----
h = io.open(HTML, encoding="utf-8").read()
if "partner-credit" not in h:
    h = h.replace('''    <div class="board-actions" id="boardActions"></div>
  </section>''', '''    <div class="board-actions" id="boardActions"></div>
    <div class="partner-credit">
      <img src="assets/logo-greenbelt.svg" alt="绿化带食品供应无限公司" loading="lazy">
      <span>画板合作伙伴：<a href="https://tmpgpbxb.github.io/lvhuadai/" target="_blank" rel="noopener">绿化带食品供应无限公司</a>（虚构）· 学生餐 / 大马饲料 / 课间加餐盒</span>
    </div>
  </section>''', 1)
    io.open(HTML, "w", encoding="utf-8", newline="\n").write(h)
    print("index.html partner-credit added")
else:
    print("partner-credit already present")

# ---- style.css ----
c = io.open(CSS, encoding="utf-8").read()
if ".partner-credit" not in c:
    c += '''
/* partner credit on board */
.partner-credit {
  display: flex; align-items: center; gap: 8px; flex-wrap: wrap;
  margin: 6px 0 2px; padding: 8px 12px; border-radius: 14px;
  background: var(--surface-2); border: 1px solid var(--outline-variant);
  font-size: .8rem; color: var(--on-surface-variant);
}
.partner-credit img { width: 26px; height: 26px; object-fit: contain; background: #fff; border-radius: 8px; padding: 2px; flex: 0 0 auto; }
.partner-credit a { font-weight: 600; }
'''
    io.open(CSS, "w", encoding="utf-8", newline="\n").write(c)
    print("style.css partner-credit added")
else:
    print("partner-credit style present")
