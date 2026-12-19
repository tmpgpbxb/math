import re, io, html
h = io.open(r"C:\goupibxb\mathapp\content\lvhuadai.html", encoding="utf-8", errors="ignore").read()
t = re.sub(r"<script.*?</script>", " ", h, flags=re.S)
t = re.sub(r"<style.*?</style>", " ", t, flags=re.S)
t = re.sub(r"<[^>]+>", "\n", t)
t = html.unescape(t)
lines = [re.sub(r"\s+", " ", x).strip() for x in t.split("\n")]
lines = [x for x in lines if x]
out = "\n".join(lines)
io.open(r"C:\goupibxb\mathapp\content\lvhuadai_text.txt", "w", encoding="utf-8").write(out)
print("chars", len(out), "lines", len(lines))
