import json, io, os, re
C = r"C:\goupibxb\mathapp\content"
D = r"C:\goupibxb\mathapp\site\data"
ans = json.load(io.open(os.path.join(D, "answers.json"), encoding="utf-8"))
have = {b["key"]: [s["section"] for s in b["sections"]] for b in ans["books"]}
for k in ("7a","7b","8a"):
    heads = []
    d = os.path.join(C, "vision", "ex", k)
    for f in sorted(os.listdir(d)):
        t = io.open(os.path.join(d, f), encoding="utf-8").read()
        tt = re.sub(r"\s+", "", t)
        m = re.search(r"习[题題](\d)[.．·,，]?(\d)", tt)
        if m and ("习题 %s.%s" % (m.group(1), m.group(2))) not in heads:
            heads.append("习题 %s.%s" % (m.group(1), m.group(2)))
    print(k, "headings:", heads)
    print("   answers:", have[k])
