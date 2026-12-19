import json, io, glob, re
from collections import Counter
import jieba
jieba.setLogLevel(20)

texts = []
for f in glob.glob(r"C:\goupibxb\mathapp\content\ocr\book_*.json") + glob.glob(r"C:\goupibxb\mathapp\content\tocr\book_*.json"):
    d = json.load(io.open(f, encoding="utf-8"))
    texts.extend(d["pages"])
alltext = "\n".join(texts)
# split into sentences/chunks on punctuation
chunks = re.split(r"[，。、；：？！\s\n]+", alltext)
words = Counter()
for c in chunks:
    if len(c) > 40:
        c = c[:40]
    for w in jieba.cut(c):
        w = w.strip()
        if len(w) >= 2 and re.fullmatch(r"[\u4e00-\u9fff]+", w):
            words[w] += 1
# unknown words: not in jieba dict and freq>=8
unknown = [(w, n) for w, n in words.items() if n >= 8 and w not in jieba.dt.FREQ]
unknown.sort(key=lambda x: -x[1])
out = ["unknown tokens: %d" % len(unknown)]
for w, n in unknown[:200]:
    out.append("%d %s" % (n, w))
io.open(r"C:\goupibxb\mathapp\content\ocr_unknown.txt", "w", encoding="utf-8").write("\n".join(out))
print("unknown", len(unknown))
