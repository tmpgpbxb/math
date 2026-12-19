import json, io, os
C = r"C:\goupibxb\mathapp\content"
tasks = json.load(io.open(os.path.join(C, "vision_tasks", "ans_tasks.json"), encoding="utf-8"))["tasks"]
groups = {"7a": [range(0, 12), range(12, 23)],
          "7b": [range(0, 13), range(13, 25)],
          "8a": [range(0, 10), range(10, 20), range(20, 31)],
          "8b": [range(0, 12), range(12, 23)],
          "9a": [range(0, 10), range(10, 19), range(19, 28)],
          "9b": [range(0, 6)]}
chunks = []
for k, rs in groups.items():
    for r in rs:
        ids = ["%s_%02d" % (k, i) for i in r]
        chunks.append({"id": len(chunks), "book": k, "ids": ids,
                       "sections": [t["section"] for t in tasks if t["id"] in ids]})
json.dump({"chunks": chunks}, io.open(os.path.join(C, "vision_tasks", "ans_chunks.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print("answer chunks", len(chunks))
for c in chunks:
    print(c["id"], c["book"], c["ids"][0], "..", c["ids"][-1], "n", len(c["ids"]))
