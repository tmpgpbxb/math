import json, io, urllib.request, urllib.parse, os
C = r"C:\goupibxb\mathapp\content"
m = json.load(io.open(os.path.join(C, "tbook_map.json"), encoding="utf-8"))
for k, v in m.items():
    print(k, v.get("folder"), v.get("index"), v.get("total"))
# fetch teacher 7a pages 28,29 and 9b teacher pages 30,31 if possible
def sign(rel):
    body = urllib.parse.urlencode({"inputUrl": rel}).encode()
    req = urllib.request.Request("https://100875.com.cn/urlRel/generateUrl", data=body, headers={"User-Agent": "Mozilla/5.0", "Content-Type": "application/x-www-form-urlencoded"})
    data = json.loads(urllib.request.urlopen(req, timeout=30).read().decode("utf-8"))
    return data["data"]
outdir = os.path.join(C, "teacher_samples")
os.makedirs(outdir, exist_ok=True)
v = m["7a"]
for p in (28, 29):
    rel = "%s/%03d.jpg" % (v["folder"], int(v["index"]) + p - 1)
    try:
        url = sign(rel)
        data = urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"}), timeout=60).read()
        open(os.path.join(outdir, "7a_p%d.jpg" % p), "wb").write(data)
        print("saved 7a p%d" % p, len(data))
    except Exception as e:
        print("fail", p, str(e)[:120])
