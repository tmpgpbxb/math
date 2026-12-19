# -*- coding: utf-8 -*-
"""RapidOCR for non-exercise student pages (booktext filler). Usage: rapid_ocr_pages.py <worker> <count>."""
import io
import json
import os
import re
import sys
import time

from rapidocr_onnxruntime import RapidOCR

C = r"C:\goupibxb\mathapp\content"
tasks = json.load(io.open(os.path.join(C, "vision_tasks", "rapid_pages2.json"), encoding="utf-8"))
flat = []
for k in ("7a", "7b", "8a", "8b", "9a", "9b"):
    for p in tasks[k]:
        flat.append((k, p))
worker = int(sys.argv[1]) if len(sys.argv) > 1 else 0
count = int(sys.argv[2]) if len(sys.argv) > 2 else 1
mine = flat[worker::count]
outdir = os.path.join(C, "rapid")
os.makedirs(outdir, exist_ok=True)
for k in ("7a", "7b", "8a", "8b", "9a", "9b"):
    os.makedirs(os.path.join(outdir, k), exist_ok=True)

engine = RapidOCR(config_path=r"C:\goupibxb\mathapp\content\rapid_config.yaml")
t0 = time.time()
done = 0
for k, p in mine:
    out = os.path.join(outdir, k, "%03d.txt" % p)
    if os.path.exists(out) and os.path.getsize(out) > 20:
        done += 1
        continue
    img = os.path.join(C, "pages", k, "%03d.jpg" % p)
    try:
        res, elapse = engine(img)
        lines = []
        if res:
            for box, text, score in res:
                t = (text or "").strip()
                if not t:
                    continue
                if re.fullmatch(r"[0Oo。.,，·\s]+", t):
                    continue
                lines.append(t)
        txt = "\n".join(lines)
        io.open(out, "w", encoding="utf-8", newline="\n").write(txt)
    except Exception as e:
        io.open(out, "w", encoding="utf-8", newline="\n").write("")
        print("ERR", k, p, str(e)[:100], flush=True)
    done += 1
    if done % 10 == 0:
        print("worker%d %d/%d %.0fs" % (worker, done, len(mine), time.time() - t0), flush=True)
print("worker%d DONE %d pages %.0fs" % (worker, done, time.time() - t0), flush=True)
