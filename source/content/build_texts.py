# -*- coding: utf-8 -*-
"""Turn OCR output into Pages data: per-book page texts + extracted exercise pages."""
import io
import json
import os
import re

OCR_DIR = r"C:\goupibxb\mathapp\content\ocr"
OUT = r"C:\goupibxb\mathapp\site\data"
BT = os.path.join(OUT, "booktext")
os.makedirs(BT, exist_ok=True)
KEYS = ["7a", "7b", "8a", "9a", "8b", "9b"]
NAMES = {"7a": "七年级上册", "7b": "七年级下册", "8a": "八年级上册",
         "8b": "八年级下册", "9a": "九年级上册", "9b": "九年级下册"}

books = []
for key in KEYS:
    src = os.path.join(OCR_DIR, "book_%s.json" % key)
    if not os.path.exists(src):
        print("missing", key)
        continue
    data = json.load(io.open(src, encoding="utf-8"))
    pages = data.get("pages") or []
    json.dump({"key": key, "title": NAMES[key], "pages": pages},
              io.open(os.path.join(BT, "%s.json" % key), "w", encoding="utf-8"), ensure_ascii=False)
    ex = []
    for i, p in enumerate(pages):
        if i < 8:
            continue
        if re.search(r"(随堂练习|习题\s*\d|复习题|做一做|知识技能|数学理解|问题解决|联系拓广)", p):
            ex.append({"page": i, "text": p})
    books.append({"key": key, "title": NAMES[key], "exercises": ex})
    print(key, "pages", len(pages), "exercise-pages", len(ex), "json KB", round(os.path.getsize(os.path.join(BT, "%s.json" % key)) / 1024))

json.dump({"books": books}, io.open(os.path.join(OUT, "exercises.json"), "w", encoding="utf-8"), ensure_ascii=False)
print("exercises.json KB", round(os.path.getsize(os.path.join(OUT, "exercises.json")) / 1024))
