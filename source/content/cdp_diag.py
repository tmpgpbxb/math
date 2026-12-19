# -*- coding: utf-8 -*-
"""Quick diagnostics for live web app via CDP."""
import io
import json
import os
import subprocess
import time
import urllib.request

import websocket

CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"
UD = r"C:\goupibxb\mathapp\content\chrome-prof2"
OUT = r"C:\goupibxb\mathapp\content\cdp_diag.txt"
URL = "https://tmpgpbxb.github.io/math/web/?v=777"
PORT = 9225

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
out.append("tabs: " + str(ev("Array.from(document.querySelectorAll('.tab')).map(t=>[t.dataset.view, Math.round(t.getBoundingClientRect().top), Math.round(t.getBoundingClientRect().width)])")))
out.append("flexWrap: " + str(ev("getComputedStyle(document.querySelector('.tabs')).flexWrap")))
out.append("sheets: " + str(ev("Array.from(document.styleSheets).map(s=>s.href)")))
out.append("innerWidth: " + str(ev("innerWidth")))

ev("document.querySelector('.tab[data-view=\"knowledge\"]').click()")
drain(6)
out.append("knowledge cards: " + str(ev("document.querySelectorAll('#knowledgeList .card').length")))
out.append("knowledge text: " + str(ev("(document.getElementById('knowledgeList')||{}).textContent.slice(0,120)")))

ev("document.querySelector('.tab[data-view=\"exercises\"]').click()")
drain(10)
out.append("exercise cards: " + str(ev("document.querySelectorAll('#exerciseList .card').length")))
out.append("exercise text: " + str(ev("(document.getElementById('exerciseList')||{}).textContent.slice(0,160)")))

out.append("errors: " + str([e for e in events if e.get("method") in ("Runtime.exceptionThrown", "Log.entryAdded")])[:1200])
io.open(OUT, "w", encoding="utf-8").write("\n".join(out))
print("done")
