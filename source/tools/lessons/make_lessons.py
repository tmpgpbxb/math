# -*- coding: utf-8 -*-
"""Build lesson videos + PPTX from the storyboard in lessons_data.py.

- narration: Windows SAPI (Microsoft Huihui) via promo/tts_promo.ps1
- video: PIL frames (element animations + push/fade transitions) -> ffmpeg (H.264 + AAC)
- pptx: python-pptx native slides with slide transitions (+ narration in notes)
- outputs: site/videos/lesson-*.mp4, site/pptx/lesson-*.pptx, site/videos/lesson-*.jpg,
           site/data/lessons.json
Run: python make_lessons.py [lesson-id ...]
"""
import os, sys, json, math, wave, subprocess, time, shutil, tempfile
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from lessons_data import LESSONS, UNITS

ROOT = r"E:\goupibxb"
SITE = os.path.join(ROOT, "mathapp", "site")
VID = os.path.join(SITE, "videos")
PPT = os.path.join(SITE, "pptx")
WORK = os.path.join(HERE, "work")
FFMPEG = os.path.join(ROOT, "tools", "ffmpeg", "ffmpeg.exe")
TTS_PS1 = os.path.join(ROOT, "tools", "promo", "tts_promo.ps1")
PWRSH = r"C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe"
os.makedirs(VID, exist_ok=True); os.makedirs(PPT, exist_ok=True); os.makedirs(WORK, exist_ok=True)

W, H, FPS = 960, 540, 24
FB = r"C:\Windows\Fonts\msyhbd.ttc"
FR = r"C:\Windows\Fonts\msyh.ttc"
GREEN = (88, 204, 2); GREEN_D = (63, 143, 0); GREEN_L = (215, 255, 184); GREEN_T = (46, 90, 0)
BLUE = (28, 176, 246); BLUE_L = (221, 244, 255); BLUE_T = (10, 74, 107)
YELLOW = (255, 200, 0); YELLOW_L = (255, 241, 194); YELLOW_T = (107, 78, 0)
ORANGE = (255, 150, 0); PURPLE = (206, 130, 255); RED = (255, 75, 75)
INK = (60, 60, 60); MUTED = (119, 119, 119); LINE = (229, 229, 229); WHITE = (255, 255, 255); BG = (255, 255, 255)
COLORS = {"green": GREEN, "blue": BLUE, "yellow": YELLOW, "orange": ORANGE, "purple": PURPLE}
LIGHT = {"green": GREEN_L, "blue": BLUE_L, "yellow": YELLOW_L, "orange": (255, 237, 213), "purple": (245, 230, 255)}
DARK = {"green": GREEN_T, "blue": BLUE_T, "yellow": YELLOW_T, "orange": (120, 60, 0), "purple": (74, 32, 110)}

_fc = {}
G_PATH = os.path.join(HERE, "g_icon.png")
G_ICON = Image.open(G_PATH).convert("RGBA") if os.path.exists(G_PATH) else None
CURRENT = [None]
def font(sz, bold=False):
    k = (sz, bold)
    if k not in _fc:
        _fc[k] = ImageFont.truetype(FB if bold else FR, sz)
    return _fc[k]


def wrap(d, text, f, maxw):
    lines, cur = [], ""
    for ch in text:
        if ch == "\n":
            lines.append(cur); cur = ""; continue
        if f.getlength(cur + ch) <= maxw:
            cur += ch
        else:
            lines.append(cur); cur = ch
    if cur:
        lines.append(cur)
    return lines


def draw_wrapped(d, text, x, y, maxw, f, fill, lh=None, maxlines=8):
    lh = lh or int(f.size * 1.45)
    for i, ln in enumerate(wrap(d, text, f, maxw)[:maxlines]):
        d.text((x, y + i * lh), ln, font=f, fill=fill)
    return y + len(wrap(d, text, f, maxw)[:maxlines]) * lh


def ease(p):
    p = max(0.0, min(1.0, p))
    return 1 - (1 - p) ** 3


def clamp(p):
    return max(0.0, min(1.0, p))


def round_rect(d, box, r, fill=None, outline=None, width=2):
    d.rounded_rectangle(box, radius=r, fill=fill, outline=outline, width=width)


def draw_owl(d, cx, cy, r, bg=GREEN):
    """Our G logo (transparent PNG) as the mascot — no owl."""
    img = CURRENT[0]
    if img is None or G_ICON is None:
        return
    size = int(r * 2)
    g = G_ICON.resize((size, size), Image.LANCZOS)
    img.paste(g, (int(cx - r), int(cy - r)), g)


def draw_base(d, lesson, page, total, sec, accent, light, dark, title=None):
    d.rectangle((0, 0, W, H), fill=BG)
    # top progress bar
    d.rectangle((0, 0, W, 8), fill=(240, 240, 240))
    d.rectangle((0, 0, int(W * page / max(1, total)), 8), fill=accent)
    # brand pill
    round_rect(d, (36, 28, 152, 64), 18, fill=accent)
    d.text((52, 34), "狗屁数学", font=font(20, True), fill=WHITE)
    d.text((170, 36), "一个课时 · 一个视频", font=font(17), fill=MUTED)
    # tag right
    tag = lesson["grade"] + " · " + lesson["title"]
    tw = font(17, True).getlength(tag)
    d.text((W - 36 - tw, 36), tag, font=font(17, True), fill=MUTED)
    if sec:
        sw = font(16, True).getlength(sec) + 28
        round_rect(d, (36, 84, 36 + sw, 116), 16, fill=light)
        d.text((50, 89), sec, font=font(16, True), fill=dark)
    if title:
        d.text((36, 130), title, font=font(34, True), fill=INK)
    # footer
    d.text((36, H - 34), "例题精讲 · 互动答题 · 课后练习", font=font(15), fill=MUTED)
    pg = "%02d / %02d" % (page, total)
    d.text((W - 36 - font(15, True).getlength(pg), H - 34), pg, font=font(15, True), fill=MUTED)


