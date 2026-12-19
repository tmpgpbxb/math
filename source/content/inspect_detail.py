import json, urllib.request, io
cid = "8376191d-2d32-4c68-aba9-2f6c9dbfdf4a"
req = urllib.request.Request("https://s-file-1.ykt.cbern.com.cn/zxx/ndrv2/resources/tch_material/details/%s.json" % cid, headers={"User-Agent":"Mozilla/5.0"})
d = json.loads(urllib.request.urlopen(req, timeout=60).read().decode("utf-8"))
io.open(r"C:\goupibxb\mathapp\content\detail_7a.json","w",encoding="utf-8").write(json.dumps(d, ensure_ascii=False, indent=1))
print("keys", list(d.keys()))
print("ti_items count", len(d.get("ti_items") or []))
for ti in (d.get("ti_items") or [])[:6]:
    print({k: (v if not isinstance(v, (list, dict)) else type(v).__name__) for k, v in ti.items()})
print("ref-path:", d.get("ref-path"), "cs_path:", d.get("cs_path"))
