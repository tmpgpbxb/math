import json, io
kn = json.load(io.open(r"C:\goupibxb\mathapp\site\data\knowledge.json", encoding="utf-8"))
out = []
for g in kn["grades"]:
    for c in g["chapters"]:
        out.append("### %s / %s\n%s" % (g["grade"], c["title"], c.get("content","")))
io.open(r"C:\goupibxb\mathapp\content\qa_content.txt", "w", encoding="utf-8").write("\n\n".join(out))
print("chars", sum(len(x) for x in out))
