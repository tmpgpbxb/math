# -*- coding: utf-8 -*-
"""Get new-edition BNU junior math textbook PDF URLs from the national platform."""
import json
import re
import urllib.request

UA = "Mozilla/5.0"
BASE = "https://s-file-1.ykt.cbern.com.cn"
IDS = {
    "7a": "8376191d-2d32-4c68-aba9-2f6c9dbfdf4a",
    "7b": "547e13ff-e4c3-4542-b793-2c43dedb77c5",
    "8a": "85ac3198-7050-441c-a614-493ea53e8d4a",
    "8b": "146b5d39-425a-46ee-a645-f62f4a61e1c1",
    "9a": "4f797247-0ec5-4a00-9ad5-9942d4ff32c6",
    "9b": "fafe7c85-616a-4932-94d3-d6287b346e6b",
}


def get_json(url):
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=60) as r:
        return json.loads(r.read().decode("utf-8"))


result = {}
for key, cid in IDS.items():
    url = BASE + "/zxx/ndrv2/resources/tch_material/details/" + cid + ".json"
    try:
        d = get_json(url)
    except Exception as e:
        print(key, "detail fail", e)
        continue
    title = (d.get("global_title") or {}).get("zh-CN", "")
    pdfs = []
    def walk(o):
        if isinstance(o, dict):
            for k, v in o.items():
                if isinstance(v, str) and (".pdf" in v.lower()):
                    pdfs.append(v)
                else:
                    walk(v)
        elif isinstance(o, list):
            for v in o:
                walk(v)
    walk(d)
    # dedupe
    seen = []
    for p in pdfs:
        if p not in seen:
            seen.append(p)
    result[key] = {"id": cid, "title": title, "pdf": seen}
    print(key, len(seen))
    for p in seen[:3]:
        print("   ", p[:120].encode("ascii", "replace").decode())

with open(r"C:\goupibxb\mathapp\content\smart_pdf_urls.json", "w", encoding="utf-8") as f:
    json.dump(result, f, ensure_ascii=False, indent=1)
print("saved")
