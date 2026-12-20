# -*- coding: utf-8 -*-
"""v1.1 secure packs: GPBXSEC2 envelope encryption (per-file random DEK + AAD-bound wrap,
master key rotated) for problems/exams/exercises/answers/templates. Verifies roundtrip."""
import io, os, gzip, subprocess, shutil
ROOT = r"E:\goupibxb"
P = os.path.join(ROOT, "mathapp", "content", "secure_plain")
SITE = os.path.join(ROOT, "mathapp", "site", "data", "secure")
ASSETS = os.path.join(ROOT, "mathapp", "android", "assets", "secure")
SRC_ASSETS = os.path.join(ROOT, "source", "android", "assets", "secure")
JDK = r"C:\Program Files\Java\jdk-11.0.32\bin\java.exe"
TOOL = os.path.join(ROOT, "tools", "secure")
KEY = open(os.path.join(ROOT, "signing", "secure.key"), encoding="ascii").read().strip()
os.makedirs(SITE, exist_ok=True); os.makedirs(ASSETS, exist_ok=True); os.makedirs(SRC_ASSETS, exist_ok=True)
tmp = os.path.join(P, "_gz2"); os.makedirs(tmp, exist_ok=True)
names = ["problems", "exams", "exercises", "answers", "templates"]
for name in names:
    raw = open(os.path.join(P, name + ".json"), "rb").read()
    gz = gzip.compress(raw, 9)
    gp = os.path.join(tmp, name + ".gz"); open(gp, "wb").write(gz)
    enc = os.path.join(SITE, name + ".enc")
    r = subprocess.run([JDK, "-cp", TOOL, "SecureTool2", "encrypt", KEY, gp, enc, name], capture_output=True, text=True)
    if r.returncode != 0: raise SystemExit(r.stderr[:300])
    open(os.path.join(ASSETS, name + ".enc"), "wb").write(open(enc, "rb").read())
    dec = os.path.join(tmp, name + ".dec")
    subprocess.run([JDK, "-cp", TOOL, "SecureTool2", "decrypt", KEY, enc, dec, name], capture_output=True)
    got = gzip.decompress(open(dec, "rb").read())
    assert got == raw, name
    print("%-10s %9d -> gz %8d -> enc %8d  roundtrip ok" % (name, len(raw), len(gz), os.path.getsize(enc)))
# public source sample (277 questions) encrypted with the same v2 format; source builders use their own key.
samp = os.path.join(P, "problems_old277.json")
if os.path.exists(samp):
    raw = open(samp, "rb").read(); gz = gzip.compress(raw, 9); gp = os.path.join(tmp, "sample.gz"); open(gp, "wb").write(gz)
    enc = os.path.join(SRC_ASSETS, "problems.enc")
    subprocess.run([JDK, "-cp", TOOL, "SecureTool2", "encrypt", KEY, gp, enc, "problems"], capture_output=True)
    print("source sample problems.enc ->", os.path.getsize(enc))
shutil.rmtree(tmp, ignore_errors=True)
print("secure packs v2 written")