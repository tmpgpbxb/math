import json, io, os
D = r"C:\goupibxb\mathapp\site\data"
ans = json.load(io.open(os.path.join(D, "answers.json"), encoding="utf-8"))
# which answer files still carry need-more, and are chosen?
used = {}
for b in ans["books"]:
    for s in b["sections"]:
        if s["section"] == "复习题": continue
        used[(b["key"], s["section"])] = s
for b in ans["books"]:
    for s in b["sections"]:
        t = s["text"]
        if len(t) < 120:
            print("SHORT", b["key"], s["section"], s["teacherPage"], "len", len(t))
