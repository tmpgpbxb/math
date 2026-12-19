import os, re, json, io
C = r"C:\goupibxb\mathapp\content"
chunks = json.load(io.open(os.path.join(C, "vision_tasks", "book_chunks.json"), encoding="utf-8"))["chunks"]
for i, ch in enumerate(chunks):
    k = ch["book"]
    have = sum(1 for p in ch["pages"] if os.path.exists(os.path.join(C, "vision", "book", k, "%03d.txt" % p)))
    print(i, k, "pages", len(ch["pages"]), "have", have)
