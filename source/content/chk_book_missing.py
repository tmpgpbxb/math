import os, json, io
C = r"C:\goupibxb\mathapp\content"
chunks = json.load(io.open(os.path.join(C, "vision_tasks", "book_chunks.json"), encoding="utf-8"))["chunks"]
for i in (13,14,15,16,17,8,11,12,9,10):
    ch = chunks[i]; k = ch["book"]
    miss = [p for p in ch["pages"] if not os.path.exists(os.path.join(C, "vision", "book", k, "%03d.txt" % p))]
    print(i, k, "missing", len(miss), miss[:20])
