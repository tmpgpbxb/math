import time, fitz
from rapidocr_onnxruntime import RapidOCR
ocr = RapidOCR()
doc = fitz.open(r"C:\goupibxb\mathapp\site\pdfs\bsd2024-7a.pdf")
page = doc[50]
for sc in (0.7, 0.9, 1.1):
    pix = page.get_pixmap(matrix=fitz.Matrix(sc, sc), alpha=False)
    png = pix.tobytes("png")
    t = time.time()
    res, _ = ocr(png)
    dt = time.time() - t
    txt = "\n".join(r[1] for r in (res or []))
    print("scale", sc, "size", pix.width, pix.height, "time %.2fs" % dt, "lines", len(res or []), "chars", len(txt))
