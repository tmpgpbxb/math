import fitz, io
from PIL import Image
a = fitz.open(r"C:\goupibxb\mathapp\site\pdfs\bsd2024-9a.pdf")
b = fitz.open(r"C:\goupibxb\mathapp\site\pdfs\bsd2024-9b.pdf")
print("9a pages", a.page_count, "9b pages", b.page_count)
def thumb(doc, i):
    pix = doc[i].get_pixmap(matrix=fitz.Matrix(0.3, 0.3), alpha=False)
    return Image.open(io.BytesIO(pix.tobytes("png"))).convert("L").resize((80, 110))
ta = thumb(a, 134); tb = thumb(b, 32)
import numpy as np
d = np.abs(np.asarray(ta, dtype=float) - np.asarray(tb, dtype=float)).mean()
print("diff 9a p135 vs 9b p33:", round(d, 1))
out = []
for i in range(130, 140):
    out.append("9a %d: %s" % (i+1, a[i].get_text()[:30].strip()))
io.open(r"C:\goupibxb\mathapp\content\cmp_9ab.txt","w",encoding="utf-8").write("\n".join(out))
i = io.open(r"C:\goupibxb\mathapp\content\cmp_9ab.txt","w",encoding="utf-8")
i.write("\n".join(out)); i.close()
