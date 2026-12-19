# -*- coding: utf-8 -*-
"""Patch old website + recruitment site for new GitHub account and cross links."""
import io

GP = r"C:\goupibxb\gpbxb\index.html"
ZS = r"C:\goupibxb\zhaosheng-main\index.html"

g = io.open(GP, encoding="utf-8").read()
old = 'https://goupibxb.github.io/zhaosheng'
if old in g:
    g = g.replace(old, 'https://gpbxbxh.github.io/zhaosheng/')
    print("gpbxb: zhaosheng url updated")
# nav link
nav_old = '<a href="#pricing"><span class="material-symbols-rounded" aria-hidden="true">payments</span>价格</a>'
nav_new = nav_old + '\n      <a href="https://gpbxbxh.github.io/math/"><span class="material-symbols-rounded" aria-hidden="true">calculate</span>数学工具</a>'
if nav_old in g and '数学工具' not in g:
    g = g.replace(nav_old, nav_new)
    print("gpbxb: nav link added")
# footer related links
foot_old = '    <p class="copyright">© 2026 狗屁补习班恶搞项目组 · 仅供娱乐 · Material 3 Design</p>'
foot_new = '    <p class="related-sites" style="margin-top:14px;font-size:.85rem;color:var(--md-sys-color-on-surface-variant)">相关站点：<a href="https://gpbxbxh.github.io/zhaosheng/" style="color:var(--md-sys-color-primary);font-weight:600">招生网站</a> · <a href="https://gpbxbxh.github.io/math/" style="color:var(--md-sys-color-primary);font-weight:600">狗屁数学（网页版 / 下载）</a></p>\n' + foot_old
if foot_old in g and 'related-sites' not in g:
    g = g.replace(foot_old, foot_new)
    print("gpbxb: footer links added")
io.open(GP, "w", encoding="utf-8", newline="\n").write(g)

z = io.open(ZS, encoding="utf-8").read()
znav_old = '<a href="#faq"><span class="material-symbols-rounded" aria-hidden="true">help</span>常见问题</a>'
znav_new = znav_old + '\n      <a href="https://gpbxbxh.github.io/gpbxb/"><span class="material-symbols-rounded" aria-hidden="true">home</span>官网首页</a>\n      <a href="https://gpbxbxh.github.io/math/"><span class="material-symbols-rounded" aria-hidden="true">calculate</span>数学工具</a>'
if znav_old in z and '官网首页' not in z:
    z = z.replace(znav_old, znav_new)
    print("zhaosheng: nav links added")
zfoot_old = '    <p class="copyright">© 2026 狗屁补习班项目组 · 仅供娱乐 · Material 3 Design</p>'
zfoot_new = '    <p class="related-sites" style="margin-top:14px;font-size:.85rem;color:var(--md-sys-color-on-surface-variant)">相关站点：<a href="https://gpbxbxh.github.io/gpbxb/" style="color:var(--md-sys-color-primary);font-weight:600">官网首页</a> · <a href="https://gpbxbxh.github.io/math/" style="color:var(--md-sys-color-primary);font-weight:600">狗屁数学（网页版 / 下载）</a></p>\n' + zfoot_old
if zfoot_old in z and 'related-sites' not in z:
    z = z.replace(zfoot_old, zfoot_new)
    print("zhaosheng: footer links added")
io.open(ZS, "w", encoding="utf-8", newline="\n").write(z)
print("done")
