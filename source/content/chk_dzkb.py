import os, json, io
for k in ("7x","9x"):
    pass
d = r"C:\goupibxb\mathapp\content\dzkb"
for k, total in (("7b", 179), ("9b", 127)):
    files = sorted(os.listdir(os.path.join(d, k)))
    missing = [i for i in range(1, total+1) if "%03d.jpg" % i not in files]
    print(k, "files", len(files), "missing", missing)
