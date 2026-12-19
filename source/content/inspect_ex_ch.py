import json, io, os
D = r"C:\goupibxb\mathapp\site\data"
ex = json.load(io.open(os.path.join(D, "exercises.json"), encoding="utf-8"))
b = ex["books"][0]
print("book keys:", list(b.keys()), "title", b["title"])
print("exercise keys:", list(b["exercises"][0].keys()))
print("sample:", json.dumps(b["exercises"][:3], ensure_ascii=False)[:500])
for bb in ex["books"]:
    secs = {}
    for e in bb["exercises"]:
        secs[e.get("section","")] = secs.get(e.get("section",""), 0) + 1
    print(bb["key"], "sections:", secs)
for k in ("7a","7b","8a","8b","9a","9b"):
    d = json.load(io.open(os.path.join(D, "bookchapters", k + ".json"), encoding="utf-8"))
    print("==", k, "chapters", len(d["chapters"]))
    for c in d["chapters"]:
        print("   ", c.get("title"), c.get("start"), c.get("end"), "chars", len(c.get("text","")))
