import re, io
h = io.open(r"C:\goupibxb\mathapp\content\j51.html", encoding="utf-8", errors="ignore").read()
links = re.findall(r'href="([^"]+)"', h)
keep = [l for l in links if any(k in l for k in ("北师大", "ebook", "pdf", "xiazai", "down"))]
io.open(r"C:\goupibxb\mathapp\content\j51_links.txt","w",encoding="utf-8").write("\n".join(keep[:40]))
print("len", len(h), "links", len(links), "keep", len(keep))
