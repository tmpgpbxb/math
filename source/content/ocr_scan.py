import json, io, re, glob
from collections import Counter

texts = []
for f in glob.glob(r"C:\goupibxb\mathapp\content\ocr\book_*.json") + glob.glob(r"C:\goupibxb\mathapp\content\tocr\book_*.json"):
    d = json.load(io.open(f, encoding="utf-8"))
    texts.extend(d["pages"])
alltext = "\n".join(texts)
print("pages", len(texts), "chars", len(alltext))
c = Counter(ch for ch in alltext if '\u4e00' <= ch <= '\u9fff')
rare = [(ch, n) for ch, n in c.items() if n <= 3]
print("unique cjk", len(c), "rare", len(rare))

pats = ["一兀", "函教", "函数", "习題", "习题", "复习題", "复习题", "童", "覃", "丿", "亠", "艹", "彐", "冫", "冖", "氵", "丨", "丬", "攵", "尢", "兀", "灬", "扌", "讠", "钅", "纟", "阝", "辶", "宀", "厂", "广", "疒", "礻", "衤", "页", "贝"]
for p in pats:
    print("PAT", repr(p), alltext.count(p))
# find contexts of very common suspicious chars
for ch in ["丿", "亠", "彐", "冫", "丨", "艹", "兀", "童", "覃", "函", "教"]:
    ctx = Counter()
    for m in re.finditer(re.escape(ch), alltext):
        s = alltext[max(0, m.start()-2):m.start()+3].replace("\n", " ")
        ctx[s] += 1
    top = ctx.most_common(8)
    print("CTX", ch, top)
