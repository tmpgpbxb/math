# -*- coding: utf-8 -*-
"""Drive headless Chrome via CDP to test the live web app (mobile viewport)."""
import base64
import io
import json
import os
import subprocess
import time
import urllib.request

import websocket

CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"
UD = r"C:\goupibxb\mathapp\content\chrome-profile"
OUT = r"C:\goupibxb\mathapp\content"
URL = "https://tmpgpbxb.github.io/math/web/"
PORT = 9223

subprocess.Popen([CHROME, "--headless=new", "--disable-gpu", "--no-sandbox", "--hide-scrollbars",
                  "--remote-debugging-port=%d" % PORT, "--window-size=390,844",
                  "--user-data-dir=" + UD, "about:blank"],
                 stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
time.sleep(3)
tabs = json.load(urllib.request.urlopen("http://127.0.0.1:%d/json" % PORT))
page = [t for t in tabs if t.get("type") == "page"][0]
ws = websocket.create_connection(page["webSocketDebuggerUrl"], timeout=90)
mid = [0]
events = []


def send(method, params=None, wait=True):
    mid[0] += 1
    i = mid[0]
    ws.send(json.dumps({"id": i, "method": method, "params": params or {}}))
    if not wait:
        return None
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
    data = base64.b64decode(r["data"])
    p = os.path.join(OUT, name)
    open(p, "wb").write(data)
    return len(data)


log = []
def L(m):
    log.append(str(m))
    io.open(os.path.join(OUT, "cdp_log.txt"), "w", encoding="utf-8").write("`n".join(log))
send("Page.enable")
send("Runtime.enable")
send("Log.enable")
send("Network.enable")
send("Network.setCacheDisabled", {"cacheDisabled": True})
send("Emulation.setDeviceMetricsOverride", {"width": 390, "height": 844, "deviceScaleFactor": 2, "mobile": True})
send("Page.navigate", {"url": URL})
drain(6)
L("URL: " + str(ev("location.href")))
L("title: " + str(ev("document.title")))
L("active view: " + str(ev("(document.querySelector('.view.active')||{}).id")))
L("errors so far: " + str([e for e in events if e.get("method") in ("Runtime.exceptionThrown", "Log.entryAdded")])[:1500])
L("shot home: " + str(shot("cdp_home.png")))

# click board tab
ev("document.querySelector('.tab[data-view=\"board\"]').click()")
drain(1.5)
L("active after board click: " + str(ev("(document.querySelector('.view.active')||{}).id")))
L("board canvas: " + str(ev("(()=>{const c=document.getElementById('boardCanvas');return c?[c.width,c.height,c.clientWidth,c.clientHeight]:null})()")))
# select segment tool and drag
ev("document.querySelector('.tool[data-mode=\"segment\"]').click()")
drain(0.3)
send("Input.dispatchMouseEvent", {"type": "mousePressed", "x": 100, "y": 340, "button": "left", "clickCount": 1, "buttons": 1})
send("Input.dispatchMouseEvent", {"type": "mouseMoved", "x": 160, "y": 400, "button": "left", "buttons": 1})
send("Input.dispatchMouseEvent", {"type": "mouseMoved", "x": 240, "y": 460, "button": "left", "buttons": 1})
send("Input.dispatchMouseEvent", {"type": "mouseReleased", "x": 240, "y": 460, "button": "left", "clickCount": 1, "buttons": 0})
drain(0.8)
L("shot board: " + str(shot("cdp_board.png")))

# practice
ev("document.querySelector('.tab[data-view=\"practice\"]').click()")
drain(3)
L("active practice: " + str(ev("(document.querySelector('.view.active')||{}).id")))
L("opts: " + str(ev("document.querySelectorAll('#qOpts .opt').length")))
L("progress: " + str(ev("document.getElementById('practiceProgress').textContent")))
ev("document.querySelector('#qOpts .opt').click()")
drain(0.6)
L("explain: " + str(ev("(document.getElementById('qExplain')||{}).textContent")))
L("shot practice: " + str(shot("cdp_practice.png")))

# video
ev("document.querySelector('.tab[data-view=\"video\"]').click()")
drain(2.5)
L("video cards: " + str(ev("document.querySelectorAll('#videoList .video-row').length")))
ev("document.querySelector('#videoList .video-row').click()")
drain(1.5)
L("video player html: " + str(ev("(document.getElementById('videoPlayer')||{}).textContent"))[:120])
L("shot video: " + str(shot("cdp_video.png")))

# books
ev("document.querySelector('.tab[data-view=\"books\"]').click()")
drain(2.5)
L("book cards: " + str(ev("document.querySelectorAll('#bookList .card').length")))
L("shot books: " + str(shot("cdp_books.png")))

# knowledge
ev("document.querySelector('.tab[data-view=\"knowledge\"]').click()")
drain(5)
L("knowledge cards: " + str(ev("document.querySelectorAll('#knowledgeList .card').length")))
L("shot knowledge: " + str(shot("cdp_knowledge.png")))

# exercises
ev("document.querySelector('.tab[data-view=\"exercises\"]').click()")
drain(8)
L("exercise cards: " + str(ev("document.querySelectorAll('#exerciseList .card').length")))
L("exercise cards: " + str(ev("document.querySelectorAll('#exerciseList .card').length")))
L("tabs visible: " + str(ev("Array.from(document.querySelectorAll('.tab')).filter(t=>{const r=t.getBoundingClientRect();return r.width>0 && r.right<=innerWidth+1 && r.top<200}).length")))
L("shot exercises: " + str(shot("cdp_exercises.png")))

L("=== errors ===")
for e in events:
    if e.get("method") == "Runtime.exceptionThrown":
        d = e["params"]["exceptionDetails"]
        L("EXC: " + str(d.get("text")) + " " + str(d.get("exception", {}).get("description", ""))[:300])
    elif e.get("method") == "Log.entryAdded":
        ent = e["params"]["entry"]
        if ent.get("level") in ("error",):
            L("LOG: " + str(ent.get("text"))[:300] + " " + str(ent.get("url", ""))[:100])
    elif e.get("method") == "Runtime.consoleAPICalled":
        if e["params"].get("type") == "error":
            L("CONSOLE: " + str(e["params"].get("args"))[:300])

io.open(os.path.join(OUT, "cdp_log.txt"), "w", encoding="utf-8").write("\n".join(log))
print("done")
