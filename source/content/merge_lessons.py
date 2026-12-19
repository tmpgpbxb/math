import json, io
old = json.load(io.open(r"C:\goupibxb\mathapp\site\data\lessons.json", encoding="utf-8"))
new = json.load(io.open(r"C:\goupibxb\mathapp\content\video_build_long\lessons_long.json", encoding="utf-8"))
lessons = old["lessons"] + new["lessons"]
json.dump({"lessons": lessons}, io.open(r"C:\goupibxb\mathapp\site\data\lessons.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
for l in lessons:
    print(l["category"], "|", l["title"], "|", l["url"])
print("total", len(lessons))
