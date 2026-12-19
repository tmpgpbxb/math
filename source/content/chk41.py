import json, io, re
pages = json.load(io.open(r"C:\goupibxb\mathapp\content\tocr\book_7b.json", encoding="utf-8"))["pages"]
for i, p in enumerate(pages):
    t = re.sub(r"\s+", "", p)
    for m in re.finditer(r"(习.题|习題|习[題题])4[.．·,，]?1", t):
        print(i+1, t[max(0,m.start()-10):m.start()+40]); break
