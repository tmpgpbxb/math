# -*- coding: utf-8 -*-
import base64
import io
import json
import os
import subprocess
import time
import urllib.request

import websocket

CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"
OUT = r"C:\goupibxb\mathapp\content"
PORT = 9240
UD = os.path.join(OUT, "chrome-prof-final")
proc = subprocess.Popen([CHROME, "--headless=new", "--disable-gpu", "--no-sandbox", "--hide-scrollbars",
                         "--remote-debugging-port=%d" % PORT, "--window-size=420,900",
                         "--user-data-dir=" + UD, "about:blank"],
                        stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
page = None
for _ in range(40):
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


def shot(name):
    r = send("Page.captureScreenshot", {"format": "png"})
    open(os.path.join(OUT, name), "wb").write(base64.b64decode(r["data"]))
    return os.path.getsize(os.path.join(OUT, name))


send("Page.enable")
send("Runtime.enable")
send("Log.enable")
send("Network.enable")
send("Network.setCacheDisabled", {"cacheDisabled": True})
send("Emulation.setDeviceMetricsOverride", {"width": 390, "height": 844, "deviceScaleFactor": 2, "mobile": True})
send("Page.navigate", {"url": "https://tmpgpbxb.github.io/math/web/?v=final"})
drain(7)
out = []
out.append("stats: " + str(ev("Array.from(document.querySelectorAll('#homeStats .stat-card b')).map(b=>b.textContent)")))
out.append("asset base: " + str(ev("window.__dshProbe ? window.__dshProbe.then(b=>b) : 'no-probe'")))
out.append("shot home: " + str(shot("final_home.png")))

ev("document.querySelector('.tab[data-view=\"exercises\"]').click()")
drain(7)
out.append("exercise cards: " + str(ev("document.querySelectorAll('#exerciseList .card').length")))
out.append("first card: " + str(ev("(document.querySelector('#exerciseList .card')||{}).innerText")))
out.append("answer cards: " + str(ev("document.querySelectorAll('#exerciseList .card[data-kind=\"ans\"]').length")))
ev("document.querySelector('#exerciseList .card').click()")
drain(2)
out.append("modal title: " + str(ev("(document.querySelector('#modalTitle')||{}).textContent")))
out.append("modal text: " + str(ev("((document.querySelector('.modal')||document.querySelector('#modal')||{}).innerText||'').slice(0,160)")))
out.append("shot ex: " + str(shot("final_exercise.png")))
ev("if (document.querySelector('.modal-close')) document.querySelector('.modal-close').click()")
drain(1)

ev("document.querySelector('.tab[data-view=\"books\"]').click()")
drain(5)
out.append("book cards: " + str(ev("document.querySelectorAll('#bookList .card').length")))
out.append("errors: " + str([e for e in events if e.get("method") in ("Runtime.exceptionThrown", "Log.entryAdded")])[:500])
io.open(os.path.join(OUT, "cdp_final.txt"), "w", encoding="utf-8").write("\n".join(out))
try:
    proc.kill()
except Exception:
    pass
print("done")
