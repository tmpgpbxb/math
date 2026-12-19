import json, io, re
for k in ["9a","9b"]:
    pages = json.load(io.open(r"C:\goupibxb\mathapp\content\ocr\book_%s.json" % k, encoding="utf-8"))["pages"]
    out = []
    for i, p in enumerate(pages):
        head = re.sub(r"\s+", "", p[:70])
        if any(w in head for w in ("函数", "相似", "视图", "概率", "平行四边形", "圆", "三角形")):
            out.append("%s p%d: %s" % (k, i+1, head[:70]))
    io.open(r"C:\goupibxb\mathapp\content\fun_heads_%s.txt" % k, "w", encoding="utf-8").write("\n".join(out))
print("ok")
