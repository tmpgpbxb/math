import json, io, glob
out = []
ans = json.load(io.open(r"C:\goupibxb\mathapp\site\data\answers.json", encoding="utf-8"))
out.append("sections per book: " + str([(b["key"], len(b["sections"])) for b in ans["books"]]))
for b in ans["books"][:2]:
    for s in b["sections"][:3]:
        out.append("--- %s %s (teacher p%d, studentPage %s) ---\n%s" % (b["key"], s["section"], s["teacherPage"]+1, s.get("studentPage"), s["text"][:260]))
ch = json.load(io.open(r"C:\goupibxb\mathapp\site\data\bookchapters\7b.json", encoding="utf-8"))["chapters"][0]
out.append("--- chapter 7b %s ---\n%s" % (ch["title"], ch["text"][:300]))
ex = json.load(io.open(r"C:\goupibxb\mathapp\site\data\exercises.json", encoding="utf-8"))["books"][1]["exercises"][3]
out.append("--- 7b exercise p%d %s ---\n%s" % (ex["page"]+1, ex.get("section"), ex["text"][:250]))
io.open(r"C:\goupibxb\mathapp\content\clean_check2.txt", "w", encoding="utf-8").write("\n\n".join(out))
print("ok")
