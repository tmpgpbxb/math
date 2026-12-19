import json, urllib.request, io
cid = "547e13ff-e4c3-4542-b793-2c43dedb77c5"
req = urllib.request.Request("https://s-file-1.ykt.cbern.com.cn/zxx/ndrv2/resources/tch_material/details/%s.json" % cid, headers={"User-Agent":"Mozilla/5.0"})
d = json.loads(urllib.request.urlopen(req, timeout=60).read().decode("utf-8"))
out = []
for ti in d.get("ti_items") or []:
    out.append({"flag": ti.get("ti_file_flag"), "fmt": ti.get("ti_format"), "size": ti.get("ti_size"), "store": (ti.get("ti_storages") or [""])[0]})
io.open(r"C:\goupibxb\mathapp\content\detail_7b_items.json","w",encoding="utf-8").write(json.dumps(out, ensure_ascii=False, indent=1))
print("count", len(out))
print("keys of first", list(d.get("ti_items")[0].keys()))
