import json, io
p = r"C:\goupibxb\mathapp\site\data\exercises.json"
d = json.load(io.open(p, encoding="utf-8"))
order = ["7a","7b","8a","8b","9a","9b"]
d["books"].sort(key=lambda b: order.index(b["key"]) if b["key"] in order else 9)
json.dump(d, io.open(p, "w", encoding="utf-8"), ensure_ascii=False)
print("order:", [(b["key"], len(b["exercises"])) for b in d["books"]])
