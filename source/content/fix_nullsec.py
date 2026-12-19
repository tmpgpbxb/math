import json, io
p = r"C:\goupibxb\mathapp\site\data\exercises.json"
d = json.load(io.open(p, encoding="utf-8"))
n = 0
for b in d["books"]:
    for it in b["exercises"]:
        if it.get("section") is None:
            it["section"] = ""
            n += 1
json.dump(d, io.open(p, "w", encoding="utf-8"), ensure_ascii=False)
print("nulls -> empty:", n)
