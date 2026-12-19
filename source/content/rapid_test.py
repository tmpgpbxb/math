# -*- coding: utf-8 -*-
import io, time
from rapidocr_onnxruntime import RapidOCR
engine = RapidOCR()
out = []
for label, path in [
    ("7b p41", r"C:\goupibxb\mathapp\content\dzkb\7b\041.jpg"),
    ("9b p21", r"C:\goupibxb\mathapp\content\dzkb\9b\021.jpg"),
]:
    t0 = time.time()
    res, elapse = engine(path)
    dt = time.time() - t0
    out.append("==== %s (%d blocks, %.1fs) ====" % (label, len(res) if res else 0, dt))
    if res:
        for box, text, score in res:
            out.append("[%.2f] %s" % (score, text))
io.open(r"C:\goupibxb\mathapp\content\rapid_test.txt", "w", encoding="utf-8").write("\n".join(out))
print("done")
