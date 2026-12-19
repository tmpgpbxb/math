import json, io, os
C = r"C:\goupibxb\mathapp\content"
tasks = json.load(io.open(os.path.join(C, "vision_tasks", "ans_tasks.json"), encoding="utf-8"))["tasks"]
miss = []
for t in tasks:
    for p in t["pages"]:
        f = os.path.join(C, "teacher_pages", t["book"], "%03d.jpg" % p)
        if not (os.path.exists(f) and os.path.getsize(f) > 2000):
            miss.append((t["id"], t["book"], p))
print("total tasks", len(tasks), "missing pages", len(miss), miss[:10])
# also check 7a page 13/14 exist
for f in ("7a/013.jpg", "7a/014.jpg", "9b/031.jpg", "7b/012.jpg"):
    print(f, os.path.exists(os.path.join(C, "teacher_pages", f)))
