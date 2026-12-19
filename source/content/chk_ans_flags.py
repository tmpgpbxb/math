import os, re, io, json
C = r"C:\goupibxb\mathapp\content"
tasks = {t["id"]: t for t in json.load(io.open(os.path.join(C, "vision_tasks", "ans_tasks.json"), encoding="utf-8"))["tasks"]}
flags = []
for k in ("7a","7b","8a","8b","9a","9b"):
    d = os.path.join(C, "vision", "ans", k)
    if not os.path.isdir(d): continue
    for f in sorted(os.listdir(d)):
        if not f.endswith(".txt"): continue
        t = io.open(os.path.join(d, f), encoding="utf-8").read()
        if "需扩页" in t or "未找到" in t:
            tid = "%s_%s" % (k, f[:2])
            task = tasks.get(tid, {})
            flags.append((tid, task.get("printed"), "需扩页" if "需扩页" in t else "未找到"))
print("flags:", flags)
