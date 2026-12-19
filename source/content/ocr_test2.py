import sys, os, io, json, urllib.parse, urllib.request, time
sys.path.insert(0, r"C:\goupibxb\mathapp\content")
import tbook_download as td
from PIL import Image
key = "7b"
folder = td.MAP[key]["folder"]
page = 45
rel = "%s/%03d.jpg" % (folder, page)
url = td.sign(rel)
raw = urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"}), timeout=60).read()
io.open(r"C:\goupibxb\mathapp\content\t45.jpg", "wb").write(raw)
im = Image.open(r"C:\goupibxb\mathapp\content\t45.jpg")
print("size", im.size)
for sc in (1.0, 1.5, 2.0, 2.5):
    out = r"C:\goupibxb\mathapp\content\t45_%s.png" % sc
    if sc == 1.0:
        im.save(out)
    else:
        im.resize((int(im.width*sc), int(im.height*sc)), Image.LANCZOS).save(out)
print("saved variants")
