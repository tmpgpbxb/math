import json, io, os
D = r"C:\goupibxb\mathapp\site\data"
C = r"C:\goupibxb\mathapp\content"
tmap = json.load(io.open(os.path.join(C, "tbook_map.json"), encoding="utf-8"))
ans = json.load(io.open(os.path.join(D, "answers.json"), encoding="utf-8"))
offsets = {"7a":7,"7b":4,"8a":9,"8b":6,"9a":7,"9b":4}
for b in ans["books"]:
    k = b["key"]; off = offsets[k]
    chs = json.load(io.open(os.path.join(D, "bookchapters", k + ".json"), encoding="utf-8"))["chapters"]
    print("==", k, "==")
    for s in b["sections"]:
        sp = s.get("studentPage")
        img = (sp + off) if sp is not None else None
        ch = ""
        for c in chs:
            if img is not None and c["start"] <= img < c["end"]:
                ch = c["title"][:12]
        print("  %-8s T=%d studentPage=%s img=%s ch=%s" % (s["section"], s["teacherPage"], sp, img, ch))
