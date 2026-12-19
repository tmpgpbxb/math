import json, io
d = json.load(io.open(r"C:\goupibxb\mathapp\site\data\answers.json", encoding="utf-8"))
b = d["books"][0]
print("books", [(x["key"], len(x["sections"])) for x in d["books"]])
s = b["sections"][1]
print("section:", s["section"], "studentPage:", s.get("studentPage"), "teacherPage:", s["teacherPage"])
io.open(r"C:\goupibxb\mathapp\content\ans_sample.txt", "w", encoding="utf-8").write(s["text"][:700])
e = json.load(io.open(r"C:\goupibxb\mathapp\site\data\exercises.json", encoding="utf-8"))
print("ex sample:", {k: e["books"][0]["exercises"][0].get(k) for k in ("page","section")})
