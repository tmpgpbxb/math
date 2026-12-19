# -*- coding: utf-8 -*-
"""Add section labels to exercises.json pages."""
import io
import json
import re

PATH = r"C:\goupibxb\mathapp\site\data\exercises.json"
data = json.load(io.open(PATH, encoding="utf-8"))

def section_at(text):
    t = re.sub(r"\s+", "", text)
    m = re.search(r"习[题題](\d)[.．·,，](\d)", t)
    if m:
        return "习题 %s.%s" % (m.group(1), m.group(2))
    if "复习" in t[:25]:
        return "复习题"
    return None

for b in data["books"]:
    for it in b["exercises"]:
        it["section"] = section_at(it.get("text", ""))
json.dump(data, io.open(PATH, "w", encoding="utf-8"), ensure_ascii=False)
print("sections added")
