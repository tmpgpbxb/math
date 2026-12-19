import json, io
d = json.load(io.open(r"C:\goupibxb\mathapp\content\detail_7a.json", encoding="utf-8"))
print("chapter_ids", str(d.get("chapter_ids"))[:300])
cp = d.get("chapter_paths")
print("chapter_paths type", type(cp), str(cp)[:500])
print("teachmeterial_ids", str(d.get("teachmeterial_ids"))[:200])
