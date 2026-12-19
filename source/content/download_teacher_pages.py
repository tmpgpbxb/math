# -*- coding: utf-8 -*-
"""Download teacher answer pages around each section; save task manifest."""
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
    for s in b["sections"]:
        tp = s["teacherPage"]
        pages = list(range(max(1, tp - 1), min(total, tp + 3) + 1))
        tasks.append({"book": k, "section": s["section"], "teacherPage": tp, "pages": pages})
        for p in pages:
            need.add((k, p))
json.dump({"tasks": tasks}, io.open(os.path.join(C, "vision_tasks", "ans_tasks.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print("sections", len(tasks), "unique teacher pages", len(need))

def sign(rel):
    body = urllib.parse.urlencode({"inputUrl": rel}).encode()
    req = urllib.request.Request("https://100875.com.cn/urlRel/generateUrl", data=body,
                                 headers={"User-Agent": "Mozilla/5.0", "Content-Type": "application/x-www-form-urlencoded"})
    data = json.loads(urllib.request.urlopen(req, timeout=30).read().decode("utf-8"))
    if data.get("status") != "success":
        raise Exception("sign failed")
    return data["data"]

lock = threading.Lock()
done = [0]
def worker(items):
    for k, p in items:
        d = os.path.join(OUT, k, "%03d.jpg" % p)
        os.makedirs(os.path.dirname(d), exist_ok=True)
        if os.path.exists(d) and os.path.getsize(d) > 2000:
            with lock:
                done[0] += 1
            continue
        m = tmap[k]
        rel = "%s/%03d.jpg" % (m["folder"], int(m["index"]) + p - 1)
        ok = False
        for attempt in range(4):
            try:
                url = sign(rel)
                data = urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"}), timeout=60).read()
                if len(data) < 2000:
                    raise Exception("small")
                open(d, "wb").write(data)
                ok = True
                break
            except Exception:
                time.sleep(1 + attempt)
        with lock:
            done[0] += 1
            if done[0] % 50 == 0:
                print("downloaded", done[0], "/", len(need), flush=True)

items = sorted(need)
threads = [threading.Thread(target=worker, args=(items[i::8],)) for i in range(8)]
for t in threads: t.start()
for t in threads: t.join()
print("DONE downloaded", done[0], flush=True)
