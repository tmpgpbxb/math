import json, io, re
pages = json.load(io.open(r"C:\goupibxb\mathapp\content\tocr\book_7b.json", encoding="utf-8"))["pages"]
out = []
for i, p in enumerate(pages):
    t = re.sub(r"\s+", "", p)
    for m in re.finditer(r"习题(\d)[.．·,，](\d)", t):
        out.append("%d: %s ... %s" % (i+1, m.group(0), t[max(0,m.start()-25):m.start()+60]))
io.open(r"C:\goupibxb\mathapp\content\7b_tbook_hits.txt", "w", encoding="utf-8").write("\n".join(out[:80]))
print("matches", len(out))
