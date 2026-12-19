import json, io, os, re
D = r"C:\goupibxb\mathapp\site\data"
C = r"C:\goupibxb\mathapp\content"
ex = json.load(io.open(os.path.join(D, "exercises.json"), encoding="utf-8"))
for b in ex["books"]:
    k = b["key"]
    want = set(e["page"] for e in b["exercises"])
    files = os.listdir(os.path.join(C, "vision", "ex", k))
    odd = [f for f in files if not re.fullmatch(r"\d{3}\.txt", f)]
    have = set(int(f[:3]) for f in files if re.fullmatch(r"\d{3}\.txt", f))
    print(k, "want", len(want), "have", len(have), "extra", sorted(have - want), "missing", sorted(want - have)[:12], "odd", odd[:5])
