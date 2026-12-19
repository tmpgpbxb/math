# -*- coding: utf-8 -*-
"""Download correct teacher pages: map tocr index T -> printed page T - (index-2)."""
import io, json, os, urllib.parse, urllib.request, threading, time
C = r"C:\goupibxb\mathapp\content"
D = r"C:\goupibxb\mathapp\site\data"
ans = json.load(io.open(os.path.join(D, "answers.json"), encoding="utf-8"))
tmap = json.load(io.open(os.path.join(C, "tbook_map.json"), encoding="utf-8"))
OUT = os.path.join(C, "teacher_pages")
os.makedirs(OUT, exist_ok=True)
tasks = []
need = set()
for b in ans["books"]:
    k = b["key"]
    m = tmap[k]
    total = int(m["total"])
    offset = int(m["index"]) - 2
    for s in b["sections"]:
        T = s["teacherPage"]
        printed = T - offset
        pages = list(range(max(1, printed - 1), min(total, printed + 3) + 1))
        tasks.append({"book": k, "section": s["section"], "teacherPage": T, "printed": printed, "pages": pages})
        for p in pages:
            need.add((k, p))
json.dump({"tasks": tasks}, io.open(os.path.join(C, "vision_tasks", "ans_tasks.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print("sections", len(tasks), "unique teacher pages", len(need), flush=True)

def sign(rel):
    body = urllib.parse.urlencode({"inputUrl": rel}).encode()
    req = urllib.request.Request("https://100875.com.cn/urlRel/generateUrl", data=body, headers={"User-Agent":"Mozilla/5.0","Content-Type":"application/x-www-form-urlencoded"})
    data = json.loads(urllib.request.urlopen(req, timeout=30).read().decode("utf-8"))
    if data.get("status") != "success": raise Exception("sign")
    return data["data"]

items = sorted(need)
idx = [0]
def work():
    while True:
        try:
            k, p = items[idx[0]]
            idx[0] += 1
        except IndexError:
            return
        m = tmap[k]
        d = os.path.join(OUT, k, "%03d.jpg" % p)
        os.makedirs(os.path.dirname(d), exist_ok=True)
        if os.path.exists(d) and os.path.getsize(d) > 2000: continue
        rel = "%s/%03d.jpg" % (m["folder"], int(m["index"]) + p - 1)
        for attempt in range(4):
            try:
                url = sign(rel)
                data = urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent":"Mozilla/5.0"}), timeout=60).read()
                if len(data) < 2000: raise Exception("small")
                open(d, "wb").write(data)
                break
            except Exception:
                time.sleep(1 + attempt)
ths = [threading.Thread(target=work) for _ in range(8)]
for t in ths: t.start()
for t in ths: t.join()
tot = sum(len(os.listdir(os.path.join(OUT, k))) for k in os.listdir(OUT) if os.path.isdir(os.path.join(OUT, k)))
print("DONE unique now", len(need), "files total", tot, flush=True)
