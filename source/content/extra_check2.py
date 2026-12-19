import json, io
d = json.load(io.open(r"C:\goupibxb\mathapp\site\data\problems.json", encoding="utf-8"))
qs = d["questions"]
out = []
for i, q in enumerate(qs[186:], start=187):
    out.append("%d [%s] %s | A.%s B.%s C.%s D.%s | 答案 %s | %s" % (i, q.get("topic"), q["q"], q["options"][0], q["options"][1], q["options"][2], q["options"][3], "ABCD"[q["answer"]], q.get("explain","")[:80]))
io.open(r"C:\goupibxb\mathapp\content\extra_check2.txt", "w", encoding="utf-8").write("\n".join(out))
print("auto count", len(qs)-186)
