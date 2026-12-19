import os, re
roots = [r"C:\goupibxb\mathapp\site", r"C:\goupibxb\mathapp\android", r"C:\goupibxb\gpbxb", r"C:\goupibxb\zhaosheng-main"]
for root in roots:
    for dp, dn, fn in os.walk(root):
        if "node_modules" in dp or "build" in dp.split(os.sep):
            continue
        for f in fn:
            if f.endswith((".html", ".js", ".css", ".java", ".xml", ".json")):
                p = os.path.join(dp, f)
                try:
                    s = open(p, encoding="utf-8", errors="ignore").read()
                except Exception:
                    continue
                if "gpbxbxh" in s or "goupiBXB" in s:
                    hits = sorted(set(re.findall(r"(?:https?://)?(?:gpbxbxh|goupiBXB)[^\s\"'<>)]*", s)))
                    print(p.replace(r"C:\goupibxb", ""), "->", hits[:6])
