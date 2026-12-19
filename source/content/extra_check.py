import json, io
d = json.load(io.open(r"C:\goupibxb\mathapp\site\data\problems.json", encoding="utf-8"))
qs = d["questions"][84:]
out = []
for i, q in enumerate(qs):
    out.append("%d [%s] %s | A.%s B.%s C.%s D.%s | 答案 %s | %s" % (i+1, q.get("topic"), q["q"], q["options"][0], q["options"][1], q["options"][2], q["options"][3], "ABCD"[q["answer"]], q.get("explain","")[:70]))
io.open(r"C:\goupibxb\mathapp\content\extra_check.txt", "w", encoding="utf-8").write("\n".join(out))
print("ok")