def draw_number_line(d, box, params, p):
    x0, y0, w, h = box
    cy = y0 + h * 0.52
    a = params.get("a", -3); b = params.get("b", 5)
    lo, hi = -8, 8
    xl, xr = x0 + 24, x0 + w - 24
    step = (xr - xl) / (hi - lo)
    def X(v): return xl + (v - lo) * step
    d.line((xl, cy, xr, cy), fill=INK, width=3)
    d.polygon([(xr + 10, cy), (xr - 4, cy - 7), (xr - 4, cy + 7)], fill=INK)
    for v in range(lo, hi + 1):
        xx = X(v)
        d.line((xx, cy - 6, xx, cy + 6), fill=INK, width=2)
        if v % 2 == 0:
            lab = str(v)
            d.text((xx - font(16, True).getlength(lab) / 2, cy + 12), lab, font=font(16, True), fill=MUTED)
    sx, ex = X(a), X(a + b)
    # arrow
    cur = sx + (ex - sx) * ease(p)
    d.line((sx, cy - 26, cur, cy - 26), fill=RED, width=4)
    d.polygon([(cur + (8 if b >= 0 else -8), cy - 26), (cur - (4 if b >= 0 else -4), cy - 34), (cur - (4 if b >= 0 else -4), cy - 18)], fill=RED)
    d.ellipse((sx - 9, cy - 9, sx + 9, cy + 9), fill=(255, 150, 0))
    d.ellipse((cur - 9, cy - 9, cur + 9, cy + 9), fill=RED)
    d.text((sx - 8, cy + 38), str(a), font=font(20, True), fill=(255, 150, 0))
    if p > 0.75:
        eq = "(%d) + %d = %d" % (a, b, a + b) if a < 0 else "%d + %d = %d" % (a, b, a + b)
        d.text((box[0] + 20, box[1] + 6), eq, font=font(24, True), fill=GREEN_T)


def draw_triangle(d, box, params, p):
    x0, y0, w, h = box
    ax, ay = x0 + w * 0.18, y0 + 30
    bx, by = x0 + w * 0.46, y0 + 30
    cx, cy = x0 + w * 0.26, y0 + 175
    d.line((ax, ay, bx, by, cx, cy, ax, ay), fill=INK, width=3)
    for (px, py, lab, col) in [(ax, ay, "A", RED), (bx, by, "B", BLUE), (cx, cy, "C", GREEN_D)]:
        d.ellipse((px - 6, py - 6, px + 6, py + 6), fill=col)
        d.text((px - 6, py - 30), lab, font=font(20, True), fill=col)
    # arcs at vertices (approximate with small circles)
    for (px, py, col) in [(ax, ay, RED), (bx, by, BLUE), (cx, cy, GREEN_D)]:
        d.arc((px - 34, py - 34, px + 34, py + 34), 0, 360, fill=col, width=4)
    # straight line at bottom with three wedges
    ly = y0 + h - 34
    d.line((x0 + 20, ly, x0 + w - 20, ly), fill=INK, width=3)
    if p > 0.35:
        e = ease((p - 0.35) / 0.4)
        for i, col in enumerate([(255, 75, 75), (28, 176, 246), (63, 143, 0)]):
            wx = x0 + 80 + i * 74 * e
            d.pieslice((wx, ly - 46, wx + 62, ly + 16), 180, 360, fill=col)
        d.text((x0 + 20, ly + 24), "∠A + ∠B + ∠C = 180°", font=font(24, True), fill=GREEN_T)


def draw_pythagoras(d, box, params, p):
    x0, y0, w, h = box
    a = params.get("a", 3); b = params.get("b", 4)
    s = 34
    # right angle at C bottom-left; B right; A up
    cx, cy = x0 + 55, y0 + 205
    A = (cx, cy - b * s); B = (cx + a * s, cy); C = (cx, cy)
    d.polygon([A, B, C], fill=(245, 250, 255), outline=INK)
    d.line((A[0], A[1], B[0], B[1], C[0], C[1], A[0], A[1]), fill=INK, width=3)
    # squares
    a2 = [(cx, cy), (cx + a * s, cy), (cx + a * s, cy + a * s), (cx, cy + a * s)]
    b2 = [(cx, cy), (cx, cy - b * s), (cx - b * s, cy - b * s), (cx - b * s, cy)]
    n = (b * s, -a * s)
    h2 = [A, B, (B[0] + n[0], B[1] + n[1]), (A[0] + n[0], A[1] + n[1])]
    if p > 0.10:
        d.polygon(a2, fill=(215, 255, 184), outline=GREEN_D)
        d.text((cx + a * s / 2 - 8, cy + a * s / 2 - 14), str(a * a), font=font(22, True), fill=GREEN_T)
    if p > 0.35:
        d.polygon(b2, fill=(221, 244, 255), outline=(10, 74, 107))
        d.text((cx - b * s / 2 - 8, cy - b * s / 2 - 14), str(b * b), font=font(22, True), fill=BLUE_T)
    if p > 0.60:
        d.polygon(h2, fill=(255, 241, 194), outline=(160, 110, 0))
        d.text((B[0] + n[0] * 0.55 - 8, B[1] + n[1] * 0.55 - 14), str(a * a + b * b), font=font(22, True), fill=(120, 80, 0))
    if p > 0.8:
        d.text((x0 + 4, y0 + 2), "%d² + %d² = %d²" % (a, b, a + b) if a + b <= 5 else "", font=font(22, True), fill=GREEN_T)
        d.text((x0 + 4, y0 + 2), "%d + %d = %d" % (a * a, b * b, a * a + b * b), font=font(22, True), fill=GREEN_T)


