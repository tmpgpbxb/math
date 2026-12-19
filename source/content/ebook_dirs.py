import urllib.request, urllib.parse, json, io

def post(path, data):
    body = urllib.parse.urlencode(data).encode()
    req = urllib.request.Request("https://100875.com.cn" + path, data=body,
                                 headers={"User-Agent": "Mozilla/5.0", "Content-Type": "application/x-www-form-urlencoded"})
    return json.loads(urllib.request.urlopen(req, timeout=60).read().decode("utf-8"))

for typ in ["Ebook", "Textbook", "TeacherBook"]:
    try:
        res = post("/ebook/ebookDirectory", {"subjectId": "chuzhong-shuxue", "sectionId": "chuzhong",
                                             "resourceTypeTwoLevelId": typ, "versionId": "beishidaban"})
        lst = res.get("ebookList") or []
        print("==", typ, "count", len(lst))
        for e in lst:
            print("  ", e.get("id"), e.get("contributeId"), e.get("bookName"))
    except Exception as ex:
        print(typ, "err", ex)
