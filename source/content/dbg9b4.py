import json, io, re
pages = json.load(io.open(r"C:\goupibxb\mathapp\content\ocr\book_9b.json", encoding="utf-8"))["pages"]
ch = json.load(io.open(r"C:\goupibxb\mathapp\site\data\bookchapters\9b.json", encoding="utf-8"))["chapters"]
out = ["chapters: " + str([(c["title"], c["start"], c["end"]) for c in ch])]
for i, p in enumerate(pages):
    t = re.sub(r"\s+", "", p)
    marks = [k for k in ("知识技能", "数学理解", "问题解决", "联系拓广", "复习题", "回顾与思考") if k in t]
    if marks and i > 4:
        j = t.find("知识技能")
        if j < 0: j = t.find("复习题")
        if j < 0: j = t.find("数学理解")
        out.append("p%d %s | %s" % (i+1, marks, t[max(0,j-12):j+40]))
io.open(r"C:\goupibxb\mathapp\content\dbg9b4.txt", "w", encoding="utf-8").write("\n".join(out[:80]))
print("ok")
