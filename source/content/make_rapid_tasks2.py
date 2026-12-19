import json, io, os
C = r"C:\goupibxb\mathapp\content"
D = r"C:\goupibxb\mathapp\site\data"
ex = json.load(io.open(os.path.join(C, "orig", "exercises.json"), encoding="utf-8"))
tasks = {}
for b in ex["books"]:
    k = b["key"]
    want = set(e["page"] for e in b["exercises"])
    n = len(json.load(io.open(os.path.join(C, "orig", "booktext", k + ".json"), encoding="utf-8"))["pages"])
    rem = []
    for p in range(1, n + 1):
        if p in want: continue
        if os.path.exists(os.path.join(C, "vision", "book", k, "%03d.txt" % p)): continue
        if os.path.exists(os.path.join(C, "rapid", k, "%03d.txt" % p)) and os.path.getsize(os.path.join(C, "rapid", k, "%03d.txt" % p)) > 20: continue
        rem.append(p)
    tasks[k] = rem
    print(k, "remaining", len(rem))
json.dump(tasks, io.open(os.path.join(C, "vision_tasks", "rapid_pages2.json"), "w", encoding="utf-8"))
