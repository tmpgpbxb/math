# -*- coding: utf-8 -*-
import json, io, os, math
D = r"C:\goupibxb\mathapp\site\data"
C = r"C:\goupibxb\mathapp\content"
ex = json.load(io.open(os.path.join(D, "exercises.json"), encoding="utf-8"))
os.makedirs(os.path.join(C, "vision_tasks"), exist_ok=True)
os.makedirs(os.path.join(C, "vision", "ex"), exist_ok=True)
chunks = []
summary = []
for b in ex["books"]:
    k = b["key"]
    pages = [e["page"] for e in b["exercises"]]
    summary.append("%s: %d pages %s" % (k, len(pages), pages[:6]))
    os.makedirs(os.path.join(C, "vision", "ex", k), exist_ok=True)
    n = 20
    for i in range(0, len(pages), n):
        chunks.append({"book": k, "pages": pages[i:i+n]})
json.dump({"chunks": chunks}, io.open(os.path.join(C, "vision_tasks", "ex_chunks.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print("chunks:", len(chunks))
for k, pages in ((b["key"], [e["page"] for e in b["exercises"]]) for b in ex["books"]):
    print(k, len(pages), "pages:", ",".join(map(str, pages)))
