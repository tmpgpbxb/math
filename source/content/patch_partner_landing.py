import io
# web/index.html related sites
p = r"C:\goupibxb\mathapp\site\web\index.html"
s = io.open(p, encoding="utf-8").read()
if "lvhuadai" not in s:
    old = '''      <a class="link-card" href="../">
        <span class="material-symbols-rounded">apps</span>
        <span><b>资源下载页</b><small>APK、数据文件入口</small></span>
      </a>'''
    new = '''      <a class="link-card" href="https://tmpgpbxb.github.io/lvhuadai/">
        <span class="material-symbols-rounded">park</span>
        <span><b>绿化带食品供应无限公司</b><small>合作伙伴 · 学生餐 / 大马饲料</small></span>
      </a>
      <a class="link-card" href="../">
        <span class="material-symbols-rounded">apps</span>
        <span><b>资源下载页</b><small>APK、数据文件入口</small></span>
      </a>'''
    if old in s:
        s = s.replace(old, new, 1)
        io.open(p, "w", encoding="utf-8", newline="\n").write(s)
        print("web index partner card added")
    else:
        print("MISS web link anchor")
else:
    print("web already has partner")
# landing index.html
p2 = r"C:\goupibxb\mathapp\site\index.html"
s2 = io.open(p2, encoding="utf-8").read()
if "lvhuadai" not in s2:
    old2 = '''  <div class="card"><b>招生网站</b><span>gpbxbxh.github.io/zhaosheng</span><a href="https://gpbxbxh.github.io/zhaosheng/">访问</a></div>'''
    old2 = '''  <div class="card"><b>招生网站</b><span>gpbxbxh.github.io/zhaosheng</span><a href="https://tmpgpbxb.github.io/zhaosheng/">访问</a></div>'''
    if old2 in s2:
        new2 = old2 + '''
  <div class="card"><b>绿化带食品供应无限公司（合作伙伴）</b><span>学生餐 / 大马饲料 / 课间加餐盒 · 恶搞虚构</span><a href="https://tmpgpbxb.github.io/lvhuadai/">访问</a></div>'''
        s2 = s2.replace(old2, new2, 1)
        io.open(p2, "w", encoding="utf-8", newline="\n").write(s2)
        print("landing partner card added")
    else:
        print("MISS landing anchor")
else:
    print("landing already has partner")
