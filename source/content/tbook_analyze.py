import json, io, re
pages = json.load(io.open(r"C:\goupibxb\mathapp\content\tocr\book_7a.json", encoding="utf-8"))["pages"]
print("pages", len(pages))
out = []
for i, p in enumerate(pages):
    if "答案" in p or "参考答案" in p or "习题" in p[:120]:
        out.append("%d: %s" % (i + 1, re.sub(r"\s+", " ", p[:90])))
io.open(r"C:\goupibxb\mathapp\content\tbook_7a_hits.txt", "w", encoding="utf-8").write("\n".join(out[:60]))
print("hits", len(out))
for i in range(4, 9):
    io.open(r"C:\goupibxb\mathapp\content\tbook_7a_toc.txt", "a", encoding="utf-8").write("== p%d ==\n%s\n" % (i+1, pages[i][:900]))
