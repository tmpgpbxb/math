import json, io, os
out = []
for k in ["7b","9a","8a","8b","9b","7a"]:
    pages = json.load(io.open(r"C:\goupibxb\mathapp\content\ocr\book_%s.json" % k, encoding="utf-8"))["pages"]
    for i, p in enumerate(pages[:12]):
        if "目录" in p:
            out.append("=== %s page %d (1-based) ===\n%s" % (k, i+1, p[:1800]))
io.open(r"C:\goupibxb\mathapp\content\toc_dump.txt","w",encoding="utf-8").write("\n\n".join(out))
print("toc pages:", len(out))
