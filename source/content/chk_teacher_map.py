import io, json, os
C = r"C:\goupibxb\mathapp\content"
t = json.load(io.open(C + r"\tocr\book_7a.json", encoding="utf-8"))["pages"]
print("tocr 7a idx 27 (printed 13):", t[27][:100].replace("\n", " ").encode("unicode_escape").decode())
print("tocr 7a idx 28 (printed 14):", t[28][:100].replace("\n", " ").encode("unicode_escape").decode())
d = os.path.join(C, "teacher_pages", "7a")
print("7a teacher files:", sorted(os.listdir(d))[:40])
