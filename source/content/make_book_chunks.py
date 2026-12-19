import json, io, os
D = r"C:\goupibxb\mathapp\site\data"
C = r"C:\goupibxb\mathapp\content"
ex = json.load(io.open(os.path.join(D, "exercises.json"), encoding="utf-8"))
chunks = []
for b in ex["books"]:
    k = b["key"]
    expages = set(e["page"] for e in b["exercises"])
    n = len(json.load(io.open(os.path.join(D, "booktext", k + ".json"), encoding="utf-8"))["pages"])
    pages = [p for p in range(1, n + 1) if p not in expages]
    os.makedirs(os.path.join(C, "vision", "book", k), exist_ok=True)
    for i in range(0, len(pages), 35):
        chunks.append({"book": k, "pages": pages[i:i+35]})
json.dump({"chunks": chunks}, io.open(os.path.join(C, "vision_tasks", "book_chunks.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print("book chunks", len(chunks))
for i, c in enumerate(chunks):
    print(i, c["book"], len(c["pages"]), c["pages"][0], "..", c["pages"][-1])
