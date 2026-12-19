import json, io
kn = json.load(io.open(r"C:\goupibxb\mathapp\site\data\knowledge.json", encoding="utf-8"))
pr = json.load(io.open(r"C:\goupibxb\mathapp\site\data\problems.json", encoding="utf-8"))
ls = json.load(io.open(r"C:\goupibxb\mathapp\site\data\lessons.json", encoding="utf-8"))
bk = json.load(io.open(r"C:\goupibxb\mathapp\site\data\books.json", encoding="utf-8"))
print("knowledge grades", len(kn["grades"]), "chapters", sum(len(g["chapters"]) for g in kn["grades"]))
bad = 0
for g in kn["grades"]:
    print(g["grade"], "key", g.get("key"), "chapters", len(g["chapters"]))
    for c in g["chapters"]:
        ex = c.get("exercises") or []
        if not c.get("content"): print("  EMPTY content", c["title"]); bad += 1
        if len(ex) != 2: print("  exercises count", len(ex), c["title"])
        for e in ex:
            o = e.get("options") or []
            a = e.get("answer")
            if len(o) != 4 or not isinstance(a, int) or a < 0 or a > 3:
                print("  BAD exercise", c["title"], e.get("q"), "opts", len(o), "ans", a); bad += 1
print("problems keys", list(pr.keys()))
qs = pr.get("problems") or pr.get("questions") or []
print("problems", len(qs))
for q in qs:
    o = q.get("options") or []
    a = q.get("answer")
    if len(o) != 4 or not isinstance(a, int) or a < 0 or a > 3:
        print("  BAD problem", q.get("q"), len(o), a); bad += 1
print("lessons", len(ls.get("lessons", [])), "books", len(bk.get("books", [])))
print("bad", bad)
