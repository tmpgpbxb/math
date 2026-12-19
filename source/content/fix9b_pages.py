import urllib.request, urllib.parse, json, time
for n in (125, 127):
    t=time.time()
    try:
        body = urllib.parse.urlencode({"inputUrl": "dzkb/czsx/9x/%03d.jpg" % n}).encode()
        req = urllib.request.Request("https://100875.com.cn/urlRel/generateUrl", data=body, headers={"User-Agent":"Mozilla/5.0","Content-Type":"application/x-www-form-urlencoded"})
        d = json.loads(urllib.request.urlopen(req, timeout=20).read().decode())
        u = d.get("data")
        r = urllib.request.urlopen(urllib.request.Request(u, headers={"User-Agent":"Mozilla/5.0"}), timeout=30)
        data = r.read()
        print(n, "ok", len(data), round(time.time()-t,2))
        open(r"C:\goupibxb\mathapp\content\dzkb\9b\%03d.jpg" % n, "wb").write(data)
    except Exception as e:
        print(n, "ERR", round(time.time()-t,2), repr(e)[:120])
