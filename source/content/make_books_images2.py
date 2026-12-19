# -*- coding: utf-8 -*-
"""Build PDFs for the two books whose source PDF is not publicly reachable, from page images."""
import io
import json
import os
import urllib.request
from urllib.parse import quote

import fitz
from PIL import Image

CONTENT = r"C:\goupibxb\mathapp\content"
OUT = r"C:\goupibxb\mathapp\site\pdfs"
IDS = {
    "8a": ("85ac3198-7050-441c-a614-493ea53e8d4a", None),
    "9a": ("4f797247-0ec5-4a00-9ad5-9942d4ff32c6", None),
    "9b": ("fafe7c85-616a-4932-94d3-d6287b346e6b", None),
}
UA = "Mozilla/5.0"


def fetch(url, timeout=60):
    p = url.split("://", 1)
    rest = p[1]
    host, path = rest.split("/", 1)
    safe = "https://" + host + "/" + quote(path, safe="/%")
    req = urllib.request.Request(safe, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        return r.read()


def image_base(cid):
    d = json.loads(fetch("https://s-file-1.ykt.cbern.com.cn/zxx/ndrv2/resources/tch_material/details/%s.json" % cid))
    for ti in d.get("ti_items") or []:
        if ti.get("ti_file_flag") == "thumbnail_1":
            u = (ti.get("ti_storages") or [""])[0]
            u = u.replace("-private.ykt.cbern.com.cn", ".ykt.cbern.com.cn")
            return u.rsplit("/", 1)[0] + "/"
    return None


def exists(url):
    try:
        req = urllib.request.Request(url, headers={"User-Agent": UA, "Range": "bytes=0-100"})
        with urllib.request.urlopen(req, timeout=20) as r:
            return r.status in (200, 206)
    except Exception:
        return False


for key, (cid, base) in IDS.items():
    if not base:
        base = image_base(cid)
    print("==", key, base)
    if not base:
        print("  no image base")
        continue
    # find last page
    lo, hi = 1, 400
    while lo < hi:
        mid = (lo + hi + 1) // 2
        if exists(base + "%d.jpg" % mid):
            lo = mid
        else:
            hi = mid - 1
    pages = lo
    print("  pages:", pages)

    out_path = os.path.join(OUT, "bsd2024-%s.pdf" % key)
    if os.path.exists(out_path):
        os.remove(out_path)
    dst = fitz.open()
    for n in range(1, pages + 1):
        try:
            raw = fetch(base + "%d.jpg" % n, 60)
        except Exception as e:
            print("  page", n, "failed", e)
            continue
        im = Image.open(io.BytesIO(raw)).convert("RGB")
        w, h = im.size
        scale = 1000.0 / w if w > 1000 else 1.0
        im = im.resize((int(w * scale), int(h * scale)), Image.LANCZOS)
        buf = io.BytesIO()
        im.save(buf, "JPEG", quality=60)
        jpg = buf.getvalue()
        page = dst.new_page(width=w, height=h)
        page.insert_image(fitz.Rect(0, 0, w, h), stream=jpg)
        if n % 20 == 0:
            print("  ", n, "/", pages)
    dst.save(out_path, deflate=True)
    dst.close()
    print("  out", round(os.path.getsize(out_path) / 1048576.0, 1), "MB")
