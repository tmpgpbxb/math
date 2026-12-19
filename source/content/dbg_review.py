import json, io, os
D = r"C:\goupibxb\mathapp\site\data"
ex = json.load(io.open(os.path.join(D, "exercises.json"), encoding="utf-8"))
for b in ex["books"]:
    if b["key"] not in ("7b","8a"): continue
    print("==", b["key"])
    for e in b["exercises"]:
        if "复习题" in (e.get("section") or ""):
            print("  img", e["img"], "page", e["page"], "sec", e["section"].encode("unicode_escape").decode())
