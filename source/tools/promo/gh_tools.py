# -*- coding: utf-8 -*-
"""Minimal GitHub API helpers for pushing site files and rebuilding repo roots."""
import base64
import json
import os
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

API = "https://api.github.com"


class GH:
    def __init__(self, token):
        self.token = token

    def req(self, method, path, payload=None, raw=False, timeout=300):
        url = path if path.startswith("http") else API + path
        data = None
        headers = {"Authorization": "Bearer " + self.token, "User-Agent": "gpbxb-tool",
                   "Accept": "application/vnd.github+json", "X-GitHub-Api-Version": "2022-11-28"}
        if payload is not None:
            data = json.dumps(payload).encode("utf-8")
            headers["Content-Type"] = "application/json; charset=utf-8"
        for attempt in range(4):
            try:
                r = urllib.request.Request(url, data=data, headers=headers, method=method)
                body = urllib.request.urlopen(r, timeout=timeout).read()
                return body if raw else (json.loads(body.decode("utf-8")) if body else None)
            except urllib.error.HTTPError as e:
                msg = e.read().decode("utf-8", "replace")
                if e.code in (429, 500, 502, 503, 504):
                    time.sleep(3 * (attempt + 1))
                    continue
                raise RuntimeError("%s %s -> %d %s" % (method, path, e.code, msg[:300]))
            except Exception as e:
                if attempt < 3:
                    time.sleep(2 * (attempt + 1))
                    continue
                raise

    def put(self, repo, path, local, message, branch="main"):
        data = open(local, "rb").read()
        payload = {"message": message, "content": base64.b64encode(data).decode(),
                   "branch": branch}
        # try to fetch existing sha
        try:
            cur = self.req("GET", "/repos/%s/contents/%s?ref=%s" % (repo, urllib.parse.quote(path), branch))
            if isinstance(cur, dict) and cur.get("sha"):
                payload["sha"] = cur["sha"]
        except Exception:
            pass
        res = self.req("PUT", "/repos/%s/contents/%s" % (repo, urllib.parse.quote(path)), payload)
        return res.get("commit", {}).get("sha", "?") if res else "?"

    def delete(self, repo, path, message, branch="main"):
        cur = self.req("GET", "/repos/%s/contents/%s?ref=%s" % (repo, urllib.parse.quote(path), branch))
        sha = cur.get("sha") if isinstance(cur, dict) else None
        if not sha:
            return None
        res = self.req("DELETE", "/repos/%s/contents/%s" % (repo, urllib.parse.quote(path)),
                       {"message": message, "sha": sha, "branch": branch})
        return res.get("commit", {}).get("sha", "?") if res else "?"

    def tree(self, repo, ref="main"):
        c = self.req("GET", "/repos/%s/git/ref/heads/%s" % (repo, ref))
        sha = c["object"]["sha"]
        t = self.req("GET", "/repos/%s/git/trees/%s?recursive=1" % (repo, sha))
        return sha, t.get("tree", []), t.get("truncated", False)

    def blob(self, repo, sha):
        r = self.req("GET", "/repos/%s/git/blobs/%s" % (repo, sha))
        return base64.b64decode(r["content"])
