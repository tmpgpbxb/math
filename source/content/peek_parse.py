import json, io, os
D = r"C:\goupibxb\mathapp\site\data"
ex = json.load(io.open(os.path.join(D, "exercises.json"), encoding="utf-8"))
for k in ("7b", "8a"):
    b = [x for x in ex["books"] if x["key"] == k][0]
    print("==", k, "first 6:")
    for e in b["exercises"][:6]:
        print("  img", e["img"], "page", e["page"], "sec", (e["section"] or "").encode("unicode_escape").decode())
    print("  review pages:")
    for e in b["exercises"]:
        if "复习题" in (e["section"] or ""):
            print("   img", e["img"], "page", e["page"], e["section"].encode("unicode_escape").decode())
ans = json.load(io.open(os.path.join(D, "answers.json"), encoding="utf-8"))
for k in ("7b",):
    b = [x for x in ans["books"] if x["key"] == k][0]
    print("== ans", k, len(b["sections"]))
    for s in b["sections"]:
        print("  %-14s T=%-4s sp=%-4s len=%d" % (s["section"], s["teacherPage"], s.get("studentPage"), len(s["text"])))
