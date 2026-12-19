import fitz, glob, os, io
out = []
for p in glob.glob(r"C:\goupibxb\mathapp\content\*.pdf") + glob.glob(r"C:\goupibxb\mathapp\site\pdfs\bsd2024-*.pdf"):
    try:
        d = fitz.open(p)
        t = d[0].get_text().strip().replace("\n", " ")[:60]
        out.append("%s | pages=%d | first=%s" % (os.path.basename(p), d.page_count, t))
        d.close()
    except Exception as e:
        out.append("%s | ERR %s" % (os.path.basename(p), e))
io.open(r"C:\goupibxb\mathapp\content\pdf_info.txt", "w", encoding="utf-8").write("\n".join(out))
print("ok")
