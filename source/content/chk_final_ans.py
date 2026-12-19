import json, io, os
D = r"C:\goupibxb\mathapp\site\data"
ans = json.load(io.open(os.path.join(D, "answers.json"), encoding="utf-8"))
tot = 0
for b in ans["books"]:
    tot += len(b["sections"])
    print(b["key"], len(b["sections"]), " | ".join(s["section"] for s in b["sections"]))
print("total", tot)
# flagged content still present?
for b in ans["books"]:
    for s in b["sections"]:
        if "需扩页" in s["text"] or "未找到" in s["text"] or len(s["text"]) < 60:
            print("CHECK", b["key"], s["section"], s["teacherPage"], "len", len(s["text"]), s["text"][:40].encode("unicode_escape").decode())
