import json, io, os
d = r"C:\goupibxb\mathapp\content\ocr"
for k in ["7a","7b","8a","8b","9a","9b"]:
    pages = json.load(io.open(os.path.join(d, "book_%s.json" % k), encoding="utf-8"))["pages"]
    hits = [(i, p[:60].replace("\n"," ")) for i, p in enumerate(pages) if ("参考答案" in p or "答案" in p)]
    print(k, "pages", len(pages), "answer-hits", len(hits))
    for i, s in hits[:4]:
        print("  ", i, s)
# show one exercise page sample
pages = json.load(io.open(os.path.join(d, "book_7a.json"), encoding="utf-8"))["pages"]
for i,p in enumerate(pages):
    if "知识技能" in p and i > 10:
        io.open(r"C:\goupibxb\mathapp\content\ex_sample.txt","w",encoding="utf-8").write(p[:1500])
        print("sample page", i, "len", len(p))
        break
