import json, io, re
pages = json.load(io.open(r"C:\goupibxb\mathapp\content\tocr\book_7b.json", encoding="utf-8"))["pages"]
out = []
for i, p in enumerate(pages):
    t = re.sub(r"\s+", "", p)
    if "复习" in t:
        j = t.find("复习")
        out.append("%d: pos=%d | %s" % (i+1, j, t[max(0,j-15):j+35]))
out.append("---- no-dot 习题 patterns ----")
for i, p in enumerate(pages):
    t = re.sub(r"\s+", "", p)
    for m in re.finditer(r"习[题題](\d)(\d)(?!\d)", t):
        out.append("%d: %s | %s" % (i+1, m.group(0), t[max(0,m.start()-10):m.start()+30]))
        break
io.open(r"C:\goupibxb\mathapp\content\dbg_7b.txt", "w", encoding="utf-8").write("\n".join(out[:80]))
print("ok", len(out))
