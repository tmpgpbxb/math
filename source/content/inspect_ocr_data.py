import json, io, os
D = r"C:\goupibxb\mathapp\site\data"
def peek(o, depth=0, maxdepth=3):
    pad = "  " * depth
    if isinstance(o, dict):
        for k, v in list(o.items())[:8]:
            t = type(v).__name__
            n = len(v) if isinstance(v, (list, dict, str)) else ""
            print(pad + "%s: %s %s" % (k, t, n))
            if depth < maxdepth and isinstance(v, (dict, list)):
                peek(v, depth+1, maxdepth)
    elif isinstance(o, list) and o:
        print(pad + "[0]: " + type(o[0]).__name__)
        if depth < maxdepth:
            peek(o[0], depth+1, maxdepth)

ex = json.load(io.open(os.path.join(D, "exercises.json"), encoding="utf-8"))
print("== exercises =="); peek(ex)
ans = json.load(io.open(os.path.join(D, "answers.json"), encoding="utf-8"))
print("== answers =="); peek(ans)
bt = json.load(io.open(os.path.join(D, "booktext", "7b.json"), encoding="utf-8"))
print("== booktext 7b =="); peek(bt)
