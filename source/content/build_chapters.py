# -*- coding: utf-8 -*-
"""Split OCR page text into chapters using knowledge.json titles; mark grade keys."""
import io
import json
import os
import re

SITE = r"C:\goupibxb\mathapp\site\data"
OCR = r"C:\goupibxb\mathapp\content\ocr"
OUT = os.path.join(SITE, "bookchapters")
os.makedirs(OUT, exist_ok=True)

kn = json.load(io.open(os.path.join(SITE, "knowledge.json"), encoding="utf-8"))
KEYMAP = {"七年级上册": "7a", "七年级下册": "7b", "八年级上册": "8a",
          "八年级下册": "8b", "九年级上册": "9a", "九年级下册": "9b"}

for grade in kn["grades"]:
    key = KEYMAP[grade["grade"]]
    grade["key"] = key
    pages = json.load(io.open(os.path.join(OCR, "book_%s.json" % key), encoding="utf-8"))["pages"]
    starts = []
    cursor = 4
    for ch in grade["chapters"]:
        short = re.sub(r"^第[一二三四五六七八九十]+章\s*", "", ch["title"])
        found = -1
        for i in range(cursor, len(pages)):
            p = pages[i]
            if "目录" in p:
                continue
            head = re.sub(r"\s+", "", p[:80])
            if short in head or (len(short) > 4 and short[:3] in head):
                found = i
                break
        if found >= 0:
            cursor = found + 1
        starts.append((ch, short, found))
    # fallback for missing: leave title but start None
    chs = []
    for idx, (ch, short, found) in enumerate(starts):
        if found < 0:
            continue
        nxt = len(pages)
        for _, _, f2 in starts[idx + 1:]:
            if f2 > found:
                nxt = f2
                break
        text = "\n".join(pages[found:nxt])
        chs.append({"title": ch["title"], "start": found, "end": nxt, "text": text})
    json.dump({"key": key, "title": grade["grade"], "chapters": chs},
              io.open(os.path.join(OUT, "%s.json" % key), "w", encoding="utf-8"), ensure_ascii=False)
    print(key, "chapters found", len(chs), "/", len(starts), "KB", round(os.path.getsize(os.path.join(OUT, "%s.json" % key)) / 1024))
    for c in chs:
        print("   ", c["title"], "p", c["start"] + 1, "chars", len(c["text"]))

json.dump(kn, io.open(os.path.join(SITE, "knowledge.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print("knowledge.json updated with keys")
