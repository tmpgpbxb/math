import io
p = r"C:\goupibxb\mathapp\content\rapid_ocr_pages.py"
s = io.open(p, encoding="utf-8").read()
s = s.replace('engine = RapidOCR()', 'engine = RapidOCR(config_path=r"C:\\goupibxb\\mathapp\\content\\rapid_config.yaml")')
io.open(p, "w", encoding="utf-8", newline="\n").write(s)
print("patched")
