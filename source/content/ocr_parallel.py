# -*- coding: utf-8 -*-
"""Parallel OCR (3 workers) over the six textbook PDFs."""
import io
import json
import os
import time
import multiprocessing as mp

import fitz
from rapidocr_onnxruntime import RapidOCR

PDF_DIR = r"C:\goupibxb\mathapp\site\pdfs"
OUT_DIR = r"C:\goupibxb\mathapp\content\ocr"
KEYS = ["7a", "7b", "8a", "8b", "9a", "9b"]


def work(key):
    os.makedirs(OUT_DIR, exist_ok=True)
    out = os.path.join(OUT_DIR, "book_%s.json" % key)
    if os.path.exists(out):
        return key + " already"
    ocr = RapidOCR()
    doc = fitz.open(os.path.join(PDF_DIR, "bsd2024-%s.pdf" % key))
    pages = []
    t0 = time.time()
    for i in range(doc.page_count):
        pix = doc[i].get_pixmap(matrix=fitz.Matrix(1.5, 1.5), alpha=False)
        res, _ = ocr(pix.tobytes("png"))
        pages.append("\n".join(r[1] for r in (res or [])))
        if i % 20 == 0:
            with io.open(os.path.join(OUT_DIR, "progress.txt"), "a", encoding="utf-8") as f:
                f.write("%s %d/%d %.1fs/page\n" % (key, i + 1, doc.page_count, (time.time() - t0) / (i + 1)))
    json.dump({"key": key, "pages": pages}, io.open(out, "w", encoding="utf-8"), ensure_ascii=False)
    doc.close()
    return "%s DONE %d pages %.0fs" % (key, len(pages), time.time() - t0)


if __name__ == "__main__":
    with mp.Pool(3) as pool:
        for r in pool.imap_unordered(work, KEYS):
            print(r, flush=True)
    print("ALL DONE", flush=True)
