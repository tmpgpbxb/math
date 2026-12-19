import importlib, time
for m in ("rapidocr_onnxruntime", "rapidocr", "paddleocr", "onnxruntime", "cv2"):
    try:
        mod = importlib.import_module(m)
        print(m, "OK", getattr(mod, "__version__", ""))
    except Exception as e:
        print(m, "FAIL", str(e)[:100])
