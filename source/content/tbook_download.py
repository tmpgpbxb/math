# -*- coding: utf-8 -*-
"""Download teacher-book page images (signed URLs) for one book."""
import io
import json
import os
import sys
import threading
import time
import urllib.parse
import urllib.request

MAP = json.load(io.open(r"C:\goupibxb\mathapp\content\tbook_map.json", encoding="utf-8"))
ROOT = r"C:\goupibxb\mathapp\content\tbooks"
UA = "Mozilla/5.0"


def sign(rel):
    body = urllib.parse.urlencode({"inputUrl": rel}).encode()
    req = urllib.request.Request("https://100875.com.cn/urlRel/generateUrl", data=body,
                                 headers={"User-Agent": UA, "Content-Type": "application/x-www-form-urlencoded"})
    data = json.loads(urllib.request.urlopen(req, timeout=30).read().decode("utf-8"))
    if data.get("status") != "success":
        raise Exception("sign failed: " + str(data.get("message")))
    return data["data"]


def download_one(key, folder, i, outdir):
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
                print("FAIL", key, i, e, flush=True)
                return False
            time.sleep(1)
    return False


def main(key):
    info = MAP[key]
    outdir = os.path.join(ROOT, key)
    os.makedirs(outdir, exist_ok=True)
    total = int(info["total"])
    folder = info["folder"]
    lock = threading.Lock()
    counter = {"done": 0, "fail": 0}
    t0 = time.time()

    def work(i):
        ok = download_one(key, folder, i, outdir)
        with lock:
            counter["done"] += 1
            if not ok:
                counter["fail"] += 1
            if counter["done"] % 25 == 0 or counter["done"] == total:
                io.open(os.path.join(ROOT, "progress.txt"), "a", encoding="utf-8").write(
                    "%s %d/%d fail=%d %.1fs\n" % (key, counter["done"], total, counter["fail"], time.time() - t0))
                print("%s %d/%d fail=%d %.0fs" % (key, counter["done"], total, counter["fail"], time.time() - t0), flush=True)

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
    main(sys.argv[1])
