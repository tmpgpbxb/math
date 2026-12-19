import json, io, re
out = []
for k in ["9a", "9b"]:
    pages = json.load(io.open(r"C:\goupibxb\mathapp\content\ocr\book_%s.json" % k, encoding="utf-8"))["pages"]
    out.append("== " + k + " ==")
    for i, p in enumerate(pages):
        head = re.sub(r"\s+", "", p[:60])
        if "函数" in head:
            out.append("%d: %s" % (i + 1, head[:60]))
io.open(r"C:\goupibxb\mathapp\content\fun_heads.txt", "w", encoding="utf-8").write("\n".join(out))
print("ok")
