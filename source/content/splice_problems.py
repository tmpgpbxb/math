import io
p = r"C:\goupibxb\mathapp\content\make_problems_extra.py"
s = io.open(p, encoding="utf-8").read()
tail = io.open(r"C:\goupibxb\mathapp\content\problems_tail.py", encoding="utf-8").read()
tail = tail.replace('''existing = []
new_qs = []
existing_qs = set()
for q in data["questions"][:BASE_COUNT]:
    existing.append(q)
    existing_qs.add(q["q"])''', '''existing = list(data["questions"][:BASE_COUNT])
existing_qs = set(q["q"] for q in existing)
for q in new_qs:
    existing_qs.add(q["q"])''')
s = s.replace('existing = data["questions"]', 'existing = data["questions"][:84]')
i = s.index("# ---------------- auto-generated drills ----------------")
s = s[:i] + tail
io.open(p, "w", encoding="utf-8", newline="\n").write(s)
print("spliced")
