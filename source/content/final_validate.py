import json, io, os, re
D = r"C:\goupibxb\mathapp\site\data"
ans = json.load(io.open(os.path.join(D, "answers.json"), encoding="utf-8"))
ex = json.load(io.open(os.path.join(D, "exercises.json"), encoding="utf-8"))
bad = []
for b in ans["books"]:
    for s in b["sections"]:
        if "需扩页" in s["text"] or "未找到" in s["text"] or not s["text"].strip():
            bad.append(("ans", b["key"], s["section"]))
print("answers", sum(len(b["sections"]) for b in ans["books"]), "bad", bad)
print("9b sections:", " | ".join(s["section"] for s in [b for b in ans["books"] if b["key"]=="9b"][0]["sections"]))
print("9a sections:", " | ".join(s["section"] for s in [b for b in ans["books"] if b["key"]=="9a"][0]["sections"]))
print("7b sections:", " | ".join(s["section"] for s in [b for b in ans["books"] if b["key"]=="7b"][0]["sections"]))
empty_ex = 0; total_ex = 0
for b in ex["books"]:
    for e in b["exercises"]:
        total_ex += 1
        if not (e.get("text") or "").strip(): empty_ex += 1
print("exercises", total_ex, "empty", empty_ex)
empty_bt = 0; total_bt = 0
for k in ("7a","7b","8a","8b","9a","9b"):
    bt = json.load(io.open(os.path.join(D, "booktext", k + ".json"), encoding="utf-8"))
    total_bt += len(bt["pages"])
    empty_bt += sum(1 for p in bt["pages"] if not (p or "").strip())
print("booktext pages", total_bt, "empty", empty_bt)
# sample garbled patterns
import collections
cnt = collections.Counter()
for k in ("7a","7b","8a","8b","9a","9b"):
    bt = json.load(io.open(os.path.join(D, "booktext", k + ".json"), encoding="utf-8"))
    t = "\n".join(bt["pages"])
    for w in ("直销", "跹", "榱", "几柯", "Z B", "900", "《 1"):
        cnt[w] += t.count(w)
print("garbled sample counts:", dict(cnt))
