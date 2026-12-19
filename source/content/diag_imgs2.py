# -*- coding: utf-8 -*-
import io
import json
import os
import subprocess
import time
import urllib.request

import websocket

CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"
OUT = r"C:\goupibxb\mathapp\content"
PORT = 9235
UD = os.path.join(OUT, "chrome-prof11")
subprocess.Popen([CHROME, "--headless=new", "--disable-gpu", "--no-sandbox", "--hide-scrollbars",
                  "--remote-debugging-port=%d" % PORT, "--window-size=1000,800",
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
send("Network.setCacheDisabled", {"cacheDisabled": True})
send("Emulation.setDeviceMetricsOverride", {"width": 1000, "height": 800, "deviceScaleFactor": 1, "mobile": False})
send("Page.navigate", {"url": "https://tmpgpbxb.github.io/gpbxb/#partner"})
drain(4)
ev("document.getElementById('partner').scrollIntoView({block:'start'})")
drain(8)
out = []
out.append("img state: " + str(ev("Array.from(document.querySelectorAll('#partner img')).map(i=>[i.getAttribute('src'), i.complete, i.naturalWidth, i.loading])")))
out.append("perf: " + str(ev("performance.getEntriesByType('resource').filter(a=>a.name.includes('/assets/')).map(a=>[a.name.split('/').pop(), Math.round(a.duration), a.transferSize, a.responseStatus])")))
out.append("newImage: " + str(ev("new Promise(r=>{const i=new Image(); i.onload=()=>r(['ok',i.naturalWidth]); i.onerror=()=>r(['err']); i.src='assets/meal-tray.jpg'; setTimeout(()=>r(['timeout', i.naturalWidth]), 12000);})")))
out.append("decode: " + str(ev("(async()=>{try{const i=document.querySelector('#partner img'); await i.decode(); return ['decoded', i.naturalWidth];}catch(e){return ['decodeerr', String(e)]}})()")))
out.append("img state2: " + str(ev("Array.from(document.querySelectorAll('#partner img')).map(i=>[i.getAttribute('src'), i.complete, i.naturalWidth])")))
for e in events:
    if e.get("method") == "Network.loadingFailed":
        out.append("FAILED: " + json.dumps(e["params"])[:200])
    if e.get("method") == "Network.loadingFinished":
        p = e["params"]
        out.append("FINISHED: %s %s" % (p.get("requestId"), p.get("encodedDataLength")))
io.open(os.path.join(OUT, "diag_imgs2.txt"), "w", encoding="utf-8").write("\n".join(out))
print("done")
