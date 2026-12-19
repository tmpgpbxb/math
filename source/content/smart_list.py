import json, io
hits = json.load(io.open(r"C:\goupibxb\mathapp\content\smart_hits.json", encoding="utf-8"))
out = []
for it in hits:
    t = it.get("global_title") or {}
    title = t.get("zh-CN") if isinstance(t, dict) else str(t)
    tis = it.get("ti_items") or []
    urls = []
    for ti in tis:
        if ti.get("ti_format") in ("PDF", "pdf", "application/pdf") or "pdf" in (ti.get("ti_file_flag") or "").lower():
            urls.append(ti.get("ti_storages", [])[:2])
        for s in (ti.get("ti_storages") or []):
            if ".pdf" in s:
                urls.append(s)
    out.append({"id": it.get("id"), "title": title, "label": it.get("global_label"), "pdf": urls, "tis": [ (x.get("ti_format"), x.get("ti_storages")) for x in tis ]})
io.open(r"C:\goupibxb\mathapp\content\smart_books.txt", "w", encoding="utf-8").write(json.dumps(out, ensure_ascii=False, indent=1))
print("done", len(out))
