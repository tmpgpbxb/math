import io, fitz
from rapidocr_onnxruntime import RapidOCR
ocr = RapidOCR()
doc = fitz.open(r"C:\goupibxb\mathapp\site\pdfs\bsd2024-7a.pdf")
print("pages", doc.page_count)
for pi in (20, 40):
    page = doc[pi]
    pix = page.get_pixmap(matrix=fitz.Matrix(2, 2), alpha=False)
    png = pix.tobytes("png")
    res, _ = ocr(png)
    lines = [r[1] for r in (res or [])]
    txt = "\n".join(lines)
    io.open(r"C:\goupibxb\mathapp\content\ocr_test_%d.txt" % pi, "w", encoding="utf-8").write(txt)
    print("page", pi, "lines", len(lines), "chars", len(txt))
