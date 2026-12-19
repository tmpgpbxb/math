import json, io
d = json.load(io.open(r"C:\goupibxb\mathapp\site\data\bookchapters\7b.json", encoding="utf-8"))
print(list(d.keys()), len(d.get("chapters", [])))
c = d["chapters"][0]
print(list(c.keys()))
print(str(c.get("title"))[:80])
print(str(c.get("content"))[:500])
print("exercises:", len(c.get("exercises", [])))
