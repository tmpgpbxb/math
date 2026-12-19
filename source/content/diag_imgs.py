# -*- coding: utf-8 -*-
import json
import os
import subprocess
import time
import urllib.request

import websocket

CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"
OUT = r"C:\goupibxb\mathapp\content"
PORT = 9231
UD = os.path.join(OUT, "chrome-prof7")
subprocess.Popen([CHROME, "--headless=new", "--disable-gpu", "--no-sandbox", "--hide-scrollbars",
                  "--remote-debugging-port=%d" % PORT, "--window-size=1280,1100",
                  "--user-data-dir=" + UD, "about:blank"],
                 stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
page = None
for _ in range(30):
    time.sleep(1)
    try:
        tabs = json.load(urllib.request.urlopen("http://127.0.0.1:%d/json" % PORT))
        page = [t for t in tabs if t.get("type") == "page"][0]
        break
    except Exception:
        pass
ws = websocket.create_connection(page["webSocketDebuggerUrl"], timeout=90)
mid = [0]
events = []


def send(method, params=None):
    mid[0] += 1
    i = mid[0]
    ws.send(json.dumps({"id": i, "method": method, "params": params or {}}))
    while True:
        m = json.loads(ws.recv())
        if m.get("id") == i:
            return m.get("result")
        if "method" in m:
            events.append(m)


def drain(sec):
    end = time.time() + sec
    ws.settimeout(0.3)
    while time.time() < end:
        try:
            m = json.loads(ws.recv())
            if "method" in m:
                events.append(m)
        except Exception:
            pass


def ev(expr):
    r = send("Runtime.evaluate", {"expression": expr, "returnByValue": True, "awaitPromise": True})
    return r.get("result", {}).get("value")


send("Page.enable")
send("Runtime.enable")
send("Network.enable")
send("Log.enable")
send("Network.setCacheDisabled", {"cacheDisabled": True})
send("Emulation.setDeviceMetricsOverride", {"width": 1280, "height": 1100, "deviceScaleFactor": 1, "mobile": False})
send("Page.navigate", {"url": "https://tmpgpbxb.github.io/gpbxb/#partner"})
drain(6)
ev("document.getElementById('partner').scrollIntoView({block:'start'})")
drain(7)
out = []
out.append("imgs: " + str(ev("Array.from(document.querySelectorAll('#partner img')).map(i=>[i.getAttribute('src'), i.complete, i.naturalWidth, i.getBoundingClientRect().height])")))
out.append("fetch svg: " + str(ev("fetch('assets/logo-greenbelt.svg').then(r=>r.status).catch(e=>'ERR '+e)")))
out.append("fetch jpg: " + str(ev("fetch('assets/meal-tray.jpg').then(r=>r.status).catch(e=>'ERR '+e)")))
out.append("base: " + str(ev("document.baseURI")))
reqs = []
for e in events:
    if e.get("method") in ("Network.responseReceived", "Network.loadingFailed"):
        p = e["params"]
        url = (p.get("response") or {}).get("url", "")
        if "assets/" in url or p.get("type") in ("Image", "Stylesheet"):
            reqs.append("%s %s %s" % (e["method"], url, p.get("errorText", (p.get("response") or {}).get("status", ""))))
    if e.get("method") in ("Log.entryAdded", "Runtime.exceptionThrown"):
        reqs.append("LOG " + json.dumps(e["params"])[:300])
out.append("\n".join(reqs[-20:]))
open(os.path.join(OUT, "diag_imgs.txt"), "w", encoding="utf-8").write("\n".join(out))
print("done")
