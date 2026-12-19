import io
p = r"C:\goupibxb\mathapp\content\rapid_ocr_pages.py"
s = io.open(p, encoding="utf-8").read()
s = s.replace('"rapid_pages.json"', '"rapid_pages2.json"')
io.open(r"C:\goupibxb\mathapp\content\rapid_ocr2.py", "w", encoding="utf-8", newline="\n").write(s)
print("ok")
