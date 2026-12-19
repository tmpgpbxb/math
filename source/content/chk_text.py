import fitz, os
p = r"C:\goupibxb\mathapp\content\new_7a.pdf"
print("exists", os.path.exists(p), round(os.path.getsize(p)/1048576,1) if os.path.exists(p) else 0)
if os.path.exists(p):
    d = fitz.open(p)
    print("pages", d.page_count)
    for i in (0, 10, 30):
        if i < d.page_count:
            t = d[i].get_text().strip()
            print("page", i, "textlen", len(t), repr(t[:80]))