def draw_factor(d, box, params, p):
    x0, y0, w, h = box
    expr = params.get("expr", "x² + 5x + 6")
    round_rect(d, (x0 + 10, y0 + 36, x0 + w - 10, y0 + 104), 18, fill=GREEN_L, outline=GREEN)
    d.text((x0 + 34, y0 + 52), "x² + 5x + 6", font=font(28, True), fill=GREEN_T)
    round_rect(d, (x0 + 10, y0 + 150, x0 + w - 10, y0 + 218), 18, fill=BLUE_L, outline=BLUE)
    d.text((x0 + 34, y0 + 166), "(x + 2)(x + 3)", font=font(28, True), fill=BLUE_T)
    midx = x0 + w / 2
    d.line((midx, y0 + 108, midx, y0 + 144), fill=MUTED, width=3)
    d.polygon([(midx, y0 + 152), (midx - 8, y0 + 138), (midx + 8, y0 + 138)], fill=MUTED)
    d.text((x0 + 26, y0 + 248), "整式乘法 ↓      因式分解 ↑", font=font(18, True), fill=MUTED)
    if p > 0.55:
        d.text((x0 + 26, y0 + 280), "因式分解 = 化为几个整式的积", font=font(20, True), fill=GREEN_T)


def draw_parabola(d, box, params, p):
    x0, y0, w, h = box
    ox, oy = x0 + w * 0.42, y0 + h - 48
    d.line((x0 + 16, oy, x0 + w - 16, oy), fill=INK, width=2)
    d.line((ox, y0 + 8, ox, oy + 8), fill=INK, width=2)
    d.polygon([(x0 + w - 12, oy), (x0 + w - 26, oy - 6), (x0 + w - 26, oy + 6)], fill=INK)
    d.polygon([(ox, y0 + 4), (ox - 6, y0 + 18), (ox + 6, y0 + 18)], fill=INK)
    roots = params.get("roots", [2, 3])
    r1, r2 = roots[0], roots[1]
    sc = 34
    def PX(x): return ox + x * sc
    def PY(y): return oy - y * sc * 0.9
    pts = []
    for k in range(-20, 121):
        xv = -1.5 + (k / 100.0) * (r2 + 2.5)
        yv = (xv - r1) * (xv - r2)
        pts.append((PX(xv), PY(yv)))
    if p > 0.12:
        d.line(pts, fill=BLUE, width=4)
    if p > 0.45:
        for r in (r1, r2):
            d.ellipse((PX(r) - 7, PY(0) - 7, PX(r) + 7, PY(0) + 7), fill=RED)
            d.text((PX(r) - 8, PY(0) + 12), "x=%d" % r, font=font(18, True), fill=RED)
        d.text((x0 + 10, y0 + 4), "y = (x - %d)(x - %d)" % (r1, r2), font=font(20, True), fill=BLUE_T)
    if p > 0.75:
        d.text((x0 + 10, y0 + 32), "与 x 轴交点 → 方程的根", font=font(18, True), fill=GREEN_T)


