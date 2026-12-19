import io, os, gzip, subprocess, hashlib
ROOT = r"E:\goupibxb"
P = os.path.join(ROOT, "mathapp", "content", "secure_plain")
SITE = os.path.join(ROOT, "mathapp", "site", "data", "secure")
ASSETS = os.path.join(ROOT, "mathapp", "android", "assets", "secure")
JDK = r"C:\Program Files\Java\jdk-11.0.32\bin\java.exe"
TOOL = os.path.join(ROOT, "tools", "secure")
KEY = open(os.path.join(ROOT, "signing", "secure.key"), encoding="ascii").read().strip()
os.makedirs(SITE, exist_ok=True); os.makedirs(ASSETS, exist_ok=True)
tmp = os.path.join(ROOT, "mathapp", "content", "secure_plain", "_gz")
os.makedirs(tmp, exist_ok=True)
for name in ("problems", "exercises", "answers", "exams"):
    raw = open(os.path.join(P, name + ".json"), "rb").read()
    gz = gzip.compress(raw, 9)
    gp = os.path.join(tmp, name + ".gz")
    open(gp, "wb").write(gz)
    enc = os.path.join(SITE, name + ".enc")
    r = subprocess.run([JDK, "-cp", TOOL, "SecureTool", "encrypt", KEY, gp, enc], capture_output=True, text=True)
    print(r.stdout.strip() or r.stderr.strip()[:100])
    open(os.path.join(ASSETS, name + ".enc"), "wb").write(open(enc, "rb").read())
    # verify roundtrip: decrypt + gunzip
    dec = os.path.join(tmp, name + ".dec")
    subprocess.run([JDK, "-cp", TOOL, "SecureTool", "decrypt", KEY, enc, dec], capture_output=True)
    got = gzip.decompress(open(dec, "rb").read())
    assert got == raw, name
    print("  roundtrip ok", len(raw), "->", len(gz), "->", os.path.getsize(enc))
import shutil
shutil.rmtree(tmp, ignore_errors=True)
