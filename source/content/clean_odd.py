import os, re
C = r"C:\goupibxb\mathapp\content"
removed = []
for k in ("7a","7b","8a","8b","9a","9b"):
    d = os.path.join(C, "vision", "ex", k)
    if not os.path.isdir(d): continue
    for f in os.listdir(d):
        if not re.fullmatch(r"\d{3}\.txt", f):
            try:
                os.remove(os.path.join(d, f)); removed.append(k + "/" + f)
            except Exception as e:
                pass
print("removed", len(removed), removed[:12])
