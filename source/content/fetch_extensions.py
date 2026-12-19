# -*- coding: utf-8 -*-
"""Scan answer files for 需扩页 / 未找到, fetch extra teacher pages, write ext_flags.json."""
import io
import json
import os
import urllib.parse
import urllib.request

C = r"C:\goupibxb\mathapp\content"
tasks = {t["id"]: t for t in json.load(io.open(os.path.join(C, "vision_tasks", "ans_tasks.json"), encoding="utf-8"))["tasks"]}
tmap = json.load(io.open(os.path.join(C, "tbook_map.json"), encoding="utf-8"))


def sign(rel):
    body = urllib.parse.urlencode({"inputUrl": rel}).encode()
    req = urllib.request.Request("https://100875.com.cn/urlRel/generateUrl", data=body,
                                 headers={"User-Agent": "Mozilla/5.0", "Content-Type": "application/x-www-form-urlencoded"})
    return json.loads(urllib.request.urlopen(req, timeout=30).read().decode("utf-8"))["data"]


def fetch(k, p):
    m = tmap[k]
    d = os.path.join(C, "teacher_pages", k, "%03d.jpg" % p)
    if os.path.exists(d) and os.path.getsize(d) > 2000:
        return True
    rel = "%s/%03d.jpg" % (m["folder"], int(m["index"]) + p - 1)
    try:
        url = sign(rel)
        data = urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"}), timeout=60).read()
        os.makedirs(os.path.dirname(d), exist_ok=True)
        open(d, "wb").write(data)
        return True
    except Exception as e:
        print("fetch fail", k, p, str(e)[:80])
        return False


flags = []
for k in ("7a", "7b", "8a", "8b", "9a", "9b"):
    d = os.path.join(C, "vision", "ans", k)
    if not os.path.isdir(d):
        continue
    for f in sorted(os.listdir(d)):
        if not f.endswith(".txt"):
            continue
        t = io.open(os.path.join(d, f), encoding="utf-8").read()
        if "需扩页" in t or "未找到" in t:
            tid = "%s_%s" % (k, f[:2])
            task = tasks.get(tid, {})
            printed = task.get("printed")
            extra = []
            if printed:
                for p in range(printed + 3, printed + 6):
                    if fetch(k, p):
                        extra.append(p)
            flags.append({"id": tid, "book": k, "index": f[:2], "section": task.get("section"), "printed": printed,
                          "flags": ("需扩页" if "需扩页" in t else "") + ("未找到" if "未找到" in t else ""),
                          "extraPages": extra})
json.dump({"flags": flags}, io.open(os.path.join(C, "vision_tasks", "ext_flags.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print("flags", len(flags))
for x in flags:
    print(x["id"], x["section"].encode("unicode_escape").decode() if x.get("section") else "", x["printed"], x["flags"], x["extraPages"])
