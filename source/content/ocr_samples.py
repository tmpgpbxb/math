import json, io, os
D = r"C:\goupibxb\mathapp\site\data"
ex = json.load(io.open(os.path.join(D, "exercises.json"), encoding="utf-8"))
ans = json.load(io.open(os.path.join(D, "answers.json"), encoding="utf-8"))
out = []
out.append("=== exercises 7a[0] ===")
out.append(json.dumps(ex["books"][0]["exercises"][0], ensure_ascii=False, indent=1)[:1200])
out.append("=== exercises 7a[1] ===")
out.append(json.dumps(ex["books"][0]["exercises"][1], ensure_ascii=False, indent=1)[:900])
out.append("=== answers 7a[0] ===")
out.append(json.dumps(ans["books"][0]["sections"][0], ensure_ascii=False, indent=1)[:1500])
out.append("=== answers 7a[1] ===")
out.append(json.dumps(ans["books"][0]["sections"][1], ensure_ascii=False, indent=1)[:1200])
bt9 = json.load(io.open(os.path.join(D, "booktext", "9b.json"), encoding="utf-8"))
out.append("=== booktext 9b pages 20-23 ===")
for i in range(20, 24):
    out.append("--- p%d ---" % (i+1))
    out.append(bt9["pages"][i][:800])
bt7 = json.load(io.open(os.path.join(D, "booktext", "7b.json"), encoding="utf-8"))
out.append("=== booktext 7b pages 40-42 ===")
for i in range(40, 43):
    out.append("--- p%d ---" % (i+1))
    out.append(bt7["pages"][i][:800])
io.open(r"C:\goupibxb\mathapp\content\ocr_samples.txt", "w", encoding="utf-8").write("\n".join(out))
print("written", len(out))
