import json, io, os
D = r"C:\goupibxb\mathapp\site\data"
ans = json.load(io.open(os.path.join(D, "answers.json"), encoding="utf-8"))
for b in ans["books"]:
    if b["key"] in ("8a","7b"):
        print("==", b["key"], len(b["sections"]))
        for s in b["sections"]:
            print("  %-14s T=%-4s sp=%-4s len=%d" % (s["section"], s["teacherPage"], s.get("studentPage"), len(s["text"])))
