import json, io, re
d = json.load(io.open(r"C:\goupibxb\mathapp\content\ocr\book_7a.json", encoding="utf-8"))
pages = d["pages"]
print("pages", len(pages))
out = []
for i, p in enumerate(pages[:8]):
    out.append("=== PAGE %d ===\n%s" % (i, p[:600]))
io.open(r"C:\goupibxb\mathapp\content\ocr_view_7a.txt","w",encoding="utf-8").write("\n".join(out))
# chapter headings
for i, p in enumerate(pages):
    for line in p.split("\n"):
        s = line.strip()
        if re.match(r"^第[一二三四五六七八九十]+章", s) and len(s) < 30:
            print(i, s)
