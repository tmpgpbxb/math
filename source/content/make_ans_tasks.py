# -*- coding: utf-8 -*-
"""Build answer extraction tasks with ids and 4-page windows."""
import io, json, os
C = r"C:\goupibxb\mathapp\content"
D = r"C:\goupibxb\mathapp\site\data"
ans = json.load(io.open(os.path.join(D, "answers.json"), encoding="utf-8"))
tmap = json.load(io.open(os.path.join(C, "tbook_map.json"), encoding="utf-8"))
tasks = []
os.makedirs(os.path.join(C, "vision", "ans"), exist_ok=True)
for b in ans["books"]:
    k = b["key"]
    m = tmap[k]
    total = int(m["total"])
    offset = int(m["index"]) - 2
    os.makedirs(os.path.join(C, "vision", "ans", k), exist_ok=True)
    for i, s in enumerate(b["sections"]):
        T = s["teacherPage"]
        printed = T - offset
        pages = list(range(max(1, printed - 1), min(total, printed + 2) + 1))
        tasks.append({"id": "%s_%02d" % (k, i), "book": k, "index": i, "section": s["section"],
                      "teacherPage": T, "printed": printed, "pages": pages})
json.dump({"tasks": tasks}, io.open(os.path.join(C, "vision_tasks", "ans_tasks.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print("tasks", len(tasks))
for t in tasks[:4]:
    print(t)
