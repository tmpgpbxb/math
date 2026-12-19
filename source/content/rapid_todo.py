import os, re, json, time, io
C = r"C:\goupibxb\mathapp\content"
tasks = json.load(io.open(os.path.join(C, "vision_tasks", "rapid_pages.json"), encoding="utf-8"))
for k in ("7a",):
    done = set()
    d = os.path.join(C, "rapid", k)
    if os.path.isdir(d):
        done = set(int(f[:3]) for f in os.listdir(d) if f.endswith(".txt") and os.path.getsize(os.path.join(d, f)) > 20)
    todo = [p for p in tasks[k] if p not in done]
    print(k, "todo", todo[:20])
