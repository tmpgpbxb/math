# compress 7b/8b harder
import fitz, os
d = r"C:\goupibxb\mathapp\site\pdfs"
for key in ("7b", "8b"):
    p = os.path.join(d, "bsd2024-%s.pdf" % key)
    tmp = p + ".tmp"
    src = fitz.open(p); dst = fitz.open()
    for page in src:
        pix = page.get_pixmap(matrix=fitz.Matrix(0.8, 0.8), alpha=False)
        jpg = pix.tobytes("jpeg", jpg_quality=42)
        w, h = page.rect.width, page.rect.height
        np = dst.new_page(width=w, height=h)
        np.insert_image(fitz.Rect(0, 0, w, h), stream=jpg)
    dst.save(tmp, deflate=True); dst.close(); src.close()
    os.replace(tmp, p)
    print(key, round(os.path.getsize(p)/1048576.0, 1), "MB")
