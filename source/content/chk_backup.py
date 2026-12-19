import json, io, os
C = r"C:\goupibxb\mathapp\content"
d = json.load(io.open(os.path.join(C, "pre_vision", "exercises.json"), encoding="utf-8"))
b = [x for x in d["books"] if x["key"] == "7b"][0]
print("backup 7b first pages:", [(e["page"], e.get("section")) for e in b["exercises"][:6]])
print("backup has img field:", "img" in b["exercises"][0])
a = json.load(io.open(os.path.join(C, "pre_vision", "answers.json"), encoding="utf-8"))
s = a["books"][0]["sections"][0]
print("backup ans 7a_00:", s["section"].encode("unicode_escape").decode(), s["teacherPage"], s.get("studentPage"))
