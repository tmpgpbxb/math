import json, io
C = r"C:\goupibxb\mathapp\content"
t = json.load(io.open(C + r"\tocr\book_7a.json", encoding="utf-8"))["pages"]
for i in (25,26,27,28,39,40,41,42,43,44,45):
    print("== tocr idx %d (printed %d?) ==" % (i, i+1))
    print(t[i][:160].replace("\n", " "))
