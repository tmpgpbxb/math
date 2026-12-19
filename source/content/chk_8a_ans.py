import os, re
D = r"C:\goupibxb\mathapp\content\vision\ans\8a"
fs = os.listdir(D)
print("count", len(fs))
print("odd", [f for f in fs if not re.fullmatch(r"\d{2}\.txt", f)])
