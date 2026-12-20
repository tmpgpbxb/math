# -*- coding: utf-8 -*-
"""Small 1920x1080 promo renderer: PIL scenes -> rawvideo -> ffmpeg (h264_mf) + TTS + BGM.
No PowerPoint, no third-party media. All assets/scripts live on E:.
"""
import json
import math
import os
import subprocess
import wave

import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter

W, H, FPS = 1920, 1080, 60
FFMPEG = r"C:\Users\gj\AppData\Local\JianyingPro\Apps\11.5.0.14471\ffmpeg.exe"
TTS_PS1 = r"C:\goupibxb\tools\promo\tts_promo_clear.ps1"
FONT_B = r"C:\Windows\Fonts\msyhbd.ttc"
FONT_R = r"C:\Windows\Fonts\msyh.ttc"

# Material 3-ish palette
BG0 = (247, 249, 255)
BG1 = (232, 240, 253)
INK = (24, 28, 35)
MUTED = (72, 80, 94)
PRIMARY = (0, 95, 184)
PRIMARY_DARK = (0, 60, 122)
P_CONTAINER = (216, 232, 255)
ON_PCONTAINER = (0, 38, 76)
GREEN = (27, 107, 58)
GREEN_C = (208, 240, 216)
AMBER = (255, 179, 0)
AMBER_C = (255, 236, 179)
WHITE = (255, 255, 255)
SURF = (255, 255, 255)
OUTLINE = (196, 203, 216)
DARK = (11, 28, 51)

_fonts = {}


def font(size, bold=False):
    key = (int(size), bold)
    if key not in _fonts:
        _fonts[key] = ImageFont.truetype(FONT_B if bold else FONT_R, int(size))
    return _fonts[key]


def ease(p):
    p = max(0.0, min(1.0, p))
    return 1 - (1 - p) ** 3


def clamp(v, a, b):
    return max(a, min(b, v))


def text(d, xy, s, size, fill=INK, bold=False, anchor="la", spacing=8):
    d.multiline_text(xy, s, font=font(size, bold), fill=fill, anchor=anchor, spacing=spacing)


def wrap_cn(s, size, bold, maxw):
    f = font(size, bold)
    lines = []
    for para in s.split("\n"):
        cur = ""
        for ch in para:
            if f.getlength(cur + ch) <= maxw:
                cur += ch
            else:
                lines.append(cur)
                cur = ch
        lines.append(cur)
    return "\n".join(lines)


def rrect(d, box, r, fill, outline=None, width=0):
    d.rounded_rectangle(box, radius=r, fill=fill, outline=outline, width=width)


_SHADOW_LAYERS = None


def shadow(img, box, r, blur=18, alpha=50, dy=12):
    """Cheap layered soft shadow (no full-canvas blur)."""
    d = ImageDraw.Draw(img, "RGBA")
    x0, y0, x1, y1 = box
    for i, (grow, a) in enumerate(((10, int(alpha * 0.22)), (5, int(alpha * 0.34)), (0, int(alpha * 0.62)))):
        d.rounded_rectangle((x0 - grow, y0 + dy - grow, x1 + grow, y1 + dy + grow), radius=r + grow, fill=(10, 30, 60, a))


def cover_image(path, w, h):
    im = Image.open(path).convert("RGB")
    iw, ih = im.size
    sc = max(w / iw, h / ih)
    nw, nh = int(iw * sc + 0.5), int(ih * sc + 0.5)
    im = im.resize((nw, nh), Image.LANCZOS)
    l, t = (nw - w) // 2, (nh - h) // 2
    return im.crop((l, t, l + w, t + h))


def rounded(path_or_im, w, h, r, radius_mask=True):
    if isinstance(path_or_im, str):
        im = cover_image(path_or_im, w, h)
    else:
        im = path_or_im.convert("RGB").resize((w, h), Image.LANCZOS)
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, w, h), radius=r, fill=255)
    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    out.paste(im, (0, 0), mask)
    return out


_BG_CACHE = {}


def _bg_base():
    if "base" in _BG_CACHE:
        return _BG_CACHE["base"]
    img = Image.new("RGBA", (W, H), BG0 + (255,))
    d = ImageDraw.Draw(img, "RGBA")
    for y in range(0, H, 4):
        p = y / H
        col = tuple(int(BG0[i] + (BG1[i] - BG0[i]) * p) for i in range(3))
        d.rectangle((0, y, W, y + 4), fill=col + (255,))
    for gx in range(60, W, 72):
        for gy in range(60, H, 72):
            d.ellipse((gx, gy, gx + 3, gy + 3), fill=(0, 60, 130, 34))
    _BG_CACHE["base"] = img
    return img


