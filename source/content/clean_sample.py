import json, io
def load(p):
    return json.load(io.open(p, encoding="utf-8"))
cur = load(r"C:\goupibxb\mathapp\site\data\booktext\7a.json")["pages"]
old = load(r"C:\goupibxb\mathapp\content\pre_clean\booktext_7a.json")["pages"]
out = []
for i in (12, 20, 29):
    out.append("=== page %d OLD ===\n%s" % (i+1, old[i][:600]))
    out.append("=== page %d NEW ===\n%s" % (i+1, cur[i][:600]))
ans = load(r"C:\goupibxb\mathapp\site\data\answers.json")["books"][0]["sections"][1]
out.append("=== answer 7a %s ===\n%s" % (ans["section"], ans["text"][:600]))
ch = load(r"C:\goupibxb\mathapp\site\data\bookchapters\7a.json")["chapters"][0]
out.append("=== chapter 7a %s ===\n%s" % (ch["title"], ch["text"][:600]))
exd = load(r"C:\goupibxb\mathapp\site\data\exercises.json")["books"][0]["exercises"][2]
out.append("=== exercise page %d ===\n%s" % (exd["page"]+1, exd["text"][:500]))
io.open(r"C:\goupibxb\mathapp\content\clean_sample.txt", "w", encoding="utf-8").write("\n\n".join(out))
print("ok")
