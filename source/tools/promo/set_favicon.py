import io, os, re, shutil
from PIL import Image

SRC = r"E:\goupibxb\mathapp\android\res\drawable\logo.png"
im = Image.open(SRC).convert("RGBA")
targets = [
    (r"E:\goupibxb\mathapp\site", "favicon.png"),
    (r"E:\goupibxb\mathapp\site\web", "favicon.png"),
    (r"E:\goupibxb\gpbxb\assets", "favicon.png"),
    (r"E:\goupibxb\zhaosheng-main\assets", "favicon.png"),
]
for d, name in targets:
    im.save(os.path.join(d, name))
    im.resize((32, 32), Image.LANCZOS).save(os.path.join(d, "favicon-32.png"))
    im.resize((180, 180), Image.LANCZOS).save(os.path.join(d, "apple-touch-icon.png"))
print("icons copied")

def patch(path, prefix):
    s = io.open(path, encoding="utf-8").read()
    # remove existing favicon links (inline svg or other)
    s2 = re.sub(r'\s*<link[^>]+rel="(?:icon|shortcut icon|apple-touch-icon)"[^>]*>', '', s)
    links = ('\n  <link rel="icon" type="image/png" href="%sfavicon.png">'
             '\n  <link rel="icon" type="image/png" sizes="32x32" href="%sfavicon-32.png">'
             '\n  <link rel="apple-touch-icon" href="%sapple-touch-icon.png">') % (prefix, prefix, prefix)
    if "</head>" in s2:
        s2 = s2.replace("</head>", links + "\n</head>", 1)
    io.open(path, "w", encoding="utf-8", newline="\n").write(s2)
    print("patched", path)

patch(r"E:\goupibxb\gpbxb\index.html", "assets/")
patch(r"E:\goupibxb\zhaosheng-main\index.html", "assets/")
patch(r"E:\goupibxb\mathapp\site\web\index.html", "")
patch(r"E:\goupibxb\mathapp\site\index.html", "")