def draw_circle(d, box, params, p):
    x0, y0, w, h = box
    cx, cy, r = x0 + w * 0.48, y0 + h * 0.52, min(w, h) * 0.36
    d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=INK, width=3)
    d.ellipse((cx - 5, cy - 5, cx + 5, cy + 5), fill=INK)
    d.text((cx - 6, cy + 8), "O", font=font(16, True), fill=INK)
    A = (cx + r * math.cos(math.radians(215)), cy + r * math.sin(math.radians(215)))
    B = (cx + r * math.cos(math.radians(325)), cy + r * math.sin(math.radians(325)))
    C = (cx + r * math.cos(math.radians(270)), cy + r * math.sin(math.radians(270)) + 0)
    # C on major arc: bottom
    C = (cx + r * 0.0, cy + r)
    d.line((cx, cy, A[0], A[1]), fill=ORANGE, width=3)
    d.line((cx, cy, B[0], B[1]), fill=ORANGE, width=3)
    if p > 0.25:
        d.line((C[0], C[1], A[0], A[1]), fill=GREEN_D, width=3)
        d.line((C[0], C[1], B[0], B[1]), fill=GREEN_D, width=3)
    for (pt, lab, col) in [(A, "A", ORANGE), (B, "B", ORANGE), (C, "C", GREEN_D)]:
        d.ellipse((pt[0] - 6, pt[1] - 6, pt[0] + 6, pt[1] + 6), fill=col)
        d.text((pt[0] - 6, pt[1] - 28), lab, font=font(18, True), fill=col)
    central = params.get("central", 100)
    d.text((x0 + 4, y0 + 6), "∠AOB = %d°" % central, font=font(20, True), fill=ORANGE)
    if p > 0.5:
        d.text((x0 + 4, y0 + 34), "∠ACB = %d°" % (central // 2), font=font(20, True), fill=GREEN_T)
    if p > 0.75:
        d.text((x0 + 4, y0 + 62), "同弧所对：圆周角 = 圆心角 ÷ 2", font=font(18, True), fill=GREEN_T)


def draw_keypoints(d, box, params, p):
    x0, y0, w, h = box
    draw_owl(d, x0 + w * 0.5, y0 + h * 0.40, 76)
    t = "本节要点"
    d.text((x0 + w / 2 - font(24, True).getlength(t) / 2, y0 + h * 0.70), t, font=font(24, True), fill=GREEN_T)
    for i in range(3):
        cx = x0 + w / 2 + (i - 1) * 54
        cy = y0 + h * 0.90
        a = ease(clamp((p - 0.1 - i * 0.15) / 0.25))
        col = (int(GREEN[0] * a + 240 * (1 - a)), int(GREEN[1] * a + 240 * (1 - a)), int(GREEN[2] * a + 240 * (1 - a)))
        d.ellipse((cx - 13, cy - 13, cx + 13, cy + 13), fill=col)
        d.text((cx - 6, cy - 11), "√", font=font(16, True), fill=WHITE)


DIAGRAMS = {"number_line": draw_number_line, "triangle_angles": draw_triangle, "pythagoras": draw_pythagoras,
            "factor": draw_factor, "parabola": draw_parabola, "circle": draw_circle, "keypoints": draw_keypoints}


def render_slide(lesson, page, p, total):
    accent = COLORS.get(lesson.get("color", "green"), GREEN)
    light = LIGHT.get(lesson.get("color", "green"), GREEN_L)
    dark = DARK.get(lesson.get("color", "green"), GREEN_T)
    img = Image.new("RGB", (W, H), BG)
    CURRENT[0] = img
    d = ImageDraw.Draw(img)
    sl = lesson["slides"][page]
    kind = sl["kind"]
    sec = sl.get("sec", "")
    if kind == "title":
        draw_base(d, lesson, page + 1, total, "", accent, light, dark, None)
        # big card
        round_rect(d, (36, 92, W - 36, H - 62), 28, fill=light)
        d.text((70, 122), sl.get("tag", ""), font=font(22, True), fill=dark)
        d.text((70, 160), sl.get("title", lesson["title"]), font=font(52, True), fill=INK)
        y = 246
        for i, ln in enumerate(sl.get("lines", [])):
            a = ease(clamp((p - 0.10 - i * 0.12) / 0.25))
            if a <= 0: continue
            d.ellipse((74, y + 6, 98, y + 30), fill=accent)
            d.text((82, y + 4), "√", font=font(18, True), fill=WHITE)
            d.text((114, y), ln, font=font(23), fill=INK)
            y += 46
        round_rect(d, (70, 420, 330, 470), 20, fill=accent)
        d.text((104, 432), "开始学习  →", font=font(23, True), fill=WHITE)
        draw_owl(d, 770, 300, 104)
        d.text((700, 430), "例题 + 课后练习", font=font(18, True), fill=dark)
    elif kind == "anim":
        draw_base(d, lesson, page + 1, total, sec, accent, light, dark, sl.get("title", ""))
        # left lines
        y = 200
        for i, ln in enumerate(sl.get("lines", [])):
            a = clamp((p - 0.05 - i * 0.12) / 0.22)
            if a <= 0: continue
            col = tuple(int(INK[c] * a + BG[c] * (1 - a)) for c in range(3))
            d.ellipse((40, y + 7, 58, y + 25), fill=accent)
            draw_wrapped(d, ln, 70, y, 350, font(20), col, lh=30, maxlines=3)
            y += 62
        # right diagram
        box = (448, 152, 470, 320)
        round_rect(d, (430, 132, 926, 478), 22, fill=(250, 250, 250), outline=LINE)
        try:
            DIAGRAMS[sl["anim"]](d, box, sl.get("params", {}), ease(clamp((p - 0.08) / 0.80)))
        except Exception as e:
            d.text((450, 200), "图示：" + sl["anim"], font=font(20), fill=MUTED)
    elif kind == "example":
        draw_base(d, lesson, page + 1, total, sec, accent, light, dark, None)
        # label pill
        lab = sl.get("label", "例题")
        lw = font(20, True).getlength(lab) + 32
        round_rect(d, (36, 130, 36 + lw, 168), 18, fill=accent)
        d.text((52, 136), lab, font=font(20, True), fill=WHITE)
        qy = 186
        d.line((36, 176, W - 36, 176), fill=LINE, width=2)
        draw_wrapped(d, sl.get("q", ""), 44, 194, W - 88, font(30, True), INK, lh=44, maxlines=3)
        # steps
        y = 286
        steps = sl.get("steps", [])
        for i, st in enumerate(steps):
            a = clamp((p - 0.18 - i * 0.17) / 0.18)
            if a <= 0: continue
            round_rect(d, (44, y, W - 44, y + 48), 14, fill=(247, 250, 246), outline=LINE)
            d.ellipse((56, y + 9, 84, y + 37), fill=accent)
            d.text((66, y + 12), str(i + 1), font=font(17, True), fill=WHITE)
            d.text((96, y + 10), st, font=font(22), fill=INK)
            y += 56
        if p > 0.84 and sl.get("answer"):
            ans = "答案：" + sl["answer"]
            aw = font(24, True).getlength(ans) + 48
            round_rect(d, (44, H - 96, 44 + aw, H - 46), 22, fill=GREEN)
            d.text((68, H - 88), ans, font=font(24, True), fill=WHITE)
    elif kind == "quiz":
        draw_base(d, lesson, page + 1, total, "互动", BLUE, BLUE_L, BLUE_T, None)
        lw = font(18, True).getlength("互动题") + 30
        round_rect(d, (36, 128, 36 + lw, 164), 16, fill=BLUE)
        d.text((51, 133), "互动题", font=font(18, True), fill=WHITE)
        d.text((36 + lw + 12, 133), "在播放器中暂停并作答", font=font(17), fill=MUTED)
        draw_wrapped(d, sl.get("q", ""), 44, 190, W - 88, font(32, True), INK, lh=46, maxlines=2)
        opts = sl.get("options", [])
        for i, op in enumerate(opts):
            a = clamp((p - 0.12 - i * 0.10) / 0.18)
            if a <= 0: continue
            col = i % 2; row = i // 2
            x = 48 + col * 440; y = 310 + row * 78
            round_rect(d, (x, y, x + 420, y + 62), 16, fill=WHITE, outline=LINE)
            d.ellipse((x + 14, y + 14, x + 48, y + 48), fill=BLUE_L)
            d.text((x + 24, y + 16), "ABCD"[i], font=font(19, True), fill=BLUE_T)
            of = font(24, True) if font(24, True).getlength(op) <= 350 else (font(20, True) if font(20, True).getlength(op) <= 350 else font(17, True))
            d.text((x + 62, y + 14 + (24 - of.size) // 2), op, font=of, fill=INK)
        d.text((48, 486), "选好后，播放器会立即告诉你对不对，并自动继续播放", font=font(16), fill=MUTED)
    elif kind == "practice":
        draw_base(d, lesson, page + 1, total, sec, YELLOW, YELLOW_L, YELLOW_T, None)
        lw = font(20, True).getlength("课后练习") + 32
        round_rect(d, (36, 128, 36 + lw, 166), 18, fill=YELLOW)
        d.text((52, 134), "课后练习", font=font(20, True), fill=(70, 50, 0))
        items = sl.get("items", [])
        y = 186
        for i, it in enumerate(items):
            a = clamp((p - 0.10 - i * 0.14) / 0.20)
            if a <= 0: continue
            round_rect(d, (44, y, W - 44, y + 88), 16, fill=(255, 253, 246), outline=LINE)
            d.text((60, y + 10), str(i + 1) + ". " + it.get("q", ""), font=font(21, True), fill=INK)
            if p > 0.55 + i * 0.10:
                d.text((60, y + 48), "答案：" + it.get("a", ""), font=font(20, True), fill=GREEN_T)
            y += 98
    elif kind == "summary":
        draw_base(d, lesson, page + 1, total, "小结", accent, light, dark, None)
        round_rect(d, (36, 92, W - 36, H - 62), 28, fill=light)
        d.text((70, 118), sl.get("title", "本节小结"), font=font(38, True), fill=dark)
        y = 184
        for i, ln in enumerate(sl.get("lines", [])):
            a = clamp((p - 0.08 - i * 0.10) / 0.18)
            if a <= 0: continue
            d.ellipse((74, y + 5, 98, y + 29), fill=accent)
            d.text((82, y + 3), "√", font=font(18, True), fill=WHITE)
            draw_wrapped(d, ln, 114, y, 610, font(22), INK, lh=32, maxlines=2)
            y += 52
        round_rect(d, (70, H - 130, 360, H - 82), 20, fill=accent)
        d.text((100, H - 118), "完成本节  +%d XP" % lesson.get("xp", 20), font=font(22, True), fill=WHITE)
        draw_owl(d, 800, 330, 84)
    return img


# --------------------------------------------------------------------------- TTS / timing

def tts_slides(lesson):
    d = os.path.join(WORK, lesson["id"])
    os.makedirs(d, exist_ok=True)
    jobs = []
    for i, sl in enumerate(lesson["slides"]):
        out = os.path.join(d, "s%02d.wav" % i)
        jobs.append({"out": out, "text": sl.get("narration", "") or " "})
    jf = os.path.join(d, "tts.json")
    json.dump(jobs, open(jf, "w", encoding="utf-8"), ensure_ascii=False)
    subprocess.run([PWRSH, "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", TTS_PS1, "-Jobs", jf], check=True, capture_output=True)
    out = []
    for i, sl in enumerate(lesson["slides"]):
        wav = os.path.join(d, "s%02d.wav" % i)
        w = wave.open(wav, "rb")
        dur = w.getnframes() / float(w.getframerate())
        w.close()
        base = {"title": 4.6, "anim": 9.5, "example": 8.0, "quiz": 6.0, "practice": 9.0, "summary": 7.0}.get(sl["kind"], 6.0)
        out.append(max(base, dur + 0.8))
    return out


def build_timeline(lesson):
    durs = tts_slides(lesson)
    t = 0.0
    timeline = []
    sections = []
    quizzes = []
    for i, (sl, dur) in enumerate(zip(lesson["slides"], durs)):
        timeline.append({"start": t, "dur": dur})
        sec = sl.get("sec", "")
        if sec and (not sections or sections[-1]["title"] != sec):
            sections.append({"t": round(t, 1), "title": sec})
        if sl["kind"] == "quiz":
            quizzes.append({"t": round(t + 1.0, 1), "q": sl.get("q", ""), "options": sl.get("options", []),
                            "answer": sl.get("answer", 0), "explain": sl.get("explain", ""), "xp": 5})
        t += dur
    return durs, timeline, sections, quizzes, t


def build_audio(lesson, durs, wav_path):
    sr = 22050
    out = wave.open(wav_path, "wb")
    out.setnchannels(1); out.setsampwidth(2); out.setframerate(sr)
    for i, dur in enumerate(durs):
        w = wave.open(os.path.join(WORK, lesson["id"], "s%02d.wav" % i), "rb")
        raw = w.readframes(w.getnframes()); w.close()
        need = int(dur * sr) * 2
        if len(raw) < need:
            raw = raw + b"\x00" * (need - len(raw))
        else:
            raw = raw[:need]
        out.writeframes(raw)
    out.close()


def build_video(lesson, durs, timeline):
    total = sum(durs)
    wav = os.path.join(WORK, lesson["id"], "audio.wav")
    build_audio(lesson, durs, wav)
    out = os.path.join(VID, "lesson-%s.mp4" % lesson["id"])
    cmd = [FFMPEG, "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", "%dx%d" % (W, H), "-r", str(FPS), "-i", "-",
           "-i", wav, "-c:v", "h264_mf", "-b:v", "520k", "-pix_fmt", "yuv420p",
           "-c:a", "aac", "-b:a", "96k", "-shortest", "-movflags", "+faststart", out]
    proc = subprocess.Popen(cmd, stdin=subprocess.PIPE, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    n = len(lesson["slides"])
    prev_final = None
    t0 = time.time()
    for i, sl in enumerate(lesson["slides"]):
        dur = durs[i]; nf = int(round(dur * FPS))
        cur_final = None
        for k in range(nf):
            lt = k / float(FPS)
            p = clamp((lt - 0.12) / max(0.3, dur - 0.45))
            if i > 0 and lt < 0.45 and prev_final is not None:
                e = ease(lt / 0.45)
                cur = render_slide(lesson, i, p, n)
                canvas = Image.new("RGB", (W, H), BG)
                canvas.paste(prev_final, (int(-W * e), 0))
                canvas.paste(cur, (int(W * (1 - e)), 0))
            else:
                cur = render_slide(lesson, i, p, n)
                canvas = cur
            proc.stdin.write(canvas.tobytes())
            cur_final = cur
        prev_final = cur_final
        print("   slide %d/%d done (%.1fs)" % (i + 1, n, time.time() - t0), flush=True)
    proc.stdin.close()
    proc.wait()
    if proc.returncode != 0:
        raise RuntimeError("ffmpeg failed %s" % proc.returncode)
    return out


def build_poster(lesson):
    img = render_slide(lesson, 0, 0.85, len(lesson["slides"]))
    p = os.path.join(VID, "lesson-%s.jpg" % lesson["id"])
    img.save(p, quality=86, optimize=True)
    return p


# --------------------------------------------------------------------------- PPTX

def build_pptx(lesson, timeline, sections, quizzes):
    from pptx import Presentation
    from pptx.util import Inches, Pt, Emu
    from pptx.dml.color import RGBColor
    from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
    from pptx.enum.shapes import MSO_SHAPE
    from pptx.oxml import parse_xml
    from lxml import etree

    prs = Presentation()
    prs.slide_width = Inches(13.333); prs.slide_height = Inches(7.5)
    blank = prs.slide_layouts[6]
    accent = RGBColor(*COLORS.get(lesson.get("color", "green"), GREEN))
    lightc = RGBColor(*LIGHT.get(lesson.get("color", "green"), GREEN_L))
    darkc = RGBColor(*DARK.get(lesson.get("color", "green"), GREEN_T))
    ink = RGBColor(60, 60, 60); muted = RGBColor(119, 119, 119); white = RGBColor(255, 255, 255)
    line = RGBColor(229, 229, 229)

    def set_font(run, sz, bold=False, color=ink):
        run.font.size = Pt(sz); run.font.bold = bold; run.font.color.rgb = color
        run.font.name = "Microsoft YaHei"
        rPr = run._r.get_or_add_rPr()
        ea = rPr.find("{http://schemas.openxmlformats.org/drawingml/2006/main}ea")
        if ea is None:
            ea = etree.SubElement(rPr, "{http://schemas.openxmlformats.org/drawingml/2006/main}ea")
        ea.set("typeface", "Microsoft YaHei")

    def tb(slide, x, y, w, h, text, sz, bold=False, color=ink, align=PP_ALIGN.LEFT, anchor=MSO_ANCHOR.TOP, lh=1.15):
        box = slide.shapes.add_textbox(Inches(x), Inches(y), Inches(w), Inches(h))
        tf = box.text_frame; tf.word_wrap = True
        tf.margin_left = 0; tf.margin_right = 0; tf.margin_top = 0; tf.margin_bottom = 0
        tf.vertical_anchor = anchor
        lines = str(text).split("\n")
        for i, ln in enumerate(lines):
            p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
            p.alignment = align; p.line_spacing = lh
            r = p.add_run(); r.text = ln; set_font(r, sz, bold, color)
        return box

    def rr(slide, x, y, w, h, fill, outline=None, radius=0.18):
        sh = slide.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(x), Inches(y), Inches(w), Inches(h))
        sh.fill.solid(); sh.fill.fore_color.rgb = fill
        if outline is None:
            sh.line.fill.background()
        else:
            sh.line.color.rgb = outline; sh.line.width = Pt(1.5)
        try: sh.adjustments[0] = radius
        except Exception: pass
        sh.shadow.inherit = False
        return sh

    def base(slide, page, sec, title):
        slide.background.fill.solid(); slide.background.fill.fore_color.rgb = white
        rr(slide, 0.45, 0.32, 1.5, 0.42, accent, radius=0.5)
        tb(slide, 0.45, 0.36, 1.5, 0.36, "狗屁数学", 13, True, white, PP_ALIGN.CENTER)
        tb(slide, 2.05, 0.38, 5.0, 0.34, "一个课时 · 一个视频", 11, False, muted)
        tb(slide, 8.4, 0.38, 4.5, 0.34, lesson["grade"] + " · " + lesson["title"], 11, True, muted, PP_ALIGN.RIGHT)
        if sec:
            rr(slide, 0.45, 0.95, 1.5, 0.38, lightc, radius=0.5)
            tb(slide, 0.45, 1.0, 1.5, 0.32, sec, 12, True, darkc, PP_ALIGN.CENTER)
        if title:
            tb(slide, 0.45, 1.36, 12.4, 0.7, title, 26, True, ink)
        tb(slide, 0.45, 7.08, 7.0, 0.3, "例题精讲 · 互动答题 · 课后练习", 10, False, muted)
        tb(slide, 11.6, 7.08, 1.28, 0.3, "%02d" % page, 10, True, muted, PP_ALIGN.RIGHT)

    def transition(slide, kind="push"):
        sld = slide._element
        if kind == "fade":
            xml = '<p:transition xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"><p:fade/></p:transition>'
        else:
            xml = '<p:transition xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"><p:push dir="l"/></p:transition>'
        sld.append(parse_xml(xml))

    diagrams = {}
    total = len(lesson["slides"])
    for i, sl in enumerate(lesson["slides"]):
        slide = prs.slides.add_slide(blank)
        kind = sl["kind"]; sec = sl.get("sec", "")
        if kind == "title":
            base(slide, i + 1, "", None)
            rr(slide, 0.45, 1.25, 12.43, 5.45, lightc, radius=0.12)
            if os.path.exists(G_PATH):
                try:
                    slide.shapes.add_picture(G_PATH, Inches(9.5), Inches(2.2), width=Inches(2.6))
                except Exception:
                    pass
            tb(slide, 0.9, 1.65, 8.0, 0.4, sl.get("tag", ""), 15, True, darkc)
            tb(slide, 0.9, 2.1, 8.2, 1.0, sl.get("title", lesson["title"]), 40, True, ink)
            y = 3.35
            for ln in sl.get("lines", []):
                rr(slide, 0.95, y + 0.06, 0.3, 0.3, accent, radius=0.5)
                tb(slide, 0.95, y + 0.08, 0.3, 0.28, "√", 12, True, white, PP_ALIGN.CENTER)
                tb(slide, 1.4, y, 7.4, 0.5, ln, 18, False, ink)
                y += 0.62
            rr(slide, 0.95, 5.55, 2.4, 0.55, accent, radius=0.5)
            tb(slide, 0.95, 5.63, 2.4, 0.4, "开始学习 →", 15, True, white, PP_ALIGN.CENTER)
            tb(slide, 8.6, 5.4, 3.6, 0.4, "例题 + 课后练习", 13, True, darkc, PP_ALIGN.CENTER)
        elif kind == "anim":
            base(slide, i + 1, sec, sl.get("title", ""))
            y = 2.25
            for ln in sl.get("lines", []):
                rr(slide, 0.5, y + 0.08, 0.2, 0.2, accent, radius=0.5)
                tb(slide, 0.8, y, 4.1, 0.9, ln, 15, False, ink)
                y += 0.78
            # diagram image (render final frame, crop right panel)
            img = render_slide(lesson, i, 1.0, total)
            crop = img.crop((448, 152, 918, 472))
            dp = os.path.join(WORK, lesson["id"], "ppt_diag_%02d.png" % i)
            crop.save(dp)
            slide.shapes.add_picture(dp, Inches(5.3), Inches(1.9), width=Inches(7.4))
            rr(slide, 5.1, 1.72, 7.8, 4.75, RGBColor(255, 255, 255), outline=line, radius=0.06)
        elif kind == "example":
            base(slide, i + 1, sec, None)
            rr(slide, 0.45, 1.3, 1.5, 0.45, accent, radius=0.5)
            tb(slide, 0.45, 1.36, 1.5, 0.36, sl.get("label", "例题"), 14, True, white, PP_ALIGN.CENTER)
            tb(slide, 0.5, 1.95, 12.3, 0.95, sl.get("q", ""), 24, True, ink)
            y = 3.0
            for j, st in enumerate(sl.get("steps", [])):
                rr(slide, 0.55, y, 12.2, 0.62, RGBColor(247, 250, 246), outline=line, radius=0.18)
                rr(slide, 0.68, y + 0.11, 0.4, 0.4, accent, radius=0.5)
                tb(slide, 0.68, y + 0.14, 0.4, 0.34, str(j + 1), 12, True, white, PP_ALIGN.CENTER)
                tb(slide, 1.2, y + 0.12, 11.3, 0.42, st, 16, False, ink)
                y += 0.72
            if sl.get("answer"):
                rr(slide, 0.55, 6.15, 3.6, 0.62, accent, radius=0.5)
                tb(slide, 0.55, 6.24, 3.6, 0.46, "答案：" + sl["answer"], 17, True, white, PP_ALIGN.CENTER)
        elif kind == "quiz":
            base(slide, i + 1, "互动", None)
            rr(slide, 0.45, 1.3, 1.5, 0.45, RGBColor(*BLUE), radius=0.5)
            tb(slide, 0.45, 1.36, 1.5, 0.36, "互动题", 14, True, white, PP_ALIGN.CENTER)
            tb(slide, 2.05, 1.38, 5.0, 0.36, "在视频播放器中暂停并作答", 12, False, muted)
            tb(slide, 0.5, 1.98, 12.3, 0.95, sl.get("q", ""), 26, True, ink)
            for j, op in enumerate(sl.get("options", [])):
                col = j % 2; row = j // 2
                x = 0.55 + col * 6.15; yy = 3.15 + row * 0.95
                rr(slide, x, yy, 5.95, 0.78, white, outline=line, radius=0.18)
                rr(slide, x + 0.14, yy + 0.15, 0.48, 0.48, RGBColor(*BLUE_L), radius=0.5)
                tb(slide, x + 0.14, yy + 0.2, 0.48, 0.4, "ABCD"[j], 13, True, RGBColor(*BLUE_T), PP_ALIGN.CENTER)
                tb(slide, x + 0.78, yy + 0.18, 4.9, 0.46, op, 18, True, ink)
            ans = "答案：" + "ABCD"[sl.get("answer", 0)] + "　" + sl.get("explain", "")
            rr(slide, 0.55, 6.05, 12.2, 0.72, RGBColor(247, 250, 246), outline=line, radius=0.18)
            tb(slide, 0.75, 6.17, 11.9, 0.5, ans, 13, True, RGBColor(*GREEN_T))
        elif kind == "practice":
            base(slide, i + 1, sec, None)
            rr(slide, 0.45, 1.3, 1.6, 0.45, RGBColor(*YELLOW), radius=0.5)
            tb(slide, 0.45, 1.36, 1.6, 0.36, "课后练习", 14, True, RGBColor(70, 50, 0), PP_ALIGN.CENTER)
            y = 2.05
            for j, it in enumerate(sl.get("items", [])):
                rr(slide, 0.55, y, 12.2, 1.25, RGBColor(255, 253, 246), outline=line, radius=0.16)
                tb(slide, 0.8, y + 0.16, 11.7, 0.5, str(j + 1) + ". " + it.get("q", ""), 17, True, ink)
                tb(slide, 0.8, y + 0.68, 11.7, 0.45, "答案：" + it.get("a", ""), 15, True, RGBColor(*GREEN_T))
                y += 1.42
        elif kind == "summary":
            base(slide, i + 1, "小结", None)
            rr(slide, 0.45, 1.25, 12.43, 5.5, lightc, radius=0.12)
            if os.path.exists(G_PATH):
                try:
                    slide.shapes.add_picture(G_PATH, Inches(9.7), Inches(3.2), width=Inches(2.2))
                except Exception:
                    pass
            tb(slide, 0.9, 1.6, 9.0, 0.7, sl.get("title", "本节小结"), 30, True, darkc)
            y = 2.55
            for ln in sl.get("lines", []):
                rr(slide, 0.95, y + 0.06, 0.3, 0.3, accent, radius=0.5)
                tb(slide, 0.95, y + 0.08, 0.3, 0.28, "√", 12, True, white, PP_ALIGN.CENTER)
                tb(slide, 1.4, y, 8.2, 0.5, ln, 18, False, ink)
                y += 0.66
            rr(slide, 0.95, 5.55, 3.6, 0.6, accent, radius=0.5)
            tb(slide, 0.95, 5.64, 3.6, 0.42, "完成本节 +%d XP" % lesson.get("xp", 20), 15, True, white, PP_ALIGN.CENTER)
        # transitions: fade for title/summary, push otherwise
        transition(slide, "fade" if kind in ("title", "summary") else "push")
        try:
            slide.notes_slide.notes_text_frame.text = sl.get("narration", "")
        except Exception:
            pass
    out = os.path.join(PPT, "lesson-%s.pptx" % lesson["id"])
    prs.save(out)
    return out


# --------------------------------------------------------------------------- main

def main():
    only = sys.argv[1:]
    meta = []
    for lesson in LESSONS:
        if only and lesson["id"] not in only:
            continue
        print("== %s (%s)" % (lesson["id"], lesson["title"]), flush=True)
        durs, timeline, sections, quizzes, total = build_timeline(lesson)
        print("   duration %.1fs, slides %d, quizzes %d" % (total, len(lesson["slides"]), len(quizzes)), flush=True)
        for st, du in zip(lesson["slides"], durs):
            label = (st.get("title", st.get("q", ""))[:28]).encode("ascii", "replace").decode("ascii")
            print("     %-8s %5.1fs  %s" % (st["kind"], du, label), flush=True)
        vid = build_video(lesson, durs, timeline)
        poster = build_poster(lesson)
        ppt = build_pptx(lesson, timeline, sections, quizzes)
        print("   video %s (%.1f MB), poster, ppt %s" % (os.path.basename(vid), os.path.getsize(vid) / 1048576.0, os.path.basename(ppt)), flush=True)
        meta.append({"id": lesson["id"], "title": lesson["title"], "grade": lesson["grade"], "chapter": lesson["chapter"],
                     "subtitle": lesson["subtitle"], "desc": "例题 %d 道 · 课后练习 %d 道 · 互动题 %d 道" % (
                         sum(1 for s in lesson["slides"] if s["kind"] == "example"),
                         sum(len(s.get("items", [])) for s in lesson["slides"] if s["kind"] == "practice"),
                         len(quizzes)),
                     "url": "videos/lesson-%s.mp4" % lesson["id"], "ppt": "pptx/lesson-%s.pptx" % lesson["id"],
                     "poster": "videos/lesson-%s.jpg" % lesson["id"], "duration": round(total, 1),
                     "xp": lesson.get("xp", 20), "sections": sections, "quizzes": quizzes})
    # write lessons.json (merge with existing if partial run)
    p = os.path.join(SITE, "data", "lessons.json")
    existing = {}
    if only and os.path.exists(p):
        try:
            for u in json.load(open(p, encoding="utf-8")).get("units", []):
                for l in u.get("lessons", []):
                    existing[l["id"]] = l
        except Exception:
            existing = {}
    for m in meta:
        existing[m["id"]] = m
    units = []
    for u in UNITS:
        ls = [existing[x] for x in u["lessonIds"] if x in existing]
        units.append({"id": u["id"], "title": u["title"], "color": u["color"], "lessons": ls})
    flat = []
    for u in units:
        for l in u["lessons"]:
            x = dict(l)
            x["category"] = u["title"]
            flat.append(x)
    out = {"version": 2, "title": "狗屁数学 · 课时视频", "units": units, "lessons": flat}
    json.dump(out, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    print("lessons.json written: %d lessons" % sum(len(u["lessons"]) for u in units), flush=True)


if __name__ == "__main__":
    main()
