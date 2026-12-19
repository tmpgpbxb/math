# -*- coding: utf-8 -*-
"""Generate 'answer format' example images shown in the 题库 help dialog."""
import os
from PIL import Image, ImageDraw, ImageFont

OUT = r"E:\goupibxb\mathapp\android\assets\help"
os.makedirs(OUT, exist_ok=True)
FB = r"C:\Windows\Fonts\msyhbd.ttc"
FR = r"C:\Windows\Fonts\msyh.ttc"
W = 1000
BG = (247, 249, 255)
INK = (24, 28, 35)
MUTED = (72, 80, 94)
BLUE = (0, 95, 184)
BLUE_C = (216, 232, 255)
GREEN = (27, 107, 58)
GREEN_C = (208, 240, 216)
AMBER_C = (255, 236, 179)
WHITE = (255, 255, 255)
LINE = (196, 203, 216)
RED = (186, 26, 26)


def font(sz, bold=False):
    return ImageFont.truetype(FB if bold else FR, sz)


def wrap(d, text, f, maxw):
    lines, cur = [], ""
    for ch in text:
        if f.getlength(cur + ch) <= maxw:
            cur += ch
        else:
            lines.append(cur)
            cur = ch
    if cur:
        lines.append(cur)
    return lines


def make(name, title, sub, blocks, footer):
    """blocks: list of (tag, tint, lines[(label, text, highlight)])"""
    heights = []
    for tag, tint, rows in blocks:
        h = 74
        for row in rows:
            text = row[1]
            h += 46 * max(1, len(wrap(None, text, font(26), 860)))
        heights.append(h + 18)
    H = 150 + sum(heights) + 110
    img = Image.new("RGB", (W, H), BG)
    d = ImageDraw.Draw(img)
    # header
    d.rounded_rectangle((40, 36, W - 40, 126), radius=28, fill=BLUE_C)
    d.text((70, 56), title, font=font(40, True), fill=(0, 32, 68))
    d.text((72, 106) if False else (70, 106), sub, font=font(22), fill=(0, 60, 110))
    y = 150
    for bi, (tag, tint, rows) in enumerate(blocks):
        h = heights[bi]
        d.rounded_rectangle((40, y, W - 40, y + h), radius=24, fill=WHITE, outline=LINE, width=2)
        tw = int(font(24, True).getlength(tag)) + 34
        d.rounded_rectangle((64, y + 18, 64 + tw, y + 58), radius=16, fill=tint)
        d.text((64 + 17, y + 23), tag, font=font(24, True), fill=INK)
        yy = y + 74
        for row in rows:
            row = tuple(row) + (False,)
            label, text, hl = row[0], row[1], row[2]
            lf = font(25, True) if label else font(25)
            x = 72
            if label:
                d.text((x, yy), label, font=lf, fill=BLUE)
                x += int(font(25, True).getlength(label)) + 14
            f = font(26, True) if hl else font(26)
            col = (0, 60, 120) if hl else INK
            for ln in wrap(None, text, f, W - 40 - x - 24):
                d.text((x, yy), ln, font=f, fill=col)
                yy += 46
        y += h + 18
    d.text((44, H - 64), footer, font=font(22), fill=MUTED)
    d.text((W - 150, H - 64), "狗屁数学", font=font(22, True), fill=BLUE)
    path = os.path.join(OUT, name)
    img.save(path, quality=88, optimize=True)
    print(name, img.size, round(os.path.getsize(path) / 1024), "KB")


make("fmt_1_fraction.jpg", "分数 · 小数 · 根式", "答案格式示例 ①", [
    ("分数", BLUE_C, [
        ("", "3/4、-2/3、(x+1)/2  ← 分子/分母，负号放最前面", True),
        ("", "口语：四分之三 也可写作 3/4；负三分之二 → -2/3"),
        ("", "带分数请化成假分数：1又1/2 → 3/2"),
    ]),
    ("小数", GREEN_C, [
        ("", "0.75、-1.5、3.14；有限小数与分数互认（3/4 = 0.75）"),
        ("", "百分数写数字或百分号均可：25% 或 25"),
    ]),
    ("根式", AMBER_C, [
        ("", "√3、2√5、√(a+b)、∛8  ← 根号用 √，不要写成“根号3”"),
        ("", "语音说“根号三”“二倍根号五”也会自动转成 √3、2√5"),
    ]),
], "提示：能化简的先化简；分母不能为 0；答案不写单位不扣分。")

