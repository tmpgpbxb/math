import urllib.request, urllib.parse, json, time
t=time.time()
body = urllib.parse.urlencode({"inputUrl": "dzkb/czsx/9x/050.jpg"}).encode()
req = urllib.request.Request("https://100875.com.cn/urlRel/generateUrl", data=body, headers={"User-Agent":"Mozilla/5.0","Content-Type":"application/x-www-form-urlencoded"})
d = json.loads(urllib.request.urlopen(req, timeout=30).read().decode())
print("sign", round(time.time()-t,2))
t=time.time()
try:
    r = urllib.request.urlopen(urllib.request.Request(d["data"], headers={"User-Agent":"Mozilla/5.0"}), timeout=40)
    data = r.read()
    print("download", round(time.time()-t,2), len(data))
except Exception as e:
    print("download fail", round(time.time()-t,2), e)
