import json, io, os
C = r"C:\goupibxb\mathapp\content"
chunks = json.load(io.open(os.path.join(C, "vision_tasks", "book_chunks.json"), encoding="utf-8"))["chunks"]
out = []
for i, ch in enumerate(chunks):
    out.append("%d|%s|%s" % (i, ch["book"], ",".join(map(str, ch["pages"]))))
io.open(os.path.join(C, "book_chunks_lines.txt"), "w", encoding="utf-8").write("\n".join(out))
print("ok")
