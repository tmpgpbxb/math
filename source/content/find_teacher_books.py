# -*- coding: utf-8 -*-
"""Search the national textbook platform catalog for BNU teacher books (teacher's editions)."""
import io
import json
import urllib.request

UA = "Mozilla/5.0"
BASE = "https://s-file-1.ykt.cbern.com.cn"


def get(url, timeout=90):
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        return json.loads(r.read().decode("utf-8"))


ver = get(BASE + "/zxx/ndrs/resources/tch_material/version/data_version.json")
urls = [u.strip() for u in ver["urls"].split(",") if u.strip()]
items = []
for u in urls:
    try:
        data = get(u, 120)
        if isinstance(data, list):
            items.extend(data)
    except Exception as e:
        print("part fail", e)
print("items", len(items))

hits = []
for it in items:
    s = json.dumps(it, ensure_ascii=False)
    if "数学" in s and "北师" in s and ("教师" in s or "教学用书" in s or "答案" in s):
        hits.append(it)

print("hits", len(hits))
out = []
for it in hits:
    t = (it.get("global_title") or {}).get("zh-CN", "")
    out.append({"id": it.get("id"), "title": t})
    print(it.get("id"), t)
io.open(r"C:\goupibxb\mathapp\content\teacher_books.json", "w", encoding="utf-8").write(
    json.dumps(out, ensure_ascii=False, indent=1))
