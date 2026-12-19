# -*- coding: utf-8 -*-
import json, io, os
D = r"C:\goupibxb\mathapp\site\data"
C = r"C:\goupibxb\mathapp\content"
ex = json.load(io.open(os.path.join(D, "exercises.json"), encoding="utf-8"))
exmap = {}
for b in ex["books"]:
    exmap[b["key"]] = set(e["page"] for e in b["exercises"])
tasks = []
for k in ("7a","7b","8a","8b","9a","9b"):
    pages_dir = os.path.join(C, "pages", k)
    allpages = sorted(int(f.split(".")[0]) for f in os.listdir(pages_dir) if f.endswith(".jpg"))
    nonexp = [p for p in allpages if p not in exmap[k]]
    tasks.append((k, nonexp))
    print(k, "all", len(allpages), "ex", len(exmap[k]), "nonex", len(nonexp))
json.dump({k: v for k, v in tasks}, io.open(os.path.join(C, "vision_tasks", "rapid_pages.json"), "w", encoding="utf-8"), ensure_ascii=False)
# check 7a vision extras
vp = os.path.join(C, "vision", "ex", "7a")
files = sorted(int(f.split(".")[0]) for f in os.listdir(vp) if f.endswith(".txt"))
extra = sorted(set(files) - exmap["7a"])
missing = sorted(exmap["7a"] - set(files))
print("7a vision files", len(files), "extra", extra, "missing", missing)
