# -*- coding: utf-8 -*-
"""Fetch the national textbook platform catalog and locate new BNU math textbooks."""
import json
import urllib.request

UA = "Mozilla/5.0"
BASE = "https://s-file-1.ykt.cbern.com.cn"
OUT = r"C:\goupibxb\mathapp\content"


def get(url, timeout=60):
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        return json.loads(r.read().decode("utf-8"))


ver = get(BASE + "/zxx/ndrs/resources/tch_material/version/data_version.json")
print("version:", ver.get("module_version"))
urls = [u.strip() for u in ver["urls"].split(",") if u.strip()]
print("parts:", len(urls))

items = []
for u in urls:
    try:
        data = get(u, 120)
    except Exception as e:
        print("part fail", u, e)
        continue
    if isinstance(data, list):
        items.extend(data)
    else:
        print("part type", type(data))
print("items:", len(items))

if items:
    print("sample keys:", list(items[0].keys()))

hits = []
for it in items:
    s = json.dumps(it, ensure_ascii=False)
    if "数学" in s and "北师" in s:
        hits.append(it)

print("hits:", len(hits))
with open(OUT + r"\smart_hits.json", "w", encoding="utf-8") as f:
    json.dump(hits, f, ensure_ascii=False, indent=1)

for it in hits[:20]:
    titles = it.get("title") or it.get("global_title") or {}
    if isinstance(titles, dict):
        title = titles.get("zh-CN") or list(titles.values())[0] if titles else ""
    else:
        title = str(titles)
    print(it.get("id"), "|", title)
