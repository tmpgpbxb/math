import re, io
t = io.open(r"C:\goupibxb\mathapp\content\lvhuadai_text.txt", encoding="utf-8").read()
lines = t.split("\n")
out = []
for i, l in enumerate(lines):
    if any(k in l for k in ("狗屁", "补习", "大马", "荣哥", "合作伙伴", "学生餐", "画板", "logo", "绿色", "绿色", "绿", "赞助", "食堂")):
        out.append("%d: %s" % (i, l))
io.open(r"C:\goupibxb\mathapp\content\lv_hits.txt", "w", encoding="utf-8").write("\n".join(out))
print("hits", len(out))
