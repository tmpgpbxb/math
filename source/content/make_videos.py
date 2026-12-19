# -*- coding: utf-8 -*-
"""Build TTS-narrated lesson videos and lessons.json."""
import json
import os
import subprocess
import wave

from PIL import Image, ImageDraw, ImageFont

ROOT = r"C:\goupibxb\mathapp"
WORK = os.path.join(ROOT, "content", "video_build")
OUT = os.path.join(ROOT, "site", "videos")
FFMPEG = r"C:\Users\gj\AppData\Local\JianyingPro\Apps\11.5.0.14471\ffmpeg.exe"
PS = r"C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe"

F_BOLD = r"C:\Windows\Fonts\msyhbd.ttc"
F_REG = r"C:\Windows\Fonts\msyh.ttc"

INK = (26, 28, 32)
MUTED = (67, 71, 78)
BLUE = (0, 95, 184)
PANEL = (237, 241, 249)
WHITE = (255, 255, 255)

os.makedirs(WORK, exist_ok=True)
os.makedirs(OUT, exist_ok=True)

LESSONS = [
    {
        "title": "有理数的加法",
        "desc": "同号相加、异号相加与相反数，8 分钟看懂符号规则。",
        "file": "rational-addition.mp4",
        "slides": [
            ("有理数的加法", "同号两数相加：取相同的符号，并把绝对值相加。", "今天我们来学习有理数的加法。同号两数相加，取相同的符号，并把绝对值相加。例如负三加负五，等于负八。"),
            ("异号两数相加", "取绝对值较大的加数的符号，再用较大的绝对值减去较小的绝对值。", "异号两数相加，取绝对值较大的加数的符号，再用较大的绝对值减去较小的绝对值。例如负三加五，等于二。"),
            ("互为相反数", "互为相反数的两个数相加得 0。", "如果两个数互为相反数，它们的和是零。例如负三加三等于零。"),
            ("练习一下", "(-6) + 2 = ?  (5) + (-8) = ?", "来做两道练习：负六加二等于负四；五加负八等于负三。你算对了吗？"),
        ],
    },
    {
        "title": "勾股定理",
        "desc": "直角三角形三边关系：a² + b² = c²。",
        "file": "pythagorean.mp4",
        "slides": [
            ("勾股定理", "直角三角形两条直角边的平方和，等于斜边的平方。", "今天我们来学习勾股定理。直角三角形两条直角边的平方和，等于斜边的平方。"),
            ("公式", "a² + b² = c²，其中 c 是斜边。", "用字母表示，就是 a 的平方加 b 的平方，等于 c 的平方。其中 c 是斜边。"),
            ("经典例子", "3² + 4² = 9 + 16 = 25，所以 c = 5。", "看一个经典例子：三的平方加四的平方等于九加十六，等于二十五，所以斜边是五。"),
            ("逆定理", "如果三角形三边满足 a² + b² = c²，那么它是直角三角形。", "反过来，如果一个三角形的三边满足这个关系，那么这个三角形就是直角三角形。"),
        ],
    },
    {
        "title": "一元二次方程",
        "desc": "一般形式、判别式与求根公式。",
        "file": "quadratic.mp4",
        "slides": [
            ("一元二次方程", "只含一个未知数，且未知数最高次数是 2 的整式方程。", "一元二次方程，是只含有一个未知数，并且未知数的最高次数是二的整式方程。"),
            ("一般形式", "ax² + bx + c = 0（a ≠ 0）", "它的一般形式是 a x 方加 b x 加 c 等于零，其中 a 不等于零。"),
            ("判别式", "Δ = b² - 4ac：Δ>0 两不等实根；Δ=0 两相等实根；Δ<0 无实根。", "判别式 delta 等于 b 的平方减四 a c。delta 大于零，有两个不相等的实数根；等于零，有两个相等的实数根；小于零，没有实数根。"),
            ("求根公式", "x = (-b ± √(b² - 4ac)) / (2a)", "最后是求根公式：x 等于二 a 分之负 b，加减根号下 b 方减四 a c。"),
        ],
    },
    {
        "title": "三角形内角和",
        "desc": "为什么三角形内角和是 180°，以及外角性质。",
        "file": "triangle-sum.mp4",
        "slides": [
            ("三角形内角和", "三角形三个内角的和等于 180°。", "今天我们来学习三角形的内角和。任意一个三角形的三个内角之和，都等于一百八十度。"),
            ("证明思路", "过三角形的一个顶点作对边的平行线，利用平角与内错角的关系。", "证明的思路是：过三角形的一个顶点，作对边的平行线，利用平角和内错角的关系，就能得到内角和为一百八十度。"),
            ("外角性质", "三角形的一个外角等于与它不相邻的两个内角的和。", "三角形的外角也有一个有趣的性质：一个外角等于与它不相邻的两个内角的和。"),
            ("例题", "两个内角是 40° 和 60°，第三个角是 180° - 40° - 60° = 80°。", "来看一道例题：三角形两个内角分别是四十度和六十度，第三个角就是一减四十减六十，等于八十度。"),
        ],
    },
]


