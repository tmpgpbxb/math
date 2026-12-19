import os, io, json
D = r"C:\goupibxb\mathapp\content\vision\ans\9b"
for f in sorted(os.listdir(D)):
    if f.endswith(".txt") and f[0].isdigit():
        t = io.open(os.path.join(D, f), encoding="utf-8").read().strip()
        print(f, "|", (t.split("\n")[0][:14] if t else ""), "| len", len(t))
    elif f.endswith(".json"):
        print("JSON", f, io.open(os.path.join(D, f), encoding="utf-8").read()[:600])
