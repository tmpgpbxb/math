import re, io, json
h = io.open(r"C:\goupibxb\mathapp\content\tb.html", encoding="utf-8", errors="ignore").read()
out = []
links = re.findall(r'href="([^"]+)"', h)
print("links", len(links))
for m in re.finditer(r'.{80}北师大.{160}', h):
    s = m.group(0).replace("\n"," ")
    if "数学" in s:
        out.append(s)
io.open(r"C:\goupibxb\mathapp\content\scan_out.txt", "w", encoding="utf-8").write("\n---\n".join(out[:40]))
print("hits", len(out))
# also find any href with pdf
pdfs = [l for l in links if "pdf" in l.lower()][:10]
io.open(r"C:\goupibxb\mathapp\content\scan_links.txt", "w", encoding="utf-8").write("\n".join(pdfs))
print("pdf links", len(pdfs))
