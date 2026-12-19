# -*- coding: utf-8 -*-
"""Build 7下/9下 PDFs from official 100875 page images (clean, smaller)."""
import io
import os

import fitz
from PIL import Image

SRC = r"C:\goupibxb\mathapp\content\dzkb"
OUT = r"C:\goupibxb\mathapp\site\pdfs"
QUALITY = 47
MAXW = 1000


def build(key, pages):
    doc = fitz.open()
    tmp = os.path.join(SRC, key, "_q.jpg")
    for i in range(1, pages + 1):
        p = os.path.join(SRC, key, "%03d.jpg" % i)
        im = Image.open(p).convert("RGB")
        if im.width > MAXW:
            im = im.resize((MAXW, round(im.height * MAXW / im.width)), Image.LANCZOS)
        im.save(tmp, "JPEG", quality=QUALITY, optimize=True)
        pw, ph = 595, round(595 * im.height / im.width)
        page = doc.new_page(width=pw, height=ph)
        page.insert_image(fitz.Rect(0, 0, pw, ph), filename=tmp)
    out = os.path.join(OUT, "bsd2024-%s.pdf" % key)
    doc.save(out, garbage=4, deflate=True)
    doc.close()
    if os.path.exists(tmp):
        os.remove(tmp)
    print(key, "pages", pages, "size MB", round(os.path.getsize(out) / 1048576, 2), flush=True)


if __name__ == "__main__":
    build("7b", 179)
    build("9b", 127)
