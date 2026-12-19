import json, io
c = json.load(io.open(r"C:\goupibxb\mathapp\content\pep_catalog.json", encoding="utf-8"))
print(type(c), len(c))
items = c if isinstance(c, list) else c.get("books") or c.get("items") or list(c.values())[0]
print(type(items), len(items))
hits = []
for it in items:
    s = json.dumps(it, ensure_ascii=False)
    if "数学" in s and "北师" in s and ("初中" in s or "七年级" in s or "八年级" in s or "九年级" in s):
        hits.append(it)
print("hits", len(hits))
io.open(r"C:\goupibxb\mathapp\content\pep_hits.json","w",encoding="utf-8").write(json.dumps(hits[:30], ensure_ascii=False, indent=1))
