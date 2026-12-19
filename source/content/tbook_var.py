import json, io, re
pages = json.load(io.open(r"C:\goupibxb\mathapp\content\tocr\book_7b.json", encoding="utf-8"))["pages"]
out = []
for i, p in enumerate(pages):
    t = re.sub(r"\s+", "", p)
    if "复习" in t or "习題" in t or "习彐" in t or "习題" in t:
        j = max(t.find("复习"), t.find("习題"))
        out.append("%d: %s" % (i+1, t[max(0,j-20):j+50]))
io.open(r"C:\goupibxb\mathapp\content\7b_var.txt","w",encoding="utf-8").write("\n".join(out[:40]))
print(len(out))
