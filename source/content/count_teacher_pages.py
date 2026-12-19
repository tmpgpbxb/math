import json, io, os
D = r"C:\goupibxb\mathapp\site\data"
C = r"C:\goupibxb\mathapp\content"
ans = json.load(io.open(os.path.join(D, "answers.json"), encoding="utf-8"))
out = []
for b in ans["books"]:
    k = b["key"]
    secs = b["sections"]
    tpages = [s["teacherPage"] for s in secs]
    tcount = len(json.load(io.open(os.path.join(C, "tocr", "book_%s.json" % k), encoding="utf-8"))["pages"])
    print(k, "sections", len(secs), "teacherPage min/max", min(tpages), max(tpages), "teacherPages", tcount)
    # pages needed: from each section teacherPage to next section page-1 (or max)
    need = set()
    for i, s in enumerate(secs):
        a = s["teacherPage"]
        bnext = secs[i+1]["teacherPage"] if i+1 < len(secs) else tcount + 1
        for p in range(a, min(bnext, tcount + 1)):
            need.add(p)
    out.append("%s: need ~%d teacher pages" % (k, len(need)))
    print("  ", out[-1])
print("total sections", sum(len(b["sections"]) for b in ans["books"]))
print("tbook_map exists:", os.path.exists(os.path.join(C, "tbook_map.json")))
if os.path.exists(os.path.join(C, "tbook_map.json")):
    m = json.load(io.open(os.path.join(C, "tbook_map.json"), encoding="utf-8"))
    print("tbook_map keys:", list(m.keys())[:5] if isinstance(m, dict) else type(m))
    print(str(m)[:300])