make("fmt_2_multicase.jpg", "多解 · 分类讨论", "答案格式示例 ②", [
    ("多解写法", BLUE_C, [
        ("", "2,-3   或   2或-3   ← 逗号或“或”分隔，全部写出", True),
        ("", "x=2 或 x=-3；x=1, x=3；3/4 或 -3/4"),
        ("", "缺解会按关键词比例扣分：两解只写一个 → 只得部分分"),
    ]),
    ("分类讨论", GREEN_C, [
        ("", "把每一种情况的结果都写出来，不要只写一种", True),
        ("", "|x|=3 → 3,-3；x²=4 → 2,-2；(x-2)(x+3)=0 → 2,-3"),
        ("", "等腰三角形两边 2、5：2+2≤5 不成立，故周长 12"),
    ]),
    ("过程/文字", AMBER_C, [
        ("", "要求写分类过程时，用“当…时，…；当…时，…”表述"),
        ("", "如：当 x≥1 时，…；当 x<1 时，…（关键词命中给分）"),
    ]),
], "提示：分类讨论题先看“是否有多解/多情况”，再把每种情况的结果列全。")

make("fmt_3_expr.jpg", "方程 · 坐标 · 不等式 · 式子", "答案格式示例 ③", [
    ("方程/根", BLUE_C, [
        ("", "x=2、x=-3；多根：x=1 或 x=3（写成 1,3 也可）", True),
        ("", "方程组：x=3,y=2（或 x=3 或 y=2 分别写对也可）"),
    ]),
    ("坐标/点", GREEN_C, [
        ("", "(3,-2)、(-1,4)  ← 带圆括号，x 在前、y 在后", True),
        ("", "写“x=3,y=-2”或“3,-2”同样识别"),
    ]),
    ("代数式/不等式", AMBER_C, [
        ("", "x+3、3x-5、(x+1)/(x-1)、2x²-4x+1"),
        ("", "x>3、x≤5、2<x≤7；≥ 可写 >=，≤ 可写 <="),
    ]),
], "提示：代数式不用写“y=”；不等式注意方向与是否含等号。")

make("fmt_4_keyword.jpg", "文字题 · 关键词 · 语音", "答案格式示例 ④", [
    ("关键词作答", BLUE_C, [
        ("", "文字题写关键术语即可，不必照抄整句：平行、SSA、第一象限、增大、球", True),
        ("", "多个关键词用逗号分隔：平均数,中位数,众数；答全得满分"),
    ]),
    ("答案不唯一", GREEN_C, [
        ("", "开放题写出任一合理答案的关键词即可，如“答案不唯一”“例如…”"),
        ("", "作图题写“如图所示”即可得分（原题要求作图时仍需在纸上画）"),
    ]),
    ("语音作答", AMBER_C, [
        ("", "点“语音作答”，说出关键词：根号三、四分之三、负五、第一象限", True),
        ("", "识别结果会填入输入框并自动判分；识别不准可手动修改后重提"),
    ]),
], "提示：语音识别受环境与网络影响；文字输入永远可用。")

make("fmt_5_scoring.jpg", "给分规则 · 选择 · 判断", "答案格式示例 ⑤", [
    ("选择题", BLUE_C, [
        ("", "直接点选项，或输入 A / B / C / D；答对满分，答错 0 分", True),
        ("", "输入选项内容也可识别（如“平行”“第一象限”）"),
    ]),
    ("填空/简答", GREEN_C, [
        ("", "按答案关键词命中比例给分：全中满分；部分命中按比例；未中 0 分", True),
        ("", "提交后显示：得分 / 参考答案 / 答案关键词 / 解析"),
    ]),
    ("单位/判断", AMBER_C, [
        ("", "单位可省略：120、120°、120度 都算对；元/本/米不写不扣分"),
        ("", "判断题写“对/错”“是/否”；角度写数字即可"),
    ]),
], "提示：考试模拟中先提交才显示答案；题库练习答完立即给分与解析。")
