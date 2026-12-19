import json, io, os, re
D = r"C:\goupibxb\mathapp\site\data"
C = r"C:\goupibxb\mathapp\content"
ex = json.load(io.open(os.path.join(D, "exercises.json"), encoding="utf-8"))
for b in ex["books"]:
    k = b["key"]
    if k not in ("8b","9b"): continue
    want = set(e["page"] for e in b["exercises"])
    have = set(int(f[:3]) for f in os.listdir(os.path.join(C, "vision", "ex", k)) if re.fullmatch(r"\d{3}\.txt", f))
    print(k, "missing", sorted(want - have))
