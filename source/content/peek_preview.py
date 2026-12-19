import json, io, os
D = r"C:\goupibxb\mathapp\site\data"
ans = json.load(io.open(os.path.join(D, "answers.json"), encoding="utf-8"))
for b in ans["books"][:2]:
    print("==", b["key"], len(b["sections"]))
    for s in b["sections"]:
        print("  %-14s T=%-4s sp=%-4s len=%d" % (s["section"], s["teacherPage"], s.get("studentPage"), len(s["text"])))
ex = json.load(io.open(os.path.join(D, "exercises.json"), encoding="utf-8"))
b = ex["books"][0]
print("7a first 8 exercises:")
for e in b["exercises"][:8]:
    print("  img", e["img"], "page", e["page"], "sec", repr(e["section"]), "len", len(e["text"]))
