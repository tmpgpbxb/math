import json, io, re
pages = json.load(io.open(r"C:\goupibxb\mathapp\content\tocr\book_9b.json", encoding="utf-8"))["pages"]
out = []
for i, p in enumerate(pages):
    t = re.sub(r"\s+", "", p)
    for m in re.finditer(r"(习[题題]|复习[题題]|参考答案|答案)", t):
        out.append("%d: %s" % (i+1, t[max(0,m.start()-15):m.start()+45]))
        break
io.open(r"C:\goupibxb\mathapp\content\9b_tbook_hits.txt","w",encoding="utf-8").write("\n".join(out[:40]))
print("hits", len(out))
