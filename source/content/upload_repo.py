# -*- coding: utf-8 -*-
"""Create/update a GitHub repo with files (Contents API) and enable GitHub Pages."""
import base64
import json
import sys
import urllib.error
import urllib.parse
import urllib.request

TOKEN = sys.argv[1]
REPO = sys.argv[2]
MESSAGE = sys.argv[3]
args = sys.argv[4:]
files = [tuple(a.split("=", 1)) for a in args if "=" in a]
desc = next((a for a in args if "=" not in a), "Website")

API = "https://api.github.com"
HEADERS = {
    "Authorization": "Bearer " + TOKEN,
    "Accept": "application/vnd.github+json",
    "User-Agent": "dsh-upload",
    "X-GitHub-Api-Version": "2022-11-28",
    "Content-Type": "application/json; charset=utf-8",
}


def call(method, url, payload=None, ok=(200, 201)):
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    req = urllib.request.Request(url, data=data, headers=HEADERS, method=method)
    try:
        with urllib.request.urlopen(req, timeout=300) as resp:
            body = resp.read().decode("utf-8")
            return json.loads(body) if body.strip() else {}
    except urllib.error.HTTPError as e:
        body = e.read().decode("utf-8", "ignore")
        if e.code in ok:
            return {}
        raise Exception("HTTP %d %s %s" % (e.code, method, url) + " :: " + body[:300])


# 1) ensure repo exists
try:
    call("GET", API + "/repos/" + REPO)
    print("repo exists:", REPO)
except Exception:
    print("creating repo", REPO)
    call("POST", API + "/user/repos", {
        "name": REPO.split("/")[1],
        "description": desc,
        "private": False,
        "has_pages": True,
        "auto_init": False,
    })

# 2) put files via Contents API
for local, path in files:
    raw = open(local, "rb").read()
    enc = base64.b64encode(raw).decode("ascii")
    url = API + "/repos/" + REPO + "/contents/" + urllib.parse.quote(path)
    sha = None
    try:
        cur = call("GET", url)
        if isinstance(cur, dict):
            sha = cur.get("sha")
    except Exception:
        pass
    payload = {"message": MESSAGE + " - " + path, "content": enc, "branch": "main"}
    if sha:
        payload["sha"] = sha
    res = call("PUT", url, payload)
    print("put", path, len(raw), "->", (res.get("commit") or {}).get("sha", "")[:7])

# 3) enable Pages
try:
    call("GET", API + "/repos/" + REPO + "/pages")
    print("pages already enabled")
except Exception:
    try:
        call("POST", API + "/repos/" + REPO + "/pages", {"source": {"branch": "main", "path": "/"}})
        print("pages enabled")
    except Exception as e:
        print("pages enable failed:", e)
