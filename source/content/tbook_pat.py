import json, io, re
pages = json.load(io.open(r"C:\goupibxb\mathapp\content\tocr\book_7a.json", encoding="utf-8"))["pages"]
pat = re.compile(r"习题\s*([0-9一二三四五六七八九十]+)\s*[.．·,，]\s*([0-9]+)")
pat2 = re.compile(r"复习题")
for i, p in enumerate(pages):
    m = pat.search(p[:200])
    if m:
        print(i+1, "习题", m.group(1)+"."+m.group(2), "|", re.sub(r"\s+"," ", p[:80]))
