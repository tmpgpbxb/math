import json, io, urllib.request, urllib.parse, os, fitz
from PIL import Image

def post(path, data):
    body = urllib.parse.urlencode(data).encode()
    req = urllib.request.Request("https://100875.com.cn" + path, data=body,
                                 headers={"User-Agent": "Mozilla/5.0", "Content-Type": "application/x-www-form-urlencoded"})
    return json.loads(urllib.request.urlopen(req, timeout=60).read().decode("utf-8"))

def sign(rel):
    d = post("/urlRel/generateUrl", {"inputUrl": rel})
    return d["data"]

out = []
for key, folder in (("7b", "dzkb/czsx/7x"), ("9b", "dzkb/czsx/9x")):
    doc = fitz.open(r"C:\goupibxb\mathapp\site\pdfs\bsd2024-%s.pdf" % key)
    out.append("%s current PDF pages=%d" % (key, doc.page_count))
    for pg in (5, 30):
        if pg < doc.page_count:
            info = doc[pg].get_images(full=True)
            sizes = []
            for im in info:
                try:
                    pix = fitz.Pixmap(doc, im[0])
                    sizes.append((pix.width, pix.height))
                except Exception:
                    pass
            out.append("  current p%d images: %s" % (pg+1, sizes[:2]))
    for n in (1, 5, 30):
        rel = "%s/%03d.jpg" % (folder, n)
        try:
            u = sign(rel)
            raw = urllib.request.urlopen(urllib.request.Request(u, headers={"User-Agent": "Mozilla/5.0"}), timeout=60).read()
            p = r"C:\goupibxb\mathapp\content\off_%s_%03d.jpg" % (key, n)
            io.open(p, "wb").write(raw)
            im = Image.open(p)
            out.append("  official %s size=%s %dx%d bytes=%d" % (rel, im.size, im.width, im.height, len(raw)))
        except Exception as ex:
            out.append("  official %s ERR %s" % (rel, ex))
io.open(r"C:\goupibxb\mathapp\content\cmp_pdf.txt", "w", encoding="utf-8").write("\n".join(out))
print("ok")
