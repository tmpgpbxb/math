import io
t = io.open(r"C:\goupibxb\mathapp\content\lvhuadai_text.txt", encoding="utf-8").read().split("\n")
for a, b in ((118, 150), (86, 106)):
    print("=== lines %d-%d ===" % (a, b))
    print("\n".join(t[a:b]))
