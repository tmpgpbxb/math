import io
for p in (r"C:\goupibxb\gpbxb\index.html", r"C:\goupibxb\zhaosheng-main\index.html"):
    s = io.open(p, encoding="utf-8").read()
    s = s.replace(' src="assets/logo-greenbelt.svg" alt="绿化带食品供应无限公司 Logo" loading="lazy"', ' src="assets/logo-greenbelt.svg" alt="绿化带食品供应无限公司 Logo"')
    s = s.replace(' alt="学生餐：锅盔、米饭、肚皮肉、绿化带和绿色饮品" loading="lazy"', ' alt="学生餐：锅盔、米饭、肚皮肉、绿化带和绿色饮品"')
    s = s.replace(' alt="大马在草地上吃草" loading="lazy"', ' alt="大马在草地上吃草"')
    io.open(p, "w", encoding="utf-8", newline="\n").write(s)
    print(p, "lazy left:", s.count('loading="lazy"'))
