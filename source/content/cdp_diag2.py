# -*- coding: utf-8 -*-
import io
import json
import os
import subprocess
import time
import urllib.request

import websocket

CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"
UD = r"C:\goupibxb\mathapp\content\chrome-prof3"
OUT = r"C:\goupibxb\mathapp\content\cdp_diag2.txt"
URL = "https://tmpgpbxb.github.io/math/web/?v=999"
PORT = 9226

subprocess.Popen([CHROME, "--headless=new", "--disable-gpu", "--no-sandbox", "--hide-scrollbars",
                  "--remote-debugging-port=%d" % PORT, "--window-size=390,844",
                  "--user-data-dir=" + UD, "about:blank"],
                 stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
for _ in range(20):
    time.sleep(1)
    try:
        tabs = json.load(urllib.request.urlopen("http://127.0.0.1:%d/json" % PORT))
        page = [t for t in tabs if t.get("type") == "page"][0]
        break
    except Exception:
        pass
ws = websocket.create_connection(page["webSocketDebuggerUrl"], timeout=60)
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


out = []
send("Page.enable")
send("Runtime.enable")
send("Log.enable")
send("Network.enable")
send("Network.setCacheDisabled", {"cacheDisabled": True})
send("Emulation.setDeviceMetricsOverride", {"width": 390, "height": 844, "deviceScaleFactor": 2, "mobile": True})
send("Page.navigate", {"url": URL})
drain(6)
out.append("home stats: " + str(ev("Array.from(document.querySelectorAll('#homeStats .stat-card b')).map(b=>b.textContent)")))

ev("document.querySelector('.tab[data-view=\"practice\"]').click()")
drain(4)
out.append("practice progress: " + str(ev("document.getElementById('practiceProgress').textContent")))

ev("document.querySelector('.tab[data-view=\"video\"]').click()")
drain(4)
out.append("video cards: " + str(ev("document.querySelectorAll('#videoList .video-row').length")))
out.append("video chips: " + str(ev("Array.from(document.querySelectorAll('#videoChips .chip')).map(c=>c.textContent)")))
ev("Array.from(document.querySelectorAll('#videoChips .chip')).find(c=>c.textContent==='全书复习').click()")
drain(1)
out.append("review cards: " + str(ev("document.querySelectorAll('#videoList .video-row').length")))
ev("document.querySelector('#videoList .video-row').click()")
drain(7)
out.append("player has buffer: " + str(ev("!!document.getElementById('vpBuffer')")))
out.append("player video state: " + str(ev("(()=>{const v=document.getElementById('vp');if(!v)return null;return {ready:v.readyState, net:v.networkState, dur:v.duration, src:v.currentSrc, paused:v.paused, cur:v.currentTime}})()")))
out.append("buffer visible: " + str(ev("document.getElementById('vpBuffer') ? document.getElementById('vpBuffer').className : null")))
r = send("Page.captureScreenshot", {"format": "png"})
open(r"C:\goupibxb\mathapp\content\cdp_video2.png", "wb").write(__import__("base64").b64decode(r["data"]))
out.append("errors: " + str([e for e in events if e.get("method") in ("Runtime.exceptionThrown", "Log.entryAdded")])[:800])
io.open(OUT, "w", encoding="utf-8").write("\n".join(out))
print("done")
