# -*- coding: utf-8 -*-
"""Download + OCR all six teacher books, deleting page images after each book."""
import os
import shutil
import subprocess
import sys
import time

PY = sys.executable
ROOT = r"C:\goupibxb\mathapp\content"
KEYS = ["7a", "7b", "8a", "8b", "9a", "9b"]

for key in KEYS:
    t0 = time.time()
    print("=== start", key, flush=True)
    r = subprocess.run([PY, os.path.join(ROOT, "tbook_download.py"), key])
    print("download", key, "rc", r.returncode, "%.0fs" % (time.time() - t0), flush=True)
    r = subprocess.run(["powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass",
                        "-File", os.path.join(ROOT, "tbook_ocr.ps1"), "-Key", key])
    print("ocr", key, "rc", r.returncode, "%.0fs" % (time.time() - t0), flush=True)
    d = os.path.join(ROOT, "tbooks", key)
    if os.path.isdir(d):
        shutil.rmtree(d)
    print("=== done", key, "%.0fs" % (time.time() - t0), flush=True)
print("ALL TEACHER BOOKS DONE", flush=True)
