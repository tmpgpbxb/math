import re, io, html
h = io.open(r"C:\goupibxb\mathapp\content\bnupg_wx.html", encoding="utf-8", errors="ignore").read()
print("len", len(h))
links = sorted(set(re.findall(r'(?:href|data-src)="([^"]+)"', h)))
keep = [l for l in links if any(k in l for k in ("bnupg", "book", "jiaocai", "teacher", "resource", "http"))]
io.open(r"C:\goupibxb\mathapp\content\bnupg_links.txt","w",encoding="utf-8").write("\n".join(keep[:60]))
print("links", len(keep))
