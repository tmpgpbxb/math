# -*- coding: utf-8 -*-
"""Discover teacher-book page folder paths and page counts from 100875.com.cn."""
import io
import json
import urllib.parse
import urllib.request

BASE = "https://100875.com.cn"
UA = {"User-Agent": "Mozilla/5.0", "Content-Type": "application/x-www-form-urlencoded"}

BOOKS = [
    ("7a", "33620d04266744009b1ed770967b6642", "9054"),
    ("7b", "2075c7c540c5422eaa7b40e44036e324", "9047"),
    ("8a", "9861ff4c575d4ba0b717befdb0a74c2f", "9005"),
    ("8b", "0eb554faee6047669758ad82d58e7272", "9108"),
    ("9a", "b9e1ccdd201b41409e3d7cff2989b113", "9044"),
    ("9b", "8d4f31a9344f4ad0ae9bf9d7e616f75f", "9033"),
]


def post(path, data):
    body = urllib.parse.urlencode(data).encode()
    req = urllib.request.Request(BASE + path, data=body, headers=UA)
    return json.loads(urllib.request.urlopen(req, timeout=60).read().decode("utf-8"))


out = {}
for key, res_id, cid in BOOKS:
    cat = post("/ebook/catalogList", {"resId": res_id})
    items = cat["data"][0]["catalogList"]
    node = None
    for it in items:
        if it.get("deep") in ("5", "6", "7") and it.get("bookId"):
            node = it
            break
    pic = post("/ebook/bookPictureList", {"bookId": node["bookId"], "contributeId": cid})
    d = pic["data"][0]
    url = d["picture"]
    path = url.split("?")[0].split(".com.cn/")[1]
    folder = path.rsplit("/", 1)[0]
    out[key] = {"resId": res_id, "contributeId": cid, "node": node["cataName"],
                "index": d["indexNum"], "total": d["totalNum"], "folder": folder,
                "first": path}
    print(key, "folder", folder, "index", d["indexNum"], "total", d["totalNum"], "node", node["cataName"])

io.open(r"C:\goupibxb\mathapp\content\tbook_map.json", "w", encoding="utf-8").write(
    json.dumps(out, ensure_ascii=False, indent=1))
