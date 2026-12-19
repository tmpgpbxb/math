import io, glob
for f in glob.glob(r"C:\goupibxb\mathapp\android\src\com\gpbxbxh\math\*.java"):
    s = io.open(f, encoding="utf-8").read()
    cnt = s.count("\\\\n")
    if cnt:
        print(f.split("\\")[-1], "literal \\\\n count:", cnt)