_BG_LAST = {"k": None, "img": None}


def background(t, theme="math"):
    """Animated M3 background (cached gradient/dots + moving blobs, re-rendered at 2 fps)."""
    key = int(t * 2)
    if _BG_LAST["k"] == key and _BG_LAST["img"] is not None:
        return _BG_LAST["img"].copy()
    img = _bg_base().copy()
    d = ImageDraw.Draw(img, "RGBA")
    # soft moving blobs
    blobs = [
        (0.18, 0.12, 520, 0.55, 0.8, (0, 95, 184)),
        (0.88, 0.22, 460, 0.40, 1.1, (46, 125, 80)),
        (0.72, 0.88, 560, 0.45, 0.9, (0, 95, 184)),
        (0.10, 0.85, 420, 0.35, 1.2, (255, 179, 0)),
    ]
    for (fx, fy, rad, alpha, sp, col) in blobs:
        cx = int(W * fx + math.sin(t * sp * 0.8) * 46)
        cy = int(H * fy + math.cos(t * sp * 0.7) * 34)
        layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        ld = ImageDraw.Draw(layer)
        for k in range(7):
            rr = int(rad * (1 - k * 0.11))
            a = int(255 * alpha * (0.040 + k * 0.013))
            ld.ellipse((cx - rr, cy - rr, cx + rr, cy + rr), fill=col + (a,))
        img = Image.alpha_composite(img, layer)
    _BG_LAST["k"] = key
    _BG_LAST["img"] = img
    return img.copy()


def brand_chip(d, kicker, x=100, y=74):
    w = int(font(28, True).getlength(kicker)) + 78
    rrect(d, (x, y, x + w, y + 58), 29, WHITE + (235,), outline=OUTLINE + (255,), width=2)
    d.ellipse((x + 20, y + 18, x + 42, y + 40), fill=PRIMARY)
    text(d, (x + 54, y + 13), kicker, 28, PRIMARY_DARK, True)


def progress(d, lt, dur, total, idx, n, label=""):
    # bottom progress bar + scene dots
    x0, x1, y = 100, W - 100, H - 54
    rrect(d, (x0, y, x1, y + 8), 4, (0, 60, 130, 36))
    p = clamp(lt / dur, 0, 1)
    w = int((x1 - x0) * p)
    if w > 8:
        rrect(d, (x0, y, x0 + w, y + 8), 4, PRIMARY)
    for i in range(n):
        cx = x0 + 16 + i * 26
        col = PRIMARY if i == idx else (0, 60, 130, 60)
        d.ellipse((cx - 5, y - 26, cx + 5, y - 16), fill=col)
    if label:
        text(d, (x1, y - 44), label, 22, MUTED, False, "ra")


def fade(img, a, toward=BG0):
    if a >= 0.999:
        return img
    base = Image.new("RGBA", img.size, toward + (255,))
    return Image.blend(base, img, max(0.0, a))


