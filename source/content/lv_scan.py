import re, io
h = io.open(r"C:\goupibxb\mathapp\content\lvhuadai.html", encoding="utf-8", errors="ignore").read()
print("len", len(h))
print("title:", re.findall(r"<title[^>]*>(.*?)</title>", h, re.S)[:2])
print("h1/h2:", [re.sub(r"<[^>]+>","",x).strip()[:80] for x in re.findall(r"<h[12][^>]*>(.*?)</h[12]>", h, re.S)][:12])
print("links:", sorted(set(re.findall(r'(?:href|src)="([^"]+)"', h)))[:30])
