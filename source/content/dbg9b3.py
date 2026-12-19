import json, io
pages = json.load(io.open(r"C:\goupibxb\mathapp\content\ocr\book_9b.json", encoding="utf-8"))["pages"]
out = []
for i in range(8, 16):
    out.append("== p%d ==\n%s" % (i+1, pages[i][:500]))
io.open(r"C:\goupibxb\mathapp\content\dbg9b3.txt", "w", encoding="utf-8").write("\n".join(out))
print("ok")
