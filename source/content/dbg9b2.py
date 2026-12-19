import json, io, re
pages = json.load(io.open(r"C:\goupibxb\mathapp\content\ocr\book_9b.json", encoding="utf-8"))["pages"]
out = []
for i, p in enumerate(pages):
    t = re.sub(r"\s+", "", p)
    for m in re.finditer(r"(习[题題处]|复习[题題]|练[习刁])", t):
        out.append("p%d: %s" % (i+1, t[max(0,m.start()-6):m.start()+26]))
        break
out2 = []
for i, p in enumerate(pages):
    t = re.sub(r"\s+", "", p)
    if "习题" in t or "习題" in t or "习处" in t:
        j = max(t.find("习题"), t.find("习題"), t.find("习处"))
        out2.append("P%d: %s" % (i+1, t[max(0,j-10):j+40]))
io.open(r"C:\goupibxb\mathapp\content\dbg9b2.txt", "w", encoding="utf-8").write("ALL 习*:\n" + "\n".join(out) + "\n\n习题 pages:\n" + "\n".join(out2))
print("ok")
