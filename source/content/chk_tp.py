import json, io
C = r"C:\goupibxb\mathapp\content"
t = json.load(io.open(C + r"\tocr\book_7a.json", encoding="utf-8"))["pages"]
print("p28 head:", t[28][:80].replace("\n", " "))
print("p41 head:", t[41][:80].replace("\n", " "))
print("p46 head:", t[46][:80].replace("\n", " "))
print("p79 head:", t[79][:80].replace("\n", " "))
