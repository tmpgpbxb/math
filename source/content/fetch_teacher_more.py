import io, json, os, urllib.parse, urllib.request
C = r"C:\goupibxb\mathapp\content"
tmap = json.load(io.open(os.path.join(C, "tbook_map.json"), encoding="utf-8"))
def sign(rel):
    body = urllib.parse.urlencode({"inputUrl": rel}).encode()
    req = urllib.request.Request("https://100875.com.cn/urlRel/generateUrl", data=body, headers={"User-Agent":"Mozilla/5.0","Content-Type":"application/x-www-form-urlencoded"})
    return json.loads(urllib.request.urlopen(req, timeout=30).read().decode("utf-8"))["data"]
def fetch(k, pages):
    m = tmap[k]
    for p in pages:
        d = os.path.join(C, "teacher_pages", k, "%03d.jpg" % p)
        if os.path.exists(d) and os.path.getsize(d) > 2000:
            print("have", k, p); continue
        rel = "%s/%03d.jpg" % (m["folder"], int(m["index"]) + p - 1)
        try:
            url = sign(rel)
            data = urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent":"Mozilla/5.0"}), timeout=60).read()
            os.makedirs(os.path.dirname(d), exist_ok=True)
            open(d, "wb").write(data)
            print("got", k, p, len(data))
        except Exception as e:
            print("fail", k, p, str(e)[:80])
fetch("7a", [23,24,25,26,40,41,42,43,45,46,47])
fetch("9b", [14,15,16,17,18,28,29,30,31,44,45,46,55,56,57,77,78,79,122,123,124,137,138,139])
