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
PORT = 9233
UD = os.path.join(OUT, "chrome-prof10")
subprocess.Popen([CHROME, "--headless=new", "--disable-gpu", "--no-sandbox", "--hide-scrollbars",
                  "--remote-debugging-port=%d" % PORT, "--window-size=1200,900",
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


def shot(name):
    r = send("Page.captureScreenshot", {"format": "png"})
    open(os.path.join(OUT, name), "wb").write(base64.b64decode(r["data"]))
    return os.path.getsize(os.path.join(OUT, name))


send("Page.enable")
send("Runtime.enable")
send("Log.enable")
send("Network.enable")
send("Network.setCacheDisabled", {"cacheDisabled": True})
send("Emulation.setDeviceMetricsOverride", {"width": 1200, "height": 900, "deviceScaleFactor": 1, "mobile": False})
send("Page.navigate", {"url": "https://tmpgpbxb.github.io/math/web/#board"})
drain(6)
out = []
out.append("theme btns: " + str(ev("Array.from(document.querySelectorAll('#boardActions button')).map(b=>b.id+':'+b.textContent.trim())")))
out.append("credit: " + str(ev("(document.querySelector('.partner-credit')||{}).textContent.replace(/\\s+/g,' ').trim()")))
out.append("credit img: " + str(ev("(function(){const i=document.querySelector('.partner-credit img');return i?[i.getAttribute('src'),i.naturalWidth]:null})()")))
out.append("canvas: " + str(ev("(function(){const c=document.getElementById('boardCanvas');const b=c.getBoundingClientRect();return [Math.round(b.width),Math.round(b.height)]})()")))
ev("document.getElementById('bTheme').click()")
drain(1)
out.append("theme after: " + str(ev("document.getElementById('bTheme').textContent.trim()")))
r = ev("(function(){const c=document.getElementById('boardCanvas');const b=c.getBoundingClientRect();return [b.left,b.top,b.width,b.height]})()")
out.append("rect: " + str(r))
ev("document.querySelector('.tool[data-mode=\"segment\"]').click()")
drain(0.5)
x0, y0, w, h = r
p1 = (x0 + w * 0.28, y0 + h * 0.36)
p2 = (x0 + w * 0.68, y0 + h * 0.62)
send("Input.dispatchMouseEvent", {"type": "mousePressed", "x": p1[0], "y": p1[1], "button": "left", "clickCount": 1, "buttons": 1})
for k in range(1, 8):
    t = k / 7.0
    send("Input.dispatchMouseEvent", {"type": "mouseMoved", "x": p1[0] + (p2[0] - p1[0]) * t, "y": p1[1] + (p2[1] - p1[1]) * t, "button": "left", "buttons": 1})
send("Input.dispatchMouseEvent", {"type": "mouseReleased", "x": p2[0], "y": p2[1], "button": "left", "clickCount": 1, "buttons": 0})
drain(1)
out.append("board green shot: " + str(shot("board_green.png")))
ev("document.getElementById('bTheme').click()")
drain(1)
out.append("theme off: " + str(ev("document.getElementById('bTheme').textContent.trim()")))
out.append("board blue shot: " + str(shot("board_blue.png")))
out.append("errors: " + str([e for e in events if e.get("method") in ("Runtime.exceptionThrown", "Log.entryAdded")])[:600])
io.open(os.path.join(OUT, "cdp_board.txt"), "w", encoding="utf-8").write("\n".join(out))
print("done")
