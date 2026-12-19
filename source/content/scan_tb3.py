import re, io
h = io.open(r"C:\goupibxb\mathapp\content\tb.html", encoding="utf-8", errors="ignore").read()
i = h.find(".pdf")
io.open(r"C:\goupibxb\mathapp\content\scan_snip.txt","w",encoding="utf-8").write(h[max(0,i-600):i+300])
print("written")
