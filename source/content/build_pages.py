# -*- coding: utf-8 -*-
"""Unify page images for all 6 student books: copy 7b/9b official pages, render 7a/8a/8b/9a PDFs."""
import io, os, shutil, time
import fitz
from PIL import Image

ROOT = r"C:\goupibxb\mathapp\content"
PAGES = os.path.join(ROOT, "pages")
os.makedirs(PAGES, exist_ok=True)
for k in ("7b", "9b"):
    dst = os.path.join(PAGES, k)
    os.makedirs(dst, exist_ok=True)
    src = os.path.join(ROOT, "dzkb", k)
    for f in os.listdir(src):
        if f.lower().endswith(".jpg"):
            s = os.path.join(src, f)
            d = os.path.join(dst, f)
            if not os.path.exists(d) or os.path.getsize(d) != os.path.getsize(s):
                shutil.copy2(s, d)
    print(k, "copied", len(os.listdir(dst)), flush=True)

for k in ("7a", "8a", "8b", "9a"):
    dst = os.path.join(PAGES, k)
    os.makedirs(dst, exist_ok=True)
    pdf = os.path.join(ROOT, "..", "site", "pdfs", "bsd2024-%s.pdf" % k)
    pdf = os.path.normpath(pdf)
    doc = fitz.open(pdf)
    print(k, "pages", doc.page_count, flush=True)
    for i in range(doc.page_count):
        out = os.path.join(dst, "%03d.jpg" % (i + 1))
        if os.path.exists(out) and os.path.getsize(out) > 20000:
            continue
        pix = doc[i].get_pixmap(matrix=fitz.Matrix(1.8, 1.8), alpha=False)
        img = Image.frombytes("RGB", (pix.width, pix.height), pix.samples)
        img.save(out, "JPEG", quality=90, optimize=True)
    doc.close()
    print(k, "rendered", len(os.listdir(dst)), flush=True)
print("ALL DONE")
