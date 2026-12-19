import json, io, re
pages = json.load(io.open(r"C:\goupibxb\mathapp\content\ocr\book_9a.json", encoding="utf-8"))["pages"]
for i, p in enumerate(pages):
    head = re.sub(r"\s+", "", p[:90])
    if ("二次函数" in head) or ("一次函数" in head) or ("反比例函数" in head) or ("函数" in head and i > 100):
        print(i+1, head[:80])
