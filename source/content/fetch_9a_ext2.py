import io, json, os, urllib.parse, urllib.request
C = r"C:\goupibxb\mathapp\content"
tmap = json.load(io.open(os.path.join(C, "tbook_map.json"), encoding="utf-8"))
def sign(rel):
    body = urllib.parse.urlencode({"inputUrl": rel}).encode()
    req = urllib.request.Request("https://100875.com.cn/urlRel/generateUrl", data=body, headers={"User-Agent":"Mozilla/5.0","Content-Type":"application/x-www-form-urlencoded"})
    return json.loads(urllib.request.urlopen(req, timeout=30).read().decode("utf-8"))["data"]
k = "9a"; m = tmap[k]; got = 0
pages = list(range(295, 304)) + list(range(341, 349)) + list(range(370, 374)) + [140, 141, 142]
for p in pages:
    d = os.path.join(C, "teacher_pages", k, "%03d.jpg" % p)
    if os.path.exists(d) and os.path.getsize(d) > 2000: continue
    rel = "%s/%03d.jpg" % (m["folder"], int(m["index"]) + p - 1)
    try:
        url = sign(rel)
        data = urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent":"Mozilla/5.0"}), timeout=60).read()
        os.makedirs(os.path.dirname(d), exist_ok=True)
        open(d, "wb").write(data); got += 1
    except Exception as e:
        print("fail", p, str(e)[:60])
print("fetched", got)
