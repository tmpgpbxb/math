import json, io
from collections import Counter
d = json.load(io.open(r"C:\goupibxb\mathapp\site\data\problems.json", encoding="utf-8"))
qs = d["questions"]
print("count", len(qs))
print(sorted(Counter(q.get("topic","") for q in qs).items()))
