import fitz, os
src_dir = r"C:\goupibxb\mathapp\site\pdfs"
for key in ("7b", "8b"):
    src_path = os.path.join(src_dir, "bsd2024-%s.pdf" % key)
    tmp = os.path.join(src_dir, "bsd2024-%s.tmp.pdf" % key)
    src = fitz.open(src_path)
    dst = fitz.open()
    for page in src:
        pix = page.get_pixmap(matrix=fitz.Matrix(0.88, 0.88), alpha=False)
        jpg = pix.tobytes("jpeg", jpg_quality=45)
        w, h = page.rect.width, page.rect.height
        np = dst.new_page(width=w, height=h)
        np.insert_image(fitz.Rect(0, 0, w, h), stream=jpg)
    dst.save(tmp, deflate=True)
    dst.close(); src.close()
    os.replace(tmp, src_path)
    print(key, round(os.path.getsize(src_path)/1048576.0, 1), "MB")
