from PIL import Image
import numpy as np, os
src = r"E:\goupibxb\mathapp\android\res\drawable\logo.png"
im = Image.open(src).convert("RGB")
a = np.array(im).astype(np.float32)
bg = a[2, 2].copy()
# color-to-alpha based on distance from background; keep connectivity-ish via alpha ramp
diff = np.abs(a - bg).max(axis=2)
alpha = np.clip((diff - 10.0) / 26.0, 0.0, 1.0)
# decontaminate edge color (remove bg contribution)
out = np.zeros((a.shape[0], a.shape[1], 4), dtype=np.uint8)
al = alpha[..., None]
col = np.where(al > 0.001, (a - bg * (1 - al)) / np.maximum(al, 0.001), a)
out[..., :3] = np.clip(col, 0, 255).astype(np.uint8)
out[..., 3] = (alpha * 255).astype(np.uint8)
rgba = Image.fromarray(out, "RGBA")
# upscale 2x for crisp video use
rgba = rgba.resize((512, 512), Image.LANCZOS)
outp = r"E:\goupibxb\tools\lessons\g_icon.png"
rgba.save(outp)
# also app drawable (transparent) 256
rgba.resize((256, 256), Image.LANCZOS).save(r"E:\goupibxb\mathapp\android\res\drawable\g_logo.png")
# preview on green & white
for name, bgc in (("green", (184, 243, 151)), ("white", (249, 250, 245)), ("dark", (56, 106, 32))):
    can = Image.new("RGBA", (600, 300), bgc + (255,))
    g = rgba.resize((220, 220), Image.LANCZOS)
    can.alpha_composite(g, (40, 40))
    can.convert("RGB").save(r"E:\goupibxb\tools\lessons\g_preview_%s.jpg" % name)
print("g icon saved", os.path.getsize(outp))
