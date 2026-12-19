import urllib.request, urllib.parse, json, io

def post(path, data):
    body = urllib.parse.urlencode(data).encode()
    req = urllib.request.Request("https://100875.com.cn" + path, data=body,
                                 headers={"User-Agent": "Mozilla/5.0", "Content-Type": "application/x-www-form-urlencoded"})
    return json.loads(urllib.request.urlopen(req, timeout=60).read().decode("utf-8"))

res = post("/ebook/ebookDirectory", {"subjectId": "chuzhong-shuxue", "sectionId": "chuzhong",
                                     "resourceTypeTwoLevelId": "E-textbook", "versionId": "beishidaban"})
lst = res.get("ebookList") or []
out = []
for e in lst:
    rid, cid, name = e.get("id"), e.get("contributeId"), e.get("bookName")
    cat = post("/ebook/catalogList", {"resId": rid})
    node = None
    for it in cat["data"][0]["catalogList"]:
        if it.get("deep") in ("5", "6", "7") and it.get("bookId"):
            node = it
            break
    pic = post("/ebook/bookPictureList", {"bookId": node["bookId"], "contributeId": cid})
    d = pic["data"][0]
    url = d["picture"]
    path = url.split("?")[0].split(".com.cn/")[1]
    folder = path.rsplit("/", 1)[0]
    out.append({"id": rid, "contributeId": cid, "name": name, "folder": folder,
                "index": d["indexNum"], "total": d["totalNum"], "first": path})
    print(rid, cid, name, folder, d["totalNum"])
io.open(r"C:\goupibxb\mathapp\content\ebook_student_map.json", "w", encoding="utf-8").write(json.dumps(out, ensure_ascii=False, indent=1))
