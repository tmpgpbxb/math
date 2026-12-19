import json, io, os, re
C = r"C:\goupibxb\mathapp\content"
tasks = {t["id"]: t for t in json.load(io.open(os.path.join(C, "vision_tasks", "ans_tasks.json"), encoding="utf-8"))["tasks"]}
out = []
for k in ("7a","7b","8a","8b","9a","9b"):
    d = os.path.join(C, "vision", "ans", k)
    if not os.path.isdir(d): continue
    for f in sorted(os.listdir(d)):
        if not f.endswith(".txt"): continue
        t = io.open(os.path.join(d, f), encoding="utf-8").read().strip()
        first = t.split("\n")[0][:30] if t else ""
        tid = "%s_%s" % (k, f[:2])
        task = tasks.get(tid, {})
        flag = ("需扩页" if "需扩页" in t else "") + ("未找到" if "未找到" in t else "")
        out.append("%s task=[%s] first=[%s] %s" % (tid, task.get("section",""), first, flag))
io.open(os.path.join(C, "ans_firstlines.txt"), "w", encoding="utf-8").write("\n".join(out))
print("written", len(out))
