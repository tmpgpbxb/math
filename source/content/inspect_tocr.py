import json, io, os
D = r"C:\goupibxb\mathapp\content\tocr"
for k in ("book_7a.json","book_9b.json"):
    d = json.load(io.open(os.path.join(D,k), encoding="utf-8"))
    print("==",k, type(d).__name__, len(d) if hasattr(d,"__len__") else "")
    if isinstance(d, dict):
        print("keys:", list(d.keys())[:6])
        for kk in list(d.keys())[:2]:
            v = d[kk]
            print(kk, type(v).__name__, (len(v) if hasattr(v,'__len__') else ''), str(v)[:200])
    else:
        print(str(d[:2])[:400])
