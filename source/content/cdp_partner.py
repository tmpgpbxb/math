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
PORT = 9227
UD = os.path.join(OUT, "chrome-prof4")
subprocess.Popen([CHROME, "--headless=new", "--disable-gpu", "--no-sandbox", "--hide-scrollbars",
                  "--remote-debugging-port=%d" % PORT, "--window-size=1280,1000",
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
    r = send("Runtime.evaluate", {"expression": expr, "returnByValue": True, "awaitPromise": True})
    return r.get("result", {}).get("value")


def shot(name):
    r = send("Page.captureScreenshot", {"format": "png"})
    open(os.path.join(OUT, name), "wb").write(base64.b64decode(r["data"]))
    return os.path.getsize(os.path.join(OUT, name))


send("Page.enable")
send("Runtime.enable")
send("Network.enable")
send("Network.setCacheDisabled", {"cacheDisabled": True})
send("Emulation.setDeviceMetricsOverride", {"width": 1280, "height": 1000, "deviceScaleFactor": 1, "mobile": False})
out = []

# 1) gpbxb partner
send("Page.navigate", {"url": "https://tmpgpbxb.github.io/gpbxb/#partner"})
drain(4)
ev("document.getElementById('partner').scrollIntoView({block:'start'})")
drain(1)
out.append("gpbxb partner text: " + str(ev("document.getElementById('partner').innerText.slice(0,90).replace(/\\n/g,' ')")))
out.append("gpbxb shot: " + str(shot("partner_gpbxb.png")))

# 2) zhaosheng partner
send("Page.navigate", {"url": "https://tmpgpbxb.github.io/zhaosheng/#partner"})
drain(4)
ev("document.getElementById('partner').scrollIntoView({block:'start'})")
drain(1)
out.append("zs partner text: " + str(ev("document.getElementById('partner').innerText.slice(0,90).replace(/\\n/g,' ')")))
out.append("zs shot: " + str(shot("partner_zhaosheng.png")))

# 3) web board green theme
send("Page.navigate", {"url": "https://tmpgpbxb.github.io/math/web/#board"})
drain(5)
out.append("board credit: " + str(ev("(document.querySelector('.partner-credit')||{}).innerText")))
out.append("theme before: " + str(ev("(document.getElementById('bTheme')||{}).innerText")))
ev("document.getElementById('bTheme').click()")
drain(1)
out.append("theme after: " + str(ev("document.getElementById('bTheme').innerText")))
out.append("green flag: " + str(ev("(function(){try{return Board._green()}catch(e){return 'n/a'}})()")))
# draw a segment via CDP mouse events on canvas
r = ev("(function(){const c=document.getElementById('boardCanvas');const b=c.getBoundingClientRect();return [b.left,b.top,b.width,b.height]})()")
out.append("canvas rect: " + str(r))
x0, y0, w, h = r
p1 = (x0 + w * 0.28, y0 + h * 0.36)
p2 = (x0 + w * 0.68, y0 + h * 0.62)
send("Input.dispatchMouseEvent", {"type": "mousePressed", "x": p1[0], "y": p1[1], "button": "left", "clickCount": 1})
for k in range(1, 8):
    t = k / 7.0
    send("Input.dispatchMouseEvent", {"type": "mouseMoved", "x": p1[0] + (p2[0] - p1[0]) * t, "y": p1[1] + (p2[1] - p1[1]) * t, "button": "left"})
send("Input.dispatchMouseEvent", {"type": "mouseReleased", "x": p2[0], "y": p2[1], "button": "left", "clickCount": 1})
drain(1)
out.append("board shot: " + str(shot("partner_board_green.png")))
# toggle back off
ev("document.getElementById('bTheme').click()")
drain(1)
out.append("theme off: " + str(ev("document.getElementById('bTheme').innerText")))
out.append("board shot off: " + str(shot("partner_board_blue.png")))

io.open(os.path.join(OUT, "cdp_partner.txt"), "w", encoding="utf-8").write("\n".join(out))
print("done")
