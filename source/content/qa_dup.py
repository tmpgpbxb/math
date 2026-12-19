import json, io, re
kn = json.load(io.open(r"C:\goupibxb\mathapp\site\data\knowledge.json", encoding="utf-8"))
pr = json.load(io.open(r"C:\goupibxb\mathapp\site\data\problems.json", encoding="utf-8"))
def dup(opts):
    norm = [re.sub(r"\s+", "", o) for o in opts]
    return len(set(norm)) != len(norm)
for q in pr["questions"]:
    if dup(q["options"]): print("DUP problem:", q["q"], q["options"])
for g in kn["grades"]:
    for c in g["chapters"]:
        for e in c.get("exercises") or []:
            if dup(e["options"]): print("DUP ex:", c["title"], e["q"], e["options"])
            if not (0 <= e["answer"] < len(e["options"])): print("BAD ans", e["q"])
print("dup check done")
