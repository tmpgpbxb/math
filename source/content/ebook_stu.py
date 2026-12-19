import urllib.request, urllib.parse, json

def post(path, data):
    body = urllib.parse.urlencode(data).encode()
    req = urllib.request.Request("https://100875.com.cn" + path, data=body,
                                 headers={"User-Agent": "Mozilla/5.0", "Content-Type": "application/x-www-form-urlencoded"})
    return json.loads(urllib.request.urlopen(req, timeout=60).read().decode("utf-8"))

cat = post("/ebook/catalogList", {"resId": "49967e78c6a74d3f8a8d8556bbad91af"})
d = cat["data"][0]
for k in ("subjectId", "sectionId", "resourceTypeTwoLevelId", "versionId", "bookName", "subjectName", "picture"):
    print(k, "=", d.get(k))
for typ in ["Ebook", "电子课本", "StudentBook", "Book", "TextBook", "EBook"]:
    try:
        res = post("/ebook/ebookDirectory", {"subjectId": d.get("subjectId"), "sectionId": d.get("sectionId"),
                                             "resourceTypeTwoLevelId": typ, "versionId": d.get("versionId")})
        print(typ, "->", len(res.get("ebookList") or []))
    except Exception as ex:
        print(typ, "err", ex)
