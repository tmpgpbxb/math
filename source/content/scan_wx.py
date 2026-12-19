import re, io, html
for i in (1, 2):
    p = r"C:\goupibxb\mathapp\content\wx%d.html" % i
    try:
        h = io.open(p, encoding="utf-8", errors="ignore").read()
    except Exception as e:
        print(i, e); continue
    links = re.findall(r'(?:href|data-src)="([^"]+)"', h)
    keep = [l for l in links if any(k in l for k in ("pan.", "lanzou", "123pan", "alipan", "ctfile", "https"))]
    print("wx", i, "len", len(h), "links", len(links))
    io.open(r"C:\goupibxb\mathapp\content\wx%d_links.txt" % i, "w", encoding="utf-8").write("\n".join(keep))
