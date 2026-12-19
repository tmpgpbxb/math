import json, io, os
D = r"C:\goupibxb\mathapp\site\data"
ans = json.load(io.open(os.path.join(D, "answers.json"), encoding="utf-8"))
for b in ans["books"]:
    for s in b["sections"]:
        if len(s["text"]) < 100 or "需扩页" in s["text"] or "未找到" in s["text"]:
            print("SHORT", b["key"], s["section"], s["teacherPage"], "len", len(s["text"]), s["text"][:50].encode("unicode_escape").decode())
print("---- review lengths ----")
for b in ans["books"]:
    for s in b["sections"]:
        if s["section"].startswith("复习题"):
            print(b["key"], s["section"].encode("unicode_escape").decode(), "len", len(s["text"]))
