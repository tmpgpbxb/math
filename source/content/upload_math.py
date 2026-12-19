# -*- coding: utf-8 -*-
"""Upload files to gpbxbxh/math in one commit."""
import base64
import json
import sys
import urllib.request

TOKEN = sys.argv[1]
MESSAGE = sys.argv[2] if len(sys.argv) > 2 else "Update content"
FILES = [tuple(p.split("=", 1)) for p in sys.argv[3:]]
REPO = "goupiBXB/__unused__"
REPO = "tmpgpbxb/math"

API = "https://api.github.com/repos/" + REPO
HEADERS = {
    "Authorization": "Bearer " + TOKEN,
    "Accept": "application/vnd.github+json",
    "User-Agent": "dsh-math",
    "X-GitHub-Api-Version": "2022-11-28",
    "Content-Type": "application/json; charset=utf-8",
}


def call(method, url, payload=None):
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    req = urllib.request.Request(url, data=data, headers=HEADERS, method=method)
    with urllib.request.urlopen(req, timeout=300) as resp:
        body = resp.read().decode("utf-8")
        return json.loads(body) if body.strip() else {}


ref = call("GET", API + "/git/ref/heads/main")
head_sha = ref["object"]["sha"]
head = call("GET", API + "/git/commits/" + head_sha)
print("HEAD", head_sha[:7], head["message"].splitlines()[0])

entries = []
for local, target in FILES:
    with open(local, "rb") as fh:
        raw = fh.read()
    blob = call("POST", API + "/git/blobs", {
        "content": base64.b64encode(raw).decode("ascii"),
        "encoding": "base64",
    })
    print("blob", target, len(raw), "bytes ->", blob["sha"][:7])
    entries.append({"path": target, "mode": "100644", "type": "blob", "sha": blob["sha"]})

tree = call("POST", API + "/git/trees", {"base_tree": head["tree"]["sha"], "tree": entries})
commit = call("POST", API + "/git/commits", {
    "message": MESSAGE,
    "tree": tree["sha"],
    "parents": [head_sha],
})
print("commit", commit["sha"][:7], commit["html_url"])
call("PATCH", API + "/git/refs/heads/main", {"sha": commit["sha"], "force": False})
print("ref updated")
