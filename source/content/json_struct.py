import json, io
out = []
for name in ["lessons.json","knowledge.json","exercises.json","answers.json"]:
    d = json.load(io.open(r"C:\goupibxb\mathapp\site\data" + "\\" + name, encoding="utf-8"))
    out.append("== %s keys %s" % (name, list(d.keys())))
    if name == "lessons.json":
        out.append(json.dumps(d["lessons"][:3], ensure_ascii=False)[:500])
    if name == "knowledge.json":
        out.append("grade keys %s chapter keys %s" % (list(d["grades"][0].keys()), list(d["grades"][0]["chapters"][0].keys())))
    if name == "exercises.json":
        out.append("book keys %s item keys %s" % (list(d["books"][0].keys()), list(d["books"][0]["exercises"][0].keys())))
    if name == "answers.json":
        out.append("book keys %s sec keys %s" % (list(d["books"][0].keys()), list(d["books"][0]["sections"][0].keys())))
io.open(r"C:\goupibxb\mathapp\content\json_struct_out.txt", "w", encoding="utf-8").write("\n".join(out))
print("ok")
