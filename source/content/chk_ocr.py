import json, io
d = json.load(io.open(r"C:\goupibxb\mathapp\content\ocr\book_7a.json", encoding="utf-8"))
pages = d.get("pages") or []
print("7a pages:", len(pages))
if pages:
    print("page20 len", len(pages[20]))
    io.open(r"C:\goupibxb\mathapp\content\ocr_sample_7a.txt", "w", encoding="utf-8").write(pages[20][:800])
