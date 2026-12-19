import json, io
d = json.load(io.open(r"C:\goupibxb\mathapp\content\ocr\book_7a.json", encoding="utf-8"))
print("pages", len(d["pages"]), "lens", [len(p) for p in d["pages"][:8]])
