import time, io
from rapidocr_onnxruntime import RapidOCR
img = r"C:\goupibxb\mathapp\content\pages\7b\041.jpg"
for name, eng in [("fast", RapidOCR(config_path=r"C:\goupibxb\mathapp\content\rapid_config.yaml")), ("default", RapidOCR())]:
    t0 = time.time()
    res, _ = eng(img)
    dt = time.time() - t0
    txt = "\n".join(x[1] for x in res) if res else ""
    io.open(r"C:\goupibxb\mathapp\content\bench_%s.txt" % name, "w", encoding="utf-8").write(txt)
    print(name, "seconds", round(dt, 1), "blocks", len(res) if res else 0)
