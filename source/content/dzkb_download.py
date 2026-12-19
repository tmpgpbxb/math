# -*- coding: utf-8 -*-
"""Download official student e-book pages from 100875.com.cn for given books."""
import io
import json
import os
import sys
import threading
import time
import urllib.parse
import urllib.request

from PIL import Image

MAP = json.load(io.open(r"C:\goupibxb\mathapp\content\ebook_student_map.json", encoding="utf-8"))
BYNAME = {}
for e in MAP:
    n = e["name"]
    key = {"七年级上册": "7a", "七年级下册": "7b", "八年级上册": "8a", "八年级下册": "8b",
           "九年级上册": "9a", "九年级下册": "9b"}.get(n)
    if key:
        BYNAME[key] = e
ROOT = r"C:\goupibxb\mathapp\content\dzkb"
UA = "Mozilla/5.0"


def sign(rel):
    body = urllib.parse.urlencode({"inputUrl": rel}).encode()
    req = urllib.request.Request("https://100875.com.cn/urlRel/generateUrl", data=body,
                                 headers={"User-Agent": UA, "Content-Type": "application/x-www-form-urlencoded"})
    data = json.loads(urllib.request.urlopen(req, timeout=30).read().decode("utf-8"))
    if data.get("status") != "success":
        raise Exception("sign failed: " + str(data.get("message")))
    return data["data"]


def download_one(folder, i, outdir):
    rel = "%s/%03d.jpg" % (folder, i)
    dst = os.path.join(outdir, "%03d.jpg" % i)
    if os.path.exists(dst) and os.path.getsize(dst) > 1000:
        return True
    for attempt in range(3):
        try:
            url = sign(rel)
            req = urllib.request.Request(url, headers={"User-Agent": UA})
            data = urllib.request.urlopen(req, timeout=60).read()
            if len(data) < 1000:
                raise Exception("too small")
            with open(dst, "wb") as f:
                f.write(data)
            return True
        except Exception as e:
            if attempt == 2:
                print("FAIL", folder, i, e, flush=True)
                return False
            time.sleep(1)
    return False


def main(key):
    info = BYNAME[key]
    outdir = os.path.join(ROOT, key)
    os.makedirs(outdir, exist_ok=True)
    folder = info["folder"]
    total = int(info["total"])
    lock = threading.Lock()
    counter = {"done": 0, "fail": 0}
    t0 = time.time()

    def work(i):
        ok = download_one(folder, i, outdir)
        with lock:
            counter["done"] += 1
            if not ok:
                counter["fail"] += 1
            if counter["done"] % 25 == 0 or counter["done"] == total:
                print(key, counter["done"], "/", total, "fail", counter["fail"], "%.0fs" % (time.time() - t0), flush=True)

    threads = []
    for i in range(1, total + 1):
        t = threading.Thread(target=work, args=(i,))
        t.start()
        threads.append(t)
        if len(threads) >= 4:
            for t in threads:
                t.join()
            threads = []
    for t in threads:
        t.join()
    print("DONE", key, counter, flush=True)


if __name__ == "__main__":
    for k in sys.argv[1:]:
        main(k)
