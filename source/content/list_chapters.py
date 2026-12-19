import json, io
kn = json.load(io.open(r"C:\goupibxb\mathapp\site\data\knowledge.json", encoding="utf-8"))
for g in kn["grades"]:
    print("==", g["grade"], g["key"])
    for i, c in enumerate(g["chapters"]):
        print("  ", i+1, c["title"])
