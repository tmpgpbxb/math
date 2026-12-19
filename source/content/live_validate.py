import json, urllib.request, io
def get(u):
    return json.loads(urllib.request.urlopen(u, timeout=60).read().decode("utf-8"))
a = get("https://tmpgpbxb.github.io/math/data/answers.json")
tot = sum(len(b["sections"]) for b in a["books"])
b9 = [b for b in a["books"] if b["key"]=="9b"][0]
print("answers total", tot, "9b sections", len(b9["sections"]))
s = a["books"][0]["sections"][0]
print("7a 1.1:", s["section"].encode("unicode_escape").decode(), "T", s["teacherPage"], "sp", s.get("studentPage"), "text head:", s["text"][:40].encode("unicode_escape").decode())
e = get("https://tmpgpbxb.github.io/math/data/exercises.json")
b7b = [b for b in e["books"] if b["key"]=="7b"][0]
print("7b ex first:", [(x["page"], x.get("img"), x.get("section")) for x in b7b["exercises"][:4]])
bt = get("https://tmpgpbxb.github.io/math/data/booktext/9b.json")
print("9b offset", bt.get("offset"), "p21 head:", bt["pages"][20][:60].encode("unicode_escape").decode())
