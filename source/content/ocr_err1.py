import json, io, re, glob
from collections import Counter

texts = []
for f in glob.glob(r"C:\goupibxb\mathapp\content\ocr\book_*.json") + glob.glob(r"C:\goupibxb\mathapp\content\tocr\book_*.json"):
    d = json.load(io.open(f, encoding="utf-8"))
    texts.extend(d["pages"])
alltext = "\n".join(texts)
out = []
def show(label, pat, limit=12):
    out.append("===== %s (%s) =====" % (label, pat))
    n = 0
    for m in re.finditer(pat, alltext):
        s = alltext[max(0, m.start()-12):m.start()+18].replace("\n", " ")
        out.append("  " + s)
        n += 1
        if n >= limit: break
    out.append("  total: %d" % len(re.findall(pat, alltext)))

show("zai", "第[一二三四五六七八九十]{1,2}[童覃]")
show("yiwu", "一兀")
show("hanshuo", "函教|函數")
show("xiti", "习[題题]")
show("fuxiti", "复习[題题]")
show("tong", "童")
show("pian", "丿")
show("heng", "亠")
show("cao", "艹")
show("ji", "彐")
show("bing", "冫")
show("shu", "丨")
show("yuan", "兀")
# chapter headings candidates
out.append("===== chapter-ish =====")
for m in re.finditer(r"第[一二三四五六七八九十\d]{1,2}[章童覃][^\n]{0,12}", alltext):
    out.append("  " + m.group(0))
io.open(r"C:\goupibxb\mathapp\content\ocr_err1.txt", "w", encoding="utf-8").write("\n".join(out))
print("done", len(out))
