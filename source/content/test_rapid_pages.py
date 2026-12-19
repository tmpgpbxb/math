import time, io
from rapidocr_onnxruntime import RapidOCR
eng = RapidOCR(config_path=r"C:\goupibxb\mathapp\content\rapid_config.yaml")
for p in ("108", "109", "111"):
    t0 = time.time()
    res, _ = eng(r"C:\goupibxb\mathapp\content\pages\7a\%s.jpg" % p)
    print(p, "sec", round(time.time()-t0,1), "blocks", len(res) if res else 0, flush=True)
