import io
p = r"C:\goupibxb\mathapp\site\web\app.js"
s = io.open(p, encoding="utf-8").read()
s = s.replace("（原文为 OCR，公式可能有误差）", "（文字为 AI 视觉逐页识别，公式与图形仍建议对照 PDF 原文）")
s = s.replace("（OCR 已做常见误识校正，公式仍可能有误差；可对照 PDF 原文）", "（文字已由 AI 视觉逐页重新识别，公式与图形仍建议对照 PDF 原文）")
s = s.replace("OCR 文字已做常见误识校正，数学公式与图形仍可能有误差", "OCR 文字已由 AI 视觉逐页重新识别，数学公式与图形仍建议对照 PDF 原文")
io.open(p, "w", encoding="utf-8", newline="\n").write(s)
p2 = r"C:\goupibxb\mathapp\site\web\index.html"
h = io.open(p2, encoding="utf-8").read()
h = h.replace("OCR 文字已做常见误识校正，数学公式与图形仍可能有误差，请以 PDF 原文为准。", "课本/习题/答案文字已由 AI 视觉逐页重新识别并校对；数学公式与图形仍建议对照 PDF 原文。")
h = h.replace("可在线看 PDF、看分章原文和逐页 OCR 文字。", "可在线看 PDF、看分章原文和逐页识别文字。")
io.open(p2, "w", encoding="utf-8", newline="\n").write(h)
print("notes updated")
