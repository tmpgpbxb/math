# -*- coding: utf-8 -*-
"""Locate chapter opener pages by fuzzy keyword matching across all books."""
import io
import json
import os
import re

OCR = r"C:\goupibxb\mathapp\content\ocr"
SITE = r"C:\goupibxb\mathapp\site\data"
KN = json.load(io.open(os.path.join(SITE, "knowledge.json"), encoding="utf-8"))
KEYS = {"七年级上册": "7a", "七年级下册": "7b", "八年级上册": "8a",
        "八年级下册": "8b", "九年级上册": "9a", "九年级下册": "9b"}
report = []
for g in KN["grades"]:
    key = KEYS[g["grade"]]
    pages = json.load(io.open(os.path.join(OCR, "book_%s.json" % key), encoding="utf-8"))["pages"]
    report.append("== %s (%s) ==" % (key, g["grade"]))
    for ch in g["chapters"]:
        short = re.sub(r"^第[一二三四五六七八九十]+章\s*", "", ch["title"])
        frags = [short[:i] for i in (2, 3, 4, 5) if len(short) >= i]
        hits = []
        for i, p in enumerate(pages):
            if i < 6 or "目录" in p:
                continue
            head = re.sub(r"\s+", "", p[:100])
            if any(f in head for f in frags if f):
                hits.append((i, head[:60]))
        report.append("  %s | %s | first hits: %s" % (ch["title"], short, hits[:3]))
io.open(r"C:\goupibxb\mathapp\content\chapter_hits.txt", "w", encoding="utf-8").write("\n".join(report))
print("written")
