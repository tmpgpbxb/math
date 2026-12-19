import json, io, re
pages = json.load(io.open(r"C:\goupibxb\mathapp\content\ocr\book_9b.json", encoding="utf-8"))["pages"]
out = []
out.append("pages %d" % len(pages))
for i in range(0, 6):
    out.append("== p%d ==\n%s" % (i+1, pages[i][:300]))
cnt = 0
for i, p in enumerate(pages):
    t = re.sub(r"\s+", "", p)
    for kw in ("习题", "随堂", "复习题", "习題", "习处"):
        j = t.find(kw)
        if j >= 0:
            out.append("p%d [%s]: %s" % (i+1, kw, t[max(0,j-8):j+30]))
            cnt += 1
            break
out.append("hits %d" % cnt)
io.open(r"C:\goupibxb\mathapp\content\dbg9b.txt", "w", encoding="utf-8").write("\n".join(out[:60]))
print("ok")
