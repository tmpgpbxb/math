import io, json, os, urllib.parse, urllib.request
C = r"C:\goupibxb\mathapp\content"
tmap = json.load(io.open(os.path.join(C, "tbook_map.json"), encoding="utf-8"))
def sign(rel):
    body = urllib.parse.urlencode({"inputUrl": rel}).encode()
    req = urllib.request.Request("https://100875.com.cn/urlRel/generateUrl", data=body, headers={"User-Agent":"Mozilla/5.0","Content-Type":"application/x-www-form-urlencoded"})
    return json.loads(urllib.request.urlopen(req, timeout=30).read().decode("utf-8"))["data"]
need = {
 "7b": [208, 257],
 "8b": [315, 357],
 "9a": [139,140,141,142,169,189,230,231,232,295,296,297,298,299,300,301,302,303,341,342,370,371,372,373],
 "9b": list(range(1, 226)),
}
for k, pages in need.items():
    m = tmap[k]; got = 0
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
            print("fail", k, p, str(e)[:60])
    print(k, "fetched", got)
