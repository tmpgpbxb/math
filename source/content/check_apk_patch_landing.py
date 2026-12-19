import zipfile, io
z = zipfile.ZipFile(r"C:\goupibxb\mathapp\build\gpbxb-math.apk")
dex = z.read("classes.dex")
for s in ("绿化带主题", "绿化带食品供应无限公司", "lvhuadai", "setGreenTheme"):
    print(s, s.encode("utf-8") in dex)
# landing patch
p = r"C:\goupibxb\mathapp\site\index.html"
h = io.open(p, encoding="utf-8").read()
old = '<div class="card"><b>招生网站</b><span>tmpgpbxb.github.io/zhaosheng</span><a href="https://tmpgpbxb.github.io/zhaosheng/">访问</a></div>'
new = old + '\n<div class="card"><b>绿化带食品供应无限公司（合作伙伴）</b><span>学生餐 / 大马饲料 / 课间加餐盒 · 虚构恶搞</span><a href="https://tmpgpbxb.github.io/lvhuadai/">访问</a></div>'
if "lvhuadai" not in h and old in h:
    h = h.replace(old, new, 1)
    io.open(p, "w", encoding="utf-8", newline="\n").write(h)
    print("landing patched")
else:
    print("landing:", "has lvhuadai" if "lvhuadai" in h else "anchor missing")
