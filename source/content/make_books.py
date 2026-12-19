# -*- coding: utf-8 -*-
"""Download new-edition BNU junior math textbooks and shrink them for GitHub Pages."""
import json
import os
import urllib.request
from urllib.parse import urlsplit, urlunsplit, quote

import fitz

CONTENT = r"C:\goupibxb\mathapp\content"
OUT = r"C:\goupibxb\mathapp\site\pdfs"
IDS = {
    "7a": "8376191d-2d32-4c68-aba9-2f6c9dbfdf4a",
    "7b": "547e13ff-e4c3-4542-b793-2c43dedb77c5",
    "8a": "85ac3198-7050-441c-a614-493ea53e8d4a",
    "8b": "146b5d39-425a-46ee-a645-f62f4a61e1c1",
    "9a": "4f797247-0ec5-4a00-9ad5-9942d4ff32c6",
    "9b": "fafe7c85-616a-4932-94d3-d6287b346e6b",
}
UA = "Mozilla/5.0"
os.makedirs(OUT, exist_ok=True)


def fetch(url, timeout=120):
    parts = urlsplit(url)
    url = urlunsplit((parts.scheme, parts.netloc, quote(parts.path), parts.query, parts.fragment))
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        return r.read()


for key, cid in IDS.items():
    print("==", key)
    detail_url = "https://s-file-1.ykt.cbern.com.cn/zxx/ndrv2/resources/tch_material/details/%s.json" % cid
    d = json.loads(fetch(detail_url))
    pdf_url = None
    size = 0
    for ti in d.get("ti_items") or []:
        if ti.get("ti_format") == "pdf" and ti.get("ti_file_flag") == "source":
            storages = ti.get("ti_storages") or []
            if storages:
                pdf_url = storages[0].replace("-private.ykt.cbern.com.cn", ".ykt.cbern.com.cn")
            size = ti.get("ti_size", 0)
            break
    if not pdf_url:
        print("  no pdf url")
        continue
    raw_path = os.path.join(CONTENT, "new_%s.pdf" % key)
    if not os.path.exists(raw_path):
        print("  downloading %d bytes ..." % size)
        data = fetch(pdf_url, 600)
        with open(raw_path, "wb") as f:
            f.write(data)
    print("  raw", round(os.path.getsize(raw_path) / 1048576.0, 1), "MB")

    # shrink: render pages to JPEG and rebuild the PDF
    out_path = os.path.join(OUT, "bsd2024-%s.pdf" % key)
    src = fitz.open(raw_path)
    dst = fitz.open()
    for page in src:
        mat = fitz.Matrix(1.35, 1.35)  # ~97 dpi
        pix = page.get_pixmap(matrix=mat, alpha=False)
        jpg = pix.tobytes("jpeg", jpg_quality=60)
        w, h = page.rect.width, page.rect.height
        np = dst.new_page(width=w, height=h)
        np.insert_image(fitz.Rect(0, 0, w, h), stream=jpg)
    dst.save(out_path, deflate=True)
    dst.close()
    src.close()
    print("  out", round(os.path.getsize(out_path) / 1048576.0, 1), "MB ->", out_path)