# ---------------- generic scene renderers ----------------
def hero(img, d, lt, dur, c, idx=0, n=0, total=0):
    e = ease(clamp(lt / 0.7, 0, 1))
    bg = background(lt, c.get("theme", "math"))
    img.paste(bg, (0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    brand_chip(d, c.get("brand", "狗屁数学"))
    cx = 100
    # icon
    icon = c.get("icon")
    if icon and os.path.exists(icon):
        ic = rounded(icon, 104, 104, 28)
        img.alpha_composite(ic, (cx, 230))
    ty = 370 if icon else 300
    text(d, (cx, ty), c["title"], 132, INK, True)
    y = ty + 176
    for line in c.get("subs", []):
        text(d, (cx, y), line, 42, MUTED, False)
        y += 66
    # side card(s)
    img_path = c.get("image")
    if img_path and os.path.exists(img_path):
        x0, y0, w, h = c.get("img_box", (1170, 200, 620, 680))
        sh = int(46 * e)
        shadow(img, (x0 + sh, y0, x0 + w + sh, y0 + h), 44, 26, 70, 22)
        im = rounded(img_path, w, h, 44)
        img.alpha_composite(im, (x0 + sh, y0))
    # chips
    y = c.get("chips_y", 760)
    x = cx
    for label in c.get("chips", []):
        w = int(font(30, True).getlength(label)) + 56
        rrect(d, (x, y, x + w, y + 62), 31, P_CONTAINER, outline=(160, 196, 240, 255), width=2)
        text(d, (x + 28, y + 14), label, 30, ON_PCONTAINER, True)
        x += w + 18
    progress(d, lt, dur, 0, 0, 0, c.get("label", ""))


def bullets(img, d, lt, dur, c, idx=0, n=0, total=0):
    bg = background(lt, c.get("theme", "math"))
    img.paste(bg, (0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    brand_chip(d, c.get("brand", "狗屁数学"))
    text(d, (100, 176), c["title"], 82, INK, True)
    if c.get("sub"):
        text(d, (102, 286), c["sub"], 34, MUTED, False)
    items = c.get("items", [])
    y = 390
    for i, it in enumerate(items):
        a = ease(clamp((lt - 0.18 - i * 0.16) / 0.5, 0, 1))
        if a <= 0:
            continue
        dx = int((1 - a) * 70)
        sh = 0
        box = (104 + dx, y, 104 + dx + 1080, y + 132)
        shadow(img, box, 32, 18, 40, 10)
        rrect(d, box, 32, WHITE + (255,), outline=OUTLINE + (200,), width=2)
        col = it.get("color", PRIMARY)
        rrect(d, (box[0] + 26, y + 26, box[0] + 110, y + 110), 24, it.get("bg", P_CONTAINER))
        text(d, (box[0] + 68, y + 68), it.get("num", str(i + 1)), 40, col, True, "mm")
        text(d, (box[0] + 140, y + 26), it["t"], 42, INK, True)
        text(d, (box[0] + 140, y + 86), it.get("d", ""), 28, MUTED, False)
        y += 152
    img_path = c.get("image")
    if img_path and os.path.exists(img_path):
        x0, y0, w, h = c.get("img_box", (1260, 250, 520, 660))
        a = ease(clamp((lt - 0.3) / 0.7, 0, 1))
        sh = int(40 * a)
        shadow(img, (x0 + sh, y0, x0 + w + sh, y0 + h), 40, 26, 70, 22)
        img.alpha_composite(rounded(img_path, w, h, 40), (x0 + sh, y0))
    progress(d, lt, dur, total, idx, n, c.get("label", ""))


def cards(img, d, lt, dur, c, idx=0, n=0, total=0):
    bg = background(lt, c.get("theme", "math"))
    img.paste(bg, (0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    brand_chip(d, c.get("brand", "狗屁数学"))
    text(d, (100, 170), c["title"], 78, INK, True)
    if c.get("sub"):
        text(d, (102, 276), c["sub"], 34, MUTED, False)
    items = c.get("items", [])
    cols = c.get("cols", 3)
    gap = 34
    x0, y0 = 100, 372
    cw = (W - 200 - gap * (cols - 1)) // cols
    chh = c.get("card_h", 300)
    for i, it in enumerate(items):
        a = ease(clamp((lt - 0.15 - i * 0.12) / 0.5, 0, 1))
        if a <= 0:
            continue
        r, col = divmod(i, cols)
        x = x0 + col * (cw + gap)
        y = y0 + r * (chh + gap) + int((1 - a) * 60)
        shadow(img, (x, y, x + cw, y + chh), 36, 20, 44, 12)
        rrect(d, (x, y, x + cw, y + chh), 36, WHITE + (255,), outline=OUTLINE + (200,), width=2)
        rrect(d, (x + 28, y + 28, x + 100, y + 100), 24, it.get("bg", P_CONTAINER))
        text(d, (x + 64, y + 64), it.get("icon", "★"), 40, it.get("color", PRIMARY), True, "mm")
        text(d, (x + 28, y + 126), it["t"], 38, INK, True)
        body = wrap_cn(it.get("d", ""), 27, False, cw - 56)
        text(d, (x + 28, y + 184), body, 27, MUTED, False, spacing=10)
    progress(d, lt, dur, total, idx, n, c.get("label", ""))


def cta(img, d, lt, dur, c, idx=0, n=0, total=0):
    bg = background(lt, c.get("theme", "math"))
    img.paste(bg, (0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    brand_chip(d, c.get("brand", "狗屁数学"))
    # dark card
    a = ease(clamp(lt / 0.7, 0, 1))
    y0 = 190 + int((1 - a) * 40)
    shadow(img, (100, y0 + 8, W - 100, y0 + 720), 48, 30, 80, 24)
    rrect(d, (100, y0, W - 100, y0 + 720), 48, DARK + (255,))
    # glow
    for k in range(6):
        rr = 420 - k * 40
        d.ellipse((W - 600 - rr, y0 + 360 - rr, W - 600 + rr, y0 + 360 + rr), fill=(0, 120, 230, 16))
    icon = c.get("icon")
    if icon and os.path.exists(icon):
        img.alpha_composite(rounded(icon, 104, 104, 28), (160, y0 + 90))
    text(d, (160, y0 + 220), c["title"], 92, WHITE, True)
    text(d, (160, y0 + 342), c.get("sub", ""), 40, (200, 220, 245), False)
    text(d, (160, y0 + 450), c.get("url", ""), 40, AMBER, True)
    if c.get("url2"):
        text(d, (160, y0 + 512), c["url2"], 32, (180, 205, 235), False)
    if c.get("footer"):
        text(d, (160, y0 + 600), c["footer"], 30, (160, 190, 225), False)
    progress(d, lt, dur, total, idx, n, c.get("label", ""))


RENDERERS = {"hero": hero, "bullets": bullets, "cards": cards, "cta": cta}


# ---------------- TTS / BGM / audio ----------------
def speech_jobs(scenes, workdir):
    jobs = []
    for sc in scenes:
        out = os.path.join(workdir, "tts_%s.wav" % sc["key"])
        jobs.append({"out": out, "text": sc.get("voice", "")})
    jf = os.path.join(workdir, "tts_jobs.json")
    json.dump(jobs, open(jf, "w", encoding="utf-8"), ensure_ascii=False)
    subprocess.run(["powershell.exe", "-NoLogo", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", TTS_PS1, "-Jobs", jf],
                   check=False, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    return [j["out"] for j in jobs]


def wav_info(path):
    with wave.open(path, "rb") as w:
        sr, n, ch = w.getframerate(), w.getnframes(), w.getnchannels()
        data = np.frombuffer(w.readframes(n), dtype=np.int16).astype(np.float32) / 32768.0
        if ch > 1:
            data = data.reshape(-1, ch).mean(axis=1)
        return sr, data


def resample(x, sr, target=44100):
    if sr == target:
        return x
    n = int(len(x) * target / sr)
    xi = np.linspace(0, len(x) - 1, n)
    return np.interp(xi, np.arange(len(x)), x).astype(np.float32)


def make_bgm(dur, path):
    sr = 44100
    n = int(dur * sr)
    t = np.arange(n) / sr
    out = np.zeros(n, dtype=np.float32)
    bpm = 92.0
    beat = 60.0 / bpm
    chords = [[130.81, 164.81, 196.00], [110.00, 130.81, 164.81], [87.31, 130.81, 174.61], [98.00, 123.47, 146.83]]
    # soft pad chords
    for ci in range(int(dur / (beat * 4)) + 1):
        start = ci * beat * 4
        seg = int(beat * 4 * sr)
        s0 = int(start * sr)
        if s0 >= n:
            break
        tt = np.arange(min(seg, n - s0)) / sr
        chord = chords[ci % len(chords)]
        env = np.minimum(1, tt / 0.5) * np.minimum(1, (tt[-1] - tt) / 0.6)
        sig = np.zeros(len(tt), dtype=np.float32)
        for f in chord:
            sig += 0.12 * np.sin(2 * np.pi * f * tt) + 0.045 * np.sin(2 * np.pi * f * 2 * tt)
        out[s0:s0 + len(tt)] += sig * env * 0.38
    # plucks on beats
    for bi in range(int(dur / beat) + 1):
        s0 = int(bi * beat * sr)
        if s0 >= n:
            break
        seg = int(0.28 * sr)
        seg = min(seg, n - s0)
        tt = np.arange(seg) / sr
        f = [523.25, 659.25, 783.99, 659.25][bi % 4]
        sig = (0.16 * np.sin(2 * np.pi * f * tt) + 0.06 * np.sin(2 * np.pi * f * 2 * tt)) * np.exp(-tt * 9)
        out[s0:s0 + seg] += sig
    # light kick
    for bi in range(int(dur / (beat * 2)) + 1):
        s0 = int(bi * beat * 2 * sr)
        if s0 >= n:
            break
        seg = min(int(0.14 * sr), n - s0)
        tt = np.arange(seg) / sr
        out[s0:s0 + seg] += 0.35 * np.sin(2 * np.pi * (70 - 30 * tt / 0.14) * tt) * np.exp(-tt * 22)
    # fade in/out
    fi = int(0.8 * sr)
    out[:fi] *= np.linspace(0, 1, fi)
    fo = int(2.2 * sr)
    out[-fo:] *= np.linspace(1, 0, fo)
    out = np.clip(out, -1, 1)
    pcm = (out * 0.75 * 32767).astype(np.int16)
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(sr)
        w.writeframes(pcm.tobytes())


def build_audio(scenes, starts, durs, tts_files, workdir, total):
    sr = 44100
    n = int((total + 0.4) * sr)
    mix = np.zeros(n, dtype=np.float32)
    bgm_path = os.path.join(workdir, "bgm.wav")
    make_bgm(total + 1.0, bgm_path)
    _, bgm = wav_info(bgm_path)
    bgm = resample(bgm, 44100)
    bgm = bgm[:n]
    mix[:len(bgm)] += bgm * 0.26
    for sc, st, tts in zip(scenes, starts, tts_files):
        if not tts or not os.path.exists(tts):
            continue
        s, x = wav_info(tts)
        if len(x) == 0:
            continue
        x = resample(x, s)
        st_i = int((st + 0.30) * sr)
        en = min(n, st_i + len(x))
        mix[st_i:en] += x[:en - st_i] * 1.0
    # gentle limiter
    peak = max(1e-6, float(np.abs(mix).max()))
    if peak > 0.93:
        mix *= 0.93 / peak
    pcm = (mix * 32767).astype(np.int16)
    apath = os.path.join(workdir, "audio.wav")
    with wave.open(apath, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(sr)
        w.writeframes(pcm.tobytes())
    return apath


def build(spec, out_mp4, workdir):
    os.makedirs(workdir, exist_ok=True)
    scenes = spec["scenes"]
    tts_files = speech_jobs(scenes, workdir)
    durs, starts = [], []
    t = 0.0
    for sc, tts in zip(scenes, tts_files):
        sd = 0.0
        if tts and os.path.exists(tts):
            s, x = wav_info(tts)
            sd = len(x) / float(s)
        d = max(sc.get("min_dur", 4.5), sd + 1.05)
        d = min(d, sc.get("max_dur", 22.0))
        durs.append(d)
        starts.append(t)
        t += d
    total = t
    print("total %.2fs  scenes=%d" % (total, len(scenes)))
    audio = build_audio(scenes, starts, durs, tts_files, workdir, total)
    n_frames = int(round(total * FPS))
    cmd = [FFMPEG, "-y", "-hide_banner", "-loglevel", "error",
           "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", "%dx%d" % (W, H), "-r", str(FPS), "-i", "-",
           "-i", audio,
           "-c:v", "h264_mf", "-profile:v", "100", "-b:v", "7M", "-pix_fmt", "yuv420p",
           "-c:a", "aac", "-b:a", "160k", "-shortest", "-movflags", "+faststart", out_mp4]
    proc = subprocess.Popen(cmd, stdin=subprocess.PIPE)
    for f in range(n_frames):
        tt = f / FPS
        idx = max(i for i, s in enumerate(starts) if s <= tt + 1e-6)
        sc = scenes[idx]
        lt = tt - starts[idx]
        dur = durs[idx]
        img = Image.new("RGBA", (W, H), BG0 + (255,))
        d = ImageDraw.Draw(img, "RGBA")
        fn = RENDERERS[sc["kind"]]
        frame = None
        # renderer draws directly on img; it needs d to be recreated after paste
        fn(img, d, lt, dur, sc, idx, len(scenes), total)
        # fade in/out
        a_in = clamp(lt / 0.35, 0, 1)
        a_out = clamp((dur - lt) / 0.28, 0, 1)
        img = fade(img, min(a_in, a_out))
        proc.stdin.write(img.convert("RGB").tobytes())
        if f % 150 == 0:
            print("  frame %d/%d" % (f, n_frames), flush=True)
    proc.stdin.close()
    rc = proc.wait()
    print("ffmpeg exit", rc, "->", out_mp4, os.path.getsize(out_mp4) if os.path.exists(out_mp4) else 0)
    return out_mp4
