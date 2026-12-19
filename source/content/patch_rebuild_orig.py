import io
p = r"C:\goupibxb\mathapp\content\rebuild_vision.py"
s = io.open(p, encoding="utf-8").read()
s = s.replace('OFFSETS = {"7a": 7, "7b": 4, "8a": 9, "8b": 6, "9a": 7, "9b": 4}',
              'OFFSETS = {"7a": 7, "7b": 4, "8a": 9, "8b": 6, "9a": 7, "9b": 4}\nORIG = os.path.join(C, "orig")')
s = s.replace('''def backup():
    bk = os.path.join(C, "pre_vision")
    os.makedirs(bk, exist_ok=True)
    for name in ("exercises.json", "answers.json"):
        src = os.path.join(D, name)
        if os.path.exists(src):
            shutil.copy2(src, os.path.join(bk, name))
    for sub in ("booktext", "bookchapters"):
        src = os.path.join(D, sub)
        dst = os.path.join(bk, sub)
        os.makedirs(dst, exist_ok=True)
        for f in os.listdir(src):
            if f.endswith(".json"):
                shutil.copy2(os.path.join(src, f), os.path.join(dst, f))''', '''def backup():
    bk = os.path.join(C, "pre_vision")
    os.makedirs(bk, exist_ok=True)
    for name in ("exercises.json", "answers.json"):
        src = os.path.join(ORIG, name)
        if os.path.exists(src):
            shutil.copy2(src, os.path.join(bk, name))
    for sub in ("booktext", "bookchapters"):
        src = os.path.join(ORIG, sub)
        dst = os.path.join(bk, sub)
        os.makedirs(dst, exist_ok=True)
        for f in os.listdir(src):
            if f.endswith(".json"):
                shutil.copy2(os.path.join(src, f), os.path.join(dst, f))''')
s = s.replace('old_bt = {k: json.load(io.open(os.path.join(D, "booktext", k + ".json"), encoding="utf-8")) for k in KEYS}',
              'old_bt = {k: json.load(io.open(os.path.join(ORIG, "booktext", k + ".json"), encoding="utf-8")) for k in KEYS}')
s = s.replace('old = json.load(io.open(os.path.join(D, "exercises.json"), encoding="utf-8"))', 'old = json.load(io.open(os.path.join(ORIG, "exercises.json"), encoding="utf-8"))')
s = s.replace('old = json.load(io.open(os.path.join(D, "bookchapters", k + ".json"), encoding="utf-8"))', 'old = json.load(io.open(os.path.join(ORIG, "bookchapters", k + ".json"), encoding="utf-8"))')
s = s.replace('old = json.load(io.open(os.path.join(D, "answers.json"), encoding="utf-8"))', 'old = json.load(io.open(os.path.join(ORIG, "answers.json"), encoding="utf-8"))')
io.open(p, "w", encoding="utf-8", newline="\n").write(s)
print("patched; ORIG refs:", s.count("ORIG"))
