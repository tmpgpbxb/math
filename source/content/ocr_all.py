# -*- coding: utf-8 -*-
"""OCR every page of the six textbooks with RapidOCR; writes one JSON per book."""
import io
import json
import os
import time

import fitz
from rapidocr_onnxruntime import RapidOCR

PDF_DIR = r"C:\goupibxb\mathapp\site\pdfs"
OUT_DIR = r"C:\goupibxb\mathapp\content\ocr"
os.makedirs(OUT_DIR, exist_ok=True)
KEYS = ["7a", "7b", "8a", "8b", "9a", "9b"]

ocr = RapidOCR()

for key in KEYS:
    src = os.path.join(PDF_DIR, "bsd2024-%s.pdf" % key)
    out = os.path.join(OUT_DIR, "book_%s.json" % key)
    if os.path.exists(out):
        print(key, "already done")
        continue
    doc = fitz.open(src)
    pages = []
    t0 = time.time()
    for i in range(doc.page_count):
        page = doc[i]
        pix = page.get_pixmap(matrix=fitz.Matrix(1.8, 1.8), alpha=False)
        png = pix.tobytes("png")
        res, _ = ocr(png)
        lines = [r[1] for r in (res or [])]
        pages.append("\n".join(lines))
        if i % 10 == 0:
            print("%s page %d/%d  %.1fs/page" % (key, i + 1, doc.page_count, (time.time() - t0) / (i + 1)), flush=True)
            io.open(os.path.join(OUT_DIR, "progress.txt"), "a", encoding="utf-8").write(
                "%s %d/%d\n" % (key, i + 1, doc.page_count))
    json.dump({"key": key, "pages": pages}, io.open(out, "w", encoding="utf-8"), ensure_ascii=False)
    print(key, "DONE", doc.page_count, "pages", round(time.time() - t0), "s", flush=True)
    doc.close()
print("ALL DONE", flush=True)
