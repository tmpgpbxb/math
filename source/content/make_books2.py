import json, os, urllib.request
from urllib.parse import quote
import fitz
UA = "Mozilla/5.0"
BASE = "https://s-file-1.ykt.cbern.com.cn"
IDS = {"8a":"85ac3198-7050-441c-a614-493ea53e8d4a","9a":"4f797247-0ec5-4a00-9ad5-9942d4ff32c6","9b":"fafe7c85-616a-4932-94d3-d6287b346e6b"}
OUT = r"C:\goupibxb\mathapp\site\pdfs"
def fetch(url, timeout=300):
    from urllib.parse import urlsplit, urlunsplit
    p = urlsplit(url)
    u = urlunsplit((p.scheme, p.netloc, quote(p.path, safe="/%"), p.query, p.fragment))
    req = urllib.request.Request(u, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        return r.read()
for key, cid in IDS.items():
    d = json.loads(fetch(BASE + "/zxx/ndrv2/resources/tch_material/details/%s.json" % cid))
    url = None
    for ti in d.get("ti_items") or []:
        if ti.get("ti_format") == "pdf" and ti.get("ti_file_flag") == "source":
            st = ti.get("ti_storages") or []
            if st: url = st[0].replace("-private.ykt.cbern.com.cn", ".ykt.cbern.com.cn")
            break
    rawp = os.path.join(r"C:\goupibxb\mathapp\content", "new_%s.pdf" % key)
    if not os.path.exists(rawp):
        open(rawp, "wb").write(fetch(url, 600))
    print(key, "raw", round(os.path.getsize(rawp)/1048576.0,1), "MB")
    out = os.path.join(OUT, "bsd2024-%s.pdf" % key)
    src = fitz.open(rawp); dst = fitz.open()
    for page in src:
        pix = page.get_pixmap(matrix=fitz.Matrix(1.35, 1.35), alpha=False)
        jpg = pix.tobytes("jpeg", jpg_quality=60)
        w, h = page.rect.width, page.rect.height
        np = dst.new_page(width=w, height=h)
        np.insert_image(fitz.Rect(0, 0, w, h), stream=jpg)
    dst.save(out, deflate=True); dst.close(); src.close()
    print(key, "out", round(os.path.getsize(out)/1048576.0,1), "MB")
