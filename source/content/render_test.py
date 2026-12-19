import fitz
doc = fitz.open(r"C:\goupibxb\mathapp\site\pdfs\bsd2024-7a.pdf")
pix = doc[20].get_pixmap(matrix=fitz.Matrix(2.2, 2.2), alpha=False)
pix.save(r"C:\goupibxb\mathapp\content\test_page.png")
print("png", pix.width, pix.height)
