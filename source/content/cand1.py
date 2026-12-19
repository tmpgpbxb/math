import json, io, glob, re
from collections import Counter
texts = []
for f in glob.glob(r"C:\goupibxb\mathapp\content\ocr\book_*.json") + glob.glob(r"C:\goupibxb\mathapp\content\tocr\book_*.json"):
    d = json.load(io.open(f, encoding="utf-8"))
    texts.extend(d["pages"])
t = "\n".join(texts)
cands = ["上圄", "圄", "粼学", "粼", "如圈", "三形", "乖直", "乖线", "内客", "深人", "儿何", "倩测", "几材", "亠", "丿", "习处", "处题", "一兀", "二兀", "习題"]
out = []
for c in cands:
    n = t.count(c)
    hit = 0
    ctx = []
    for m in re.finditer(re.escape(c), t):
        ctx.append(t[max(0,m.start()-8):m.start()+len(c)+8].replace("\n"," "))
        hit += 1
        if hit >= 3: break
    out.append("%s x%d | %s" % (c, n, " || ".join(ctx)))
io.open(r"C:\goupibxb\mathapp\content\cand1.txt", "w", encoding="utf-8").write("\n".join(out))
print("ok")
