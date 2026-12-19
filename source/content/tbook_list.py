import urllib.request, urllib.parse, json

def post(path, data):
    body = urllib.parse.urlencode(data).encode()
    req = urllib.request.Request("https://100875.com.cn" + path, data=body,
                                 headers={"User-Agent": "Mozilla/5.0", "Content-Type": "application/x-www-form-urlencoded"})
    return json.loads(urllib.request.urlopen(req, timeout=60).read().decode("utf-8"))

cat = post("/ebook/catalogList", {"resId": "33620d04266744009b1ed770967b6642"})
d = cat["data"][0]
print("keys:", sorted(d.keys()))
for k in ("subjectId", "sectionId", "resourceTypeTwoLevelId", "versionId", "bookName", "subjectName", "contributeId", "picture"):
    print(k, "=", d.get(k))
