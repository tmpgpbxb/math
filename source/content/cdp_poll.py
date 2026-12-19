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
PORT = 9236
UD = os.path.join(OUT, "chrome-prof13")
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
ws = websocket.create_connection(page["webSocketDebuggerUrl"], timeout=120)
mid = [0]


def send(method, params=None):
    mid[0] += 1
    i = mid[0]
    ws.send(json.dumps({"id": i, "method": method, "params": params or {}}))
    while True:
        m = json.loads(ws.recv())
        if m.get("id") == i:
            return m.get("result")


def drain(sec):
    end = time.time() + sec
    ws.settimeout(0.3)
    while time.time() < end:
        try:
            ws.recv()
        except Exception:
            pass


def ev(expr):
    r = send("Runtime.evaluate", {"expression": expr, "returnByValue": True})
    return r.get("result", {}).get("value")


def shot(name):
    r = send("Page.captureScreenshot", {"format": "png"})
    open(os.path.join(OUT, name), "wb").write(base64.b64decode(r["data"]))
    return os.path.getsize(os.path.join(OUT, name))


send("Page.enable")
send("Runtime.enable")
send("Network.enable")
send("Network.setCacheDisabled", {"cacheDisabled": True})
send("Emulation.setDeviceMetricsOverride", {"width": 1280, "height": 1100, "deviceScaleFactor": 1, "mobile": False})
out = []
send("Page.navigate", {"url": "https://tmpgpbxb.github.io/gpbxb/#partner"})
drain(4)
ev("document.getElementById('partner').scrollIntoView({block:'start'})")
states = []
for k in range(15):
    drain(2)
    st = ev("Array.from(document.querySelectorAll('#partner img')).map(i=>[i.complete,i.naturalWidth])")
    states.append(str(st))
    if st and all(x[0] for x in st):
        break
out.append("states: " + " | ".join(states))
out.append("final: " + str(ev("Array.from(document.querySelectorAll('#partner img')).map(i=>[i.currentSrc,i.complete,i.naturalWidth])")))
out.append("shot: " + str(shot("partner_gpbxb5.png")))
io.open(os.path.join(OUT, "cdp_poll.txt"), "w", encoding="utf-8").write("\n".join(out))
print("done")
