import os, urllib.request, json
C = r"C:\goupibxb\mathapp\content"
OUT = os.path.join(C, "orig")
os.makedirs(OUT, exist_ok=True)
base = "https://tmpgpbxb.github.io/math/data/"
files = ["exercises.json", "answers.json", "knowledge.json", "problems.json", "books.json", "lessons.json", "version.json"]
for k in ("7a","7b","8a","8b","9a","9b"):
    files.append("booktext/%s.json" % k)
    files.append("bookchapters/%s.json" % k)
for f in files:
    dst = os.path.join(OUT, f.replace("/", os.sep))
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    try:
        data = urllib.request.urlopen(base + f, timeout=60).read()
        open(dst, "wb").write(data)
        print("ok", f, len(data))
    except Exception as e:
        print("FAIL", f, str(e)[:80])