def tts(jobs):
    jobs_path = os.path.join(WORK, "tts_jobs.json")
    with open(jobs_path, "w", encoding="utf-8") as f:
        json.dump(jobs, f, ensure_ascii=False)
    subprocess.check_call([PS, "-NoProfile", "-ExecutionPolicy", "Bypass", "-File",
                           os.path.join(ROOT, "content", "tts.ps1"), "-Jobs", jobs_path])


def wav_duration(path):
    with wave.open(path, "rb") as w:
        return w.getnframes() / float(w.getframerate())


def concat_wavs(paths, out):
    first = True
    outw = None
    for p in paths:
        with wave.open(p, "rb") as r:
            if first:
                outw = wave.open(out, "wb")
                outw.setnchannels(r.getnchannels())
                outw.setsampwidth(r.getsampwidth())
                outw.setframerate(r.getframerate())
                first = False
            outw.writeframes(r.readframes(r.getnframes()))
    if outw:
        outw.close()


def wrap(draw, text, font, max_w):
    lines, cur = [], ""
    for ch in text:
        if draw.textlength(cur + ch, font=font) > max_w and cur:
            lines.append(cur)
            cur = ch
        else:
            cur += ch
    if cur:
        lines.append(cur)
    return lines


def render_slide(path, title, body, index, total):
    W, H = 1280, 720
    img = Image.new("RGB", (W, H), WHITE)
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, W, 12), fill=BLUE)
    f_title = ImageFont.truetype(F_BOLD, 62)
    f_body = ImageFont.truetype(F_REG, 38)
    f_small = ImageFont.truetype(F_REG, 22)
    d.text((80, 90), title, font=f_title, fill=INK)
    d.line((80, 180, 300, 180), fill=BLUE, width=6)
    y = 230
    for line in wrap(d, body, f_body, W - 160):
        d.text((80, y), line, font=f_body, fill=MUTED)
        y += 64
    d.text((80, H - 70), "狗屁数学 · 教学视频", font=f_small, fill=(150, 155, 165))
    d.text((W - 140, H - 70), "%d / %d" % (index + 1, total), font=f_small, fill=(150, 155, 165))
    img.save(path)


lessons_json = []

for li, lesson in enumerate(LESSONS):
    print("building", lesson["title"])
    slides = lesson["slides"]
    jobs = []
    images = []
    for si, (title, body, narr) in enumerate(slides):
        wav = os.path.join(WORK, "L%dS%d.wav" % (li, si))
        img = os.path.join(WORK, "L%dS%d.png" % (li, si))
        jobs.append({"text": narr, "out": wav})
        render_slide(img, title, body, si, len(slides))
        images.append(img)
    tts(jobs)

    durations = []
    for j in jobs:
        durations.append(wav_duration(j["out"]) + 0.35)

    audio_all = os.path.join(WORK, "L%d-audio.wav" % li)
    concat_wavs([j["out"] for j in jobs], audio_all)

    concat_txt = os.path.join(WORK, "L%d-images.txt" % li)
    with open(concat_txt, "w", encoding="utf-8") as f:
        for img, dur in zip(images, durations):
            f.write("file '%s'\n" % img.replace("\\", "/"))
            f.write("duration %.3f\n" % dur)
        f.write("file '%s'\n" % images[-1].replace("\\", "/"))

    out_mp4 = os.path.join(OUT, lesson["file"])
    cmd = [FFMPEG, "-y", "-hide_banner", "-loglevel", "error",
           "-f", "concat", "-safe", "0", "-i", concat_txt,
           "-i", audio_all,
           "-c:v", "h264_mf", "-b:v", "900k", "-pix_fmt", "yuv420p", "-r", "25",
           "-c:a", "aac", "-b:a", "128k", "-shortest", "-movflags", "+faststart", out_mp4]
    subprocess.check_call(cmd)
    print("  ->", out_mp4, round(os.path.getsize(out_mp4) / 1024.0), "KB")

    lessons_json.append({
        "title": lesson["title"],
        "desc": lesson["desc"],
        "url": "videos/" + lesson["file"],
    })

with open(os.path.join(ROOT, "site", "data", "lessons.json"), "w", encoding="utf-8") as f:
    json.dump({"lessons": lessons_json}, f, ensure_ascii=False, indent=1)
print("lessons.json written")
