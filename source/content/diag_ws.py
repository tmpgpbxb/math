import subprocess, time, json, urllib.request, websocket, os
CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"
UD = r"C:\goupibxb\mathapp\content\chrome-prof6"
PORT = 9230
p = subprocess.Popen([CHROME,"--headless=new","--disable-gpu","--no-sandbox","--hide-scrollbars","--remote-debugging-port=%d"%PORT,"--window-size=1280,1100","--user-data-dir="+UD,"about:blank"], stdout=subprocess.PIPE, stderr=subprocess.PIPE)
for i in range(25):
    time.sleep(1)
    try:
        tabs = json.load(urllib.request.urlopen("http://127.0.0.1:%d/json"%PORT))
        print("tabs ok at", i+1, len(tabs))
        break
    except Exception as e:
        print("wait", i+1, type(e).__name__)
ws = websocket.create_connection([t for t in tabs if t.get("type")=="page"][0]["webSocketDebuggerUrl"], timeout=30)
ws.send(json.dumps({"id":1,"method":"Browser.getVersion"}))
print("resp:", ws.recv()[:120])
ws.close()
