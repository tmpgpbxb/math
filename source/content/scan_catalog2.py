import json, io
c = json.load(io.open(r"C:\goupibxb\mathapp\content\pep_catalog.json", encoding="utf-8"))
print(json.dumps(c[0], ensure_ascii=False)[:400])
s = json.dumps(c, ensure_ascii=False)
print("数学 count", s.count("数学"), "北师 count", s.count("北师"), "北师大", s.count("北师大"))
for it in c:
    st = json.dumps(it, ensure_ascii=False)
    if "数学" in st and ("北师" in st or "北师大" in st):
        print(st[:200])
