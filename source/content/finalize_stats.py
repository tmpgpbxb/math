# -*- coding: utf-8 -*-
"""Update web/landing stats & OCR wording after the final rebuild."""
import io
import json
import os
import re

D = r"C:\goupibxb\mathapp\site\data"
W = r"C:\goupibxb\mathapp\site\web\index.html"
L = r"C:\goupibxb\mathapp\site\index.html"

ans = json.load(io.open(os.path.join(D, "answers.json"), encoding="utf-8"))
an = sum(len(b["sections"]) for b in ans["books"])
ex = json.load(io.open(os.path.join(D, "exercises.json"), encoding="utf-8"))
en = sum(len(b["exercises"]) for b in ex["books"])
print("answer sections", an, "exercise pages", en)

h = io.open(W, encoding="utf-8").read()
h = re.sub(r'<b>136</b><span>教师用书参考答案条目</span>', '<b>%d</b><span>教师用书参考答案条目</span>' % an, h)
h = re.sub(r'<b>\d+</b><span>课本习题原文页（含随堂练习/习题）</span>', '<b>%d</b><span>课本习题原文页（含随堂练习/习题）</span>' % en, h)
h = h.replace("课本随堂练习/习题/复习题原文 + 教师用书参考答案（OCR 已做常见误识校正）。", "课本随堂练习/习题/复习题原文 + 教师用书参考答案（已由 AI 视觉逐页重新识别与校对）。")
h = h.replace("课本随堂练习/习题/复习题原文 + 教师用书参考答案。OCR 已做常见误识校正，公式仍可能有误差。", "课本随堂练习/习题/复习题原文 + 教师用书参考答案。文字已由 AI 视觉逐页重新识别，公式与图形仍建议对照 PDF 原文。")
h = h.replace("书本原文为 OCR 识别结果，请以 PDF 原文为准。", "书本原文由 AI 视觉逐页识别，公式与图形请以 PDF 原文为准。")
io.open(W, "w", encoding="utf-8", newline="\n").write(h)

l = io.open(L, encoding="utf-8").read()
l = re.sub(r'<h2>课本原文（OCR 全文）</h2>', '<h2>课本逐页文字（AI 视觉识别）</h2>', l)
l = l.replace("OCR 已做常见误识校正", "已由 AI 视觉逐页重新识别")
io.open(L, "w", encoding="utf-8", newline="\n").write(l)
print("stats/notes updated")
