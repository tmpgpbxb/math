# -*- coding: utf-8 -*-
"""Render every page of one book to PNG for Windows OCR."""
import os
import sys

import fitz

KEY = sys.argv[1]
SRC = r"C:\goupibxb\mathapp\site\pdfs\bsd2024-%s.pdf" % KEY
OUT = r"C:\goupibxb\mathapp\content\ocr_png"
os.makedirs(OUT, exist_ok=True)
for f in os.listdir(OUT):
    os.remove(os.path.join(OUT, f))

doc = fitz.open(SRC)
for i in range(doc.page_count):
    pix = doc[i].get_pixmap(matrix=fitz.Matrix(2.0, 2.0), alpha=False)
    pix.save(os.path.join(OUT, "%04d.png" % i))
print("rendered", doc.page_count)
