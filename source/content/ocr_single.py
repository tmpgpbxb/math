# -*- coding: utf-8 -*-
"""Single-process OCR at moderate resolution, resumable."""
import io
import json
import os
import time

import fitz
from rapidocr_onnxruntime import RapidOCR

PDF_DIR = r"C:\goupibxb\mathapp\site\pdfs"
OUT_DIR = r"C:\goupibxb\mathapp\content\ocr"
KEYS = ["7a", "7b", "8a", "8b", "9a", "9b"]
os.makedirs(OUT_DIR, exist_ok=True)

ocr = RapidOCR()

for key in KEYS:
    out = os.path.join(OUT_DIR, "book_%s.json" % key)
    pages = []
    if os.path.exists(out):
        try:
            pages = json.load(io.open(out, encoding="utf-8"))["pages"]
            print(key, "resume at", len(pages), flush=True)
        except Exception:
            pages = []
    doc = fitz.open(os.path.join(PDF_DIR, "bsd2024-%s.pdf" % key))
    total = doc.page_count
    start = len(pages)
    t0 = time.time()
    for i in range(len(pages), total):
        pix = doc[i].get_pixmap(matrix=fitz.Matrix(1.25, 1.25), alpha=False)
        res, _ = ocr(pix.tobytes("png"))
        pages.append("\n".join(r[1] for r in (res or [])))
        if (i + 1) % 20 == 0 or i + 1 == total:
            json.dump({"key": key, "pages": pages}, io.open(out, "w", encoding="utf-8"), ensure_ascii=False)
            with io.open(os.path.join(OUT_DIR, "progress.txt"), "a", encoding="utf-8") as f:
                f.write("%s %d/%d %.1fs/page\n" % (key, i + 1, total, (time.time() - t0) / max(1, i + 1 - start)))
            print(key, i + 1, "/", total, "%.1fs/page" % ((time.time() - t0) / max(1, i + 1 - start)), flush=True)
    print(key, "DONE", flush=True)
print("ALL DONE", flush=True)
