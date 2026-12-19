import json, io
for k in ("7b","9b"):
    d = json.load(io.open(r"C:\goupibxb\mathapp\site\data\bookchapters\%s.json" % k, encoding="utf-8"))
    print(k, [(c["title"], c["start"]+1, c["end"]) for c in d["chapters"]])
    print("  first text:", d["chapters"][0]["text"][:120].replace("\n"," "))
ex = json.load(io.open(r"C:\goupibxb\mathapp\site\data\exercises.json", encoding="utf-8"))
for b in ex["books"]:
    from collections import Counter
    c = Counter(it.get("section") for it in b["exercises"])
    print(b["key"], len(b["exercises"]), "sections:", [(k, v) for k, v in c.items() if k][:8])
