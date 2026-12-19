from PIL import Image, ImageDraw
import os
src = r"C:\goupibxb\mathapp\content\logo.png"
base = r"C:\goupibxb\mathapp\android\res"
im = Image.open(src).convert("RGBA")
w, h = im.size
# square crop
s = min(w, h)
im = im.crop(((w - s)//2, (h - s)//2, (w - s)//2 + s, (h - s)//2 + s))
sizes = {"mipmap-mdpi":48, "mipmap-hdpi":72, "mipmap-xhdpi":96, "mipmap-xxhdpi":144}
for folder, px in sizes.items():
    d = os.path.join(base, folder)
    os.makedirs(d, exist_ok=True)
    small = im.resize((px, px), Image.LANCZOS)
    # rounded corners
    mask = Image.new("L", (px, px), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, px-1, px-1), radius=int(px*0.22), fill=255)
    out = Image.new("RGBA", (px, px), (0,0,0,0))
    out.paste(small, (0,0), mask)
    out.save(os.path.join(d, "ic_launcher.png"))
    print(folder, px)
im.resize((256,256), Image.LANCZOS).save(os.path.join(base, "drawable", "logo.png"))
print("logo.png saved")
