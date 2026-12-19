import json, urllib.request, io
ids = {"7b":"547e13ff-e4c3-4542-b793-2c43dedb77c5","8a":"85ac3198-7050-441c-a614-493ea53e8d4a","8b":"146b5d39-425a-46ee-a645-f62f4a61e1c1","9a":"4f797247-0ec5-4a00-9ad5-9942d4ff32c6","9b":"fafe7c85-616a-4932-94d3-d6287b346e6b"}
out = {}
for k, cid in ids.items():
    req = urllib.request.Request("https://s-file-1.ykt.cbern.com.cn/zxx/ndrv2/resources/tch_material/details/%s.json" % cid, headers={"User-Agent":"Mozilla/5.0"})
    d = json.loads(urllib.request.urlopen(req, timeout=60).read().decode("utf-8"))
    for ti in d.get("ti_items") or []:
        if ti.get("ti_format") == "pdf" and ti.get("ti_file_flag") == "source":
            st = ti.get("ti_storages") or []
            out[k] = {"size": ti.get("ti_size"), "url": st[0] if st else "", "md5": ti.get("ti_md5")}
            break
io.open(r"C:\goupibxb\mathapp\content\new_pdf_urls.json","w",encoding="utf-8").write(json.dumps(out, ensure_ascii=False, indent=1))
for k,v in out.items():
    print(k, v["size"], v["url"].encode("ascii","replace").decode()[-80:])
