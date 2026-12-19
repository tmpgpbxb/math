import urllib.request, urllib.parse, json, io

def post(path, data):
    body = urllib.parse.urlencode(data).encode()
    req = urllib.request.Request("https://100875.com.cn" + path, data=body,
                                 headers={"User-Agent": "Mozilla/5.0", "Content-Type": "application/x-www-form-urlencoded"})
    return json.loads(urllib.request.urlopen(req, timeout=60).read().decode("utf-8"))

res = post("/ebook/ebookDirectory", {"subjectId": "chuzhong-shuxue", "sectionId": "chuzhong",
                                     "resourceTypeTwoLevelId": "TeacherBook", "versionId": "beishidaban"})
print("status", res.get("status"), "keys", list(res.keys()))
lst = res.get("ebookList") or []
print("count", len(lst))
out = []
for e in lst:
    out.append({k: e.get(k) for k in ("id", "contributeId", "bookName", "subjectName", "resourceTypeTwoLevelId")})
    print(e.get("id"), e.get("contributeId"), e.get("subjectName"), e.get("bookName"))
io.open(r"C:\goupibxb\mathapp\content\ebook_list.json", "w", encoding="utf-8").write(json.dumps(lst, ensure_ascii=False, indent=1))
