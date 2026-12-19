import json, io
out = []
for k in ["7a","7b","8a","8b","9a","9b"]:
    pages = json.load(io.open(r"C:\goupibxb\mathapp\content\ocr\book_%s.json" % k, encoding="utf-8"))["pages"]
    for i, p in enumerate(pages[:14]):
        if "目录" in p or (i >= 3 and i <= 8 and len(p) > 80 and ("章" in p or "回顾与思考" in p)):
            out.append("=== %s page %d ===\n%s" % (k, i+1, p))
io.open(r"C:\goupibxb\mathapp\content\toc_dump2.txt","w",encoding="utf-8").write("\n\n".join(out))
print("pages", len(out))
