import json, io
D = r"C:\goupibxb\mathapp\site\data"
ans = json.load(io.open(D + r"\answers.json", encoding="utf-8"))
for b in ans["books"]:
    print("==", b["key"], "==")
    print(" | ".join("%s@%d" % (s["section"], s["teacherPage"]) for s in b["sections"]))
