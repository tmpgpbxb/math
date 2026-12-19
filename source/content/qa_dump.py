import json, io
kn = json.load(io.open(r"C:\goupibxb\mathapp\site\data\knowledge.json", encoding="utf-8"))
pr = json.load(io.open(r"C:\goupibxb\mathapp\site\data\problems.json", encoding="utf-8"))
out = []
for g in kn["grades"]:
    for c in g["chapters"]:
        for i, e in enumerate(c.get("exercises") or []):
            o = e["options"]
            out.append("%s | %s #%d | Q: %s | A.%s B.%s C.%s D.%s | 答案 %s | 析: %s" % (
                g["grade"], c["title"], i+1, e["q"], o[0], o[1], o[2], o[3], "ABCD"[e["answer"]], e.get("explain","")))
io.open(r"C:\goupibxb\mathapp\content\qa_chapter_ex.txt", "w", encoding="utf-8").write("\n".join(out))
out2 = []
for i, q in enumerate(pr["questions"]):
    o = q["options"]
    out2.append("%d | topic=%s | Q: %s | A.%s B.%s C.%s D.%s | 答案 %s | 析: %s" % (
        i+1, q.get("topic",""), q["q"], o[0], o[1], o[2], o[3], "ABCD"[q["answer"]], q.get("explain","")))
io.open(r"C:\goupibxb\mathapp\content\qa_problems.txt", "w", encoding="utf-8").write("\n".join(out2))
print("written", len(out), len(out2))
