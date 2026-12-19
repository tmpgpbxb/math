import re, io
h = io.open(r"C:\goupibxb\mathapp\content\tb.html", encoding="utf-8", errors="ignore").read()
for kw in ["smartedu", "tchMaterial", "basic.", ".pdf", "北师"]:
    idx = [m.start() for m in re.finditer(re.escape(kw), h)]
    print(kw, len(idx))
# print some links containing 数学
links = re.findall(r'href="([^"]+)"', h)
math = [l for l in links if "%E6%95%B0%E5%AD%A6" in l or "math" in l.lower()]
io.open(r"C:\goupibxb\mathapp\content\math_links.txt","w",encoding="utf-8").write("\n".join(math[:30]))
print("math links", len(math))
