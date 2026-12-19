import io
files = [
    r"C:\goupibxb\mathapp\site\index.html",
    r"C:\goupibxb\mathapp\site\web\index.html",
    r"C:\goupibxb\gpbxb\index.html",
    r"C:\goupibxb\zhaosheng-main\index.html",
    r"C:\goupibxb\mathapp\android\src\com\gpbxbxh\math\MainActivity.java",
]
for p in files:
    s = io.open(p, encoding="utf-8").read()
    n = s.count("gpbxbxh.github.io")
    if n:
        s = s.replace("gpbxbxh.github.io", "tmpgpbxb.github.io")
        io.open(p, "w", encoding="utf-8", newline="\n").write(s)
        print(p.split("\\")[-1], "replaced", n)
    else:
        print(p.split("\\")[-1], "no change")
# uploader repo
p = r"C:\goupibxb\mathapp\content\upload_math.py"
s = io.open(p, encoding="utf-8").read()
s = s.replace('REPO = "gpbxbxh/math"', 'REPO = "tmpgpbxb/math"')
io.open(p, "w", encoding="utf-8", newline="\n").write(s)
print("uploader -> tmpgpbxb/math")
