import json, io
ans = json.load(io.open(r"C:\goupibxb\mathapp\site\data\answers.json", encoding="utf-8"))
b = ans["books"][0]
print("7a answers:", [(s["section"], s.get("studentPage"), s["teacherPage"]) for s in b["sections"][:8]])
ex = json.load(io.open(r"C:\goupibxb\mathapp\site\data\exercises.json", encoding="utf-8"))
items = ex["books"][0]["exercises"]
print("7a ex first 8:", [(it["page"], it.get("section"), it["text"][:18].replace("\n"," ")) for it in items[:8]])
from collections import Counter
print(Counter(it.get("section") for it in items))
