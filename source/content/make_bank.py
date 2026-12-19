# -*- coding: utf-8 -*-
"""Generate a 10,000+ question bank (with difficulty levels) and 31-province exam papers.

Outputs (plaintext; encrypted later by the secure pipeline):
  secure_plain/problems.json  -> {"questions":[...]}  (practice bank, 10000+)
  secure_plain/exams.json     -> {"provinces":[...], "levels":[...], "papers":[...]}
Each question: id, grade, book, chapter, topic, difficulty (1/2/3), type (choice/fill),
q, options (choice) / answer (index for choice, text for fill), answerText, keywords,
explain.
"""
import io
import json
import math
import os
import random
from fractions import Fraction

C = r"E:\goupibxb\mathapp\content"
PLAIN = os.path.join(C, "secure_plain")
random.seed(20261219)

CH = {
    "7a1": ("7", "7a", "第一章 丰富的图形世界", "丰富的图形世界"),
    "7a2": ("7", "7a", "第二章 有理数及其运算", "有理数"),
    "7a3": ("7", "7a", "第三章 整式及其加减", "整式"),
    "7a4": ("7", "7a", "第四章 基本平面图形", "基本平面图形"),
    "7a5": ("7", "7a", "第五章 一元一次方程", "一元一次方程"),
    "7a6": ("7", "7a", "第六章 数据的收集与整理", "数据的收集与整理"),
    "7b1": ("7", "7b", "第一章 整式的乘除", "整式的乘除"),
    "7b2": ("7", "7b", "第二章 相交线与平行线", "相交线与平行线"),
    "7b3": ("7", "7b", "第三章 变量之间的关系", "变量之间的关系"),
    "7b4": ("7", "7b", "第四章 三角形", "三角形"),
    "7b5": ("7", "7b", "第五章 轴对称", "轴对称"),
    "7b6": ("7", "7b", "第六章 概率初步", "概率初步"),
    "8a1": ("8", "8a", "第一章 勾股定理", "勾股定理"),
    "8a2": ("8", "8a", "第二章 实数", "实数"),
    "8a3": ("8", "8a", "第三章 位置与坐标", "位置与坐标"),
    "8a4": ("8", "8a", "第四章 一次函数", "一次函数"),
    "8a5": ("8", "8a", "第五章 二元一次方程组", "二元一次方程组"),
    "8a6": ("8", "8a", "第六章 数据的分析", "数据的分析"),
    "8a7": ("8", "8a", "第七章 证明", "证明"),
    "8b1": ("8", "8b", "第一章 三角形的证明", "三角形的证明"),
    "8b2": ("8", "8b", "第二章 一元一次不等式与一元一次不等式组", "一元一次不等式"),
    "8b3": ("8", "8b", "第三章 图形的平移与旋转", "图形的平移与旋转"),
    "8b4": ("8", "8b", "第四章 因式分解", "因式分解"),
    "8b5": ("8", "8b", "第五章 分式与分式方程", "分式与分式方程"),
    "8b6": ("8", "8b", "第六章 平行四边形", "平行四边形"),
    "9a1": ("9", "9a", "第一章 特殊平行四边形", "特殊平行四边形"),
    "9a2": ("9", "9a", "第二章 一元二次方程", "一元二次方程"),
    "9a3": ("9", "9a", "第三章 概率的进一步认识", "概率"),
    "9a4": ("9", "9a", "第四章 图形的相似", "相似"),
    "9a5": ("9", "9a", "第五章 投影与视图", "投影与视图"),
    "9a6": ("9", "9a", "第六章 反比例函数", "反比例函数"),
    "9b1": ("9", "9b", "第一章 直角三角形的边角关系", "锐角三角函数"),
    "9b2": ("9", "9b", "第二章 二次函数", "二次函数"),
    "9b3": ("9", "9b", "第三章 圆", "圆"),
}

CN_NUM = {2: "二", 3: "三", 4: "四", 5: "五", 6: "六", 7: "七", 8: "八", 9: "九", 10: "十"}
LETTERS = "ABCD"


def frac_str(fr):
    if fr.denominator == 1:
        return str(fr.numerator)
    return "%d/%d" % (fr.numerator, fr.denominator)


def cn_frac(fr):
    """Chinese spoken form for simple fractions, e.g. 3/4 -> 四分之三."""
    p, q = fr.numerator, fr.denominator
    if q not in CN_NUM or abs(p) > 20:
        return None
    sign = "负" if p < 0 else ""
    p = abs(p)
    if q == 2:
        return sign + ("二分之一" if p == 1 else "%d分之%d" % ("二", p))
    return sign + "%s分之%s" % (CN_NUM[q], CN_NUM.get(p, str(p)))


def frac_keywords(fr):
    out = [frac_str(fr)]
    if fr.denominator != 1:
        dec = fr.numerator / fr.denominator
        if abs(dec * 100 - round(dec * 100)) < 1e-9:
            out.append(("%g" % dec))
        cn = cn_frac(fr)
        if cn:
            out.append(cn)
    return out


def dedupe(lst):
    out = []
    for x in lst:
        if x not in out:
            out.append(x)
    return out


def mk_choice(q, correct, wrongs, explain, keywords=None):
    wrongs = [w for w in dedupe(wrongs) if w != correct][:3]
    while len(wrongs) < 3:
        wrongs.append(str(random.randint(2, 20)) + "x")
    opts = dedupe([correct] + wrongs)[:4]
    random.shuffle(opts)
    idx = opts.index(correct)
    kws = keywords if keywords else [correct]
    return {"type": "choice", "q": q, "options": opts, "answer": idx, "answerText": correct,
            "keywords": [LETTERS[idx]] + kws, "explain": explain}


def mk_fill(q, answer, keywords, explain):
    kws = keywords if keywords else [answer]
    return {"type": "fill", "q": q, "answer": answer, "answerText": answer,
            "keywords": dedupe(kws), "explain": explain}


def num_choices(correct, errs):
    return [str(x) for x in dedupe([correct] + errs)]


# ---------------------------------------------------------------- families
def f_rational(level, rng):
    if level == 1:
        a, b = rng.randint(-12, 12), rng.randint(-12, 12)
        op = rng.choice(["+", "-", "*"])
        if op == "+":
            ans = a + b; q = "计算：(%d) + (%d) = ?" % (a, b)
        elif op == "-":
            ans = a - b; q = "计算：(%d) - (%d) = ?" % (a, b)
        else:
            ans = a * b; q = "计算：(%d) × (%d) = ?" % (a, b)
        ex = "按有理数运算法则计算：先确定符号，再算绝对值。"
        return mk_choice(q, str(ans), num_choices(ans, [ans + 1, -ans, ans - 2, ans + 2]), ex) if rng.random() < 0.65 else mk_fill(q, str(ans), [str(ans)], ex)
    if level == 2:
        a, b, c = rng.randint(-9, 9), rng.randint(-9, 9), rng.randint(2, 9)
        which = rng.choice(["mul_add", "div_mul", "abs_mul"])
        if which == "mul_add":
            ans = a * b + c; q = "计算：(%d) × (%d) + %d = ?" % (a, b, c)
            ex = "先算乘法，再算加法：%d×%d=%d，%d+%d=%d。" % (a, b, a * b, a * b, c, ans)
        elif which == "div_mul":
            ans = a * b - c * a; q = "计算：(%d) × (%d) - (%d) × (%d) = ?" % (a, b, c, a)
            ex = "先算乘法：%d×%d=%d，%d×%d=%d，再相减得 %d。" % (a, b, a * b, c, a, c * a, ans)
        else:
            ans = abs(a) * b - c; q = "计算：|%d| × (%d) - %d = ?" % (a, b, c)
            ex = "|%d|=%d，%d×(%d)=%d，%d-%d=%d。" % (a, abs(a), abs(a), b, abs(a) * b, abs(a) * b, c, ans)
        return mk_fill(q, str(ans), [str(ans)], ex)
    a, b, c = rng.randint(-5, 5), rng.randint(2, 5), rng.randint(1, 4)
    d = rng.randint(2, 6)
    ans = (-a) ** 2 - abs(b) * c + d
    q = "计算：(-%d)² - |%d| × %d + %d = ?" % (abs(a), b, c, d)
    ex = "(-%d)²=%d，|%d|×%d=%d，所以原式=%d-%d+%d=%d。" % (abs(a), abs(a) ** 2, b, c, b * c, abs(a) ** 2, b * c, d, ans)
    return mk_choice(q, str(ans), num_choices(ans, [ans + 2, ans - 2, -ans, ans + 5]), ex)


def f_numberline(level, rng):
    if level == 1:
        a = rng.randint(2, 30)
        kind = rng.choice(["abs", "opp", "recip"])
        if kind == "abs":
            ans = a; q = "|%d| 的值是（ ）" % (-a)
            ex = "绝对值表示到原点的距离，|-%d|=%d。" % (a, a)
            return mk_choice(q, str(ans), num_choices(ans, [a, -a, 0, a + 1]), ex, [str(ans)])
        if kind == "opp":
            ans = a; q = "%d 的相反数是（ ）" % (-a)
            ex = "a 的相反数是 -a，所以 -%d 的相反数是 %d。" % (a, a)
            return mk_choice(q, str(ans), num_choices(ans, [-a, 0, a + 1, 1]), ex, [str(ans)])
        ans = "1/%d" % a; q = "%d 的倒数是（ ）" % a
        ex = "乘积为 1 的两个数互为倒数，%d 的倒数是 1/%d。" % (a, a)
        return mk_choice(q, ans, ["-%d" % a, "1/%d" % (a + 1), "-1/%d" % a, str(a)], ex, [ans, "1÷%d" % a])
    if level == 2:
        a, b = rng.randint(-6, 6), rng.randint(-6, 6)
        if rng.random() < 0.5:
            ans = abs(a - b); q = "数轴上表示 %d 和 %d 的两点之间的距离是（ ）" % (a, b)
            ex = "两点距离等于两数差的绝对值：|%d-%d|=%d。" % (a, b, ans)
            return mk_choice(q, str(ans), num_choices(ans, [abs(a + b), abs(a - b) + 1, abs(a) + abs(b), abs(a - b) - 1]), ex, [str(ans)])
        ans = abs(a) + abs(b); q = "若 |a|=%d，|b|=%d，则 a+b 的最小值是（ ）" % (abs(a), abs(b))
        ex = "当 a、b 都取负数时和最小：-%d+(-%d)=-%d。" % (abs(a), abs(b), ans)
        return mk_choice(q, str(-ans), num_choices(-ans, [ans, 0, abs(a - b), -abs(a - b)]), ex, [str(-ans)])
    a, b = rng.randint(1, 9), rng.randint(1, 9)
    if rng.random() < 0.5:
        ans = a * b; q = "若 |x|=%d，|y|=%d，且 x<0<y，则 xy = ?" % (a, b)
        ex = "x=-%d，y=%d，xy=%d×%d=%d。" % (a, b, -a, b, -a * b)
        ans = -a * b
        return mk_fill(q, str(ans), [str(ans)], ex)
    ans = a + b; q = "若 |x-%d| + |x+%d| 取得最小值，则最小值为（ ）" % (a, b)
    ex = "|x-%d|+|x+%d| 表示数轴上 x 到 %d 与 -%d 的距离之和，最小值为两点距离 %d+%d=%d。" % (a, b, a, b, a, b, ans)
    return mk_choice(q, str(ans), num_choices(ans, [abs(a - b), a * b, a + b + 1, a]), ex, [str(ans)])


def f_poly(level, rng):
    a, b = rng.randint(2, 9), rng.randint(2, 9)
    if level == 1:
        c = rng.randint(1, 9)
        ans = a + b - c
        q = "合并同类项：%dx + %dx - %dx = ?" % (a, b, c)
        ex = "系数相加：(%d+%d-%d)x=%dx。" % (a, b, c, ans)
        return mk_fill(q, "%dx" % ans, ["%dx" % ans, str(ans)], ex)
    if level == 2:
        x = rng.randint(-4, 5)
        val = a * x + b
        q = "当 x=%d 时，代数式 %dx+%d 的值为（ ）" % (x, a, b)
        ex = "代入得 %d×(%d)+%d=%d。" % (a, x, b, val)
        return mk_choice(q, str(val), num_choices(val, [val + a, val - a, a * x - b, -val]), ex, [str(val)])
    x = rng.randint(-3, 4)
    val = (a - 3) * x - 2 * b
    q = "当 x=%d 时，代数式 (%dx+%d) - 3(x+%d) 的值为（ ）" % (x, a, b, b)
    ex = "化简：%dx+%d-3x-%d=(%d)x-%d，代入 x=%d 得 %d。" % (a, b, 3 * b, a - 3, 2 * b, x, val)
    return mk_fill(q, str(val), [str(val)], ex)


def f_linear(level, rng):
    if level == 1:
        a = rng.randint(2, 9); b = rng.randint(-9, 9); x = rng.randint(-5, 9)
        c = a * x + b
        q = "解方程：%dx + (%d) = %d，则 x = ?" % (a, b, c)
        return mk_fill(q, str(x), [str(x)], "移项得 %dx=%d-(%d)=%d，系数化为1得 x=%d。" % (a, c, b, c - b, x))
    if level == 2:
        a = rng.randint(2, 6); x = rng.randint(-4, 8); b = rng.randint(-6, 6)
        c = rng.randint(1, 5); d = a * x + b - c * x
        q = "解方程：%dx + (%d) = %dx + %d，则 x = ?" % (a, b, c, d)
        ex = "移项合并得 (%d-%d)x=%d-(%d)，即 %dx=%d，x=%d。" % (a, c, d, b, a - c, d - b, x)
        return mk_fill(q, str(x), [str(x)], ex)
    # word problem (integer answer)
    kind = rng.choice(["discount", "travel", "work"])
    if kind == "discount":
        price = rng.choice([80, 100, 120, 150, 200, 240])
        disc = rng.choice([7, 8, 9])
        save = price * (10 - disc) // 10
        q = "一件商品原价 %d 元，按 %d 折出售，现价比原价便宜多少元？" % (price, disc)
        return mk_fill(q, str(save), [str(save)], "现价=%d×%d/10=%d 元，便宜 %d-%d=%d 元。" % (price, disc, price * disc // 10, price, price * disc // 10, save))
    if kind == "travel":
        s1 = rng.randint(40, 70); s2 = rng.randint(50, 80); t1 = rng.randint(1, 3); t2 = rng.randint(1, 3)
        dist = s1 * t1 + s2 * t2
        q = "甲车速度 %d km/h 行驶 %d 小时，乙车速度 %d km/h 行驶 %d 小时，两车共行驶多少千米？" % (s1, t1, s2, t2)
        return mk_fill(q, str(dist), [str(dist)], "%d×%d+%d×%d=%d+%d=%d 千米。" % (s1, t1, s2, t2, s1 * t1, s2 * t2, dist))
    total = rng.choice([60, 72, 90, 120]); rate = rng.choice([10, 12, 15, 18, 20])
    hours = total // rate
    q = "一项工程总量为 %d，每天完成 %d，需要多少天完成？" % (total, rate)
    return mk_fill(q, str(hours), [str(hours)], "工作量÷工作效率=%d÷%d=%d 天。" % (total, rate, hours))


def f_geom7(level, rng):
    if level == 1:
        a, b = rng.randint(2, 12), rng.randint(2, 12)
        ans = a + b
        q = "点 C 在线段 AB 上，AC=%d cm，BC=%d cm，则 AB= ? cm" % (a, b)
        return mk_fill(q, str(ans), [str(ans)], "AB=AC+BC=%d+%d=%d cm。" % (a, b, ans))
    if level == 2:
        a = rng.randint(20, 80); b = rng.randint(20, 80)
        ans = a + b
        q = "一个角的余角是 %d°，它的补角是多少度？" % a
        ex = "这个角为 90°-%d°=%d°，补角为 180°-%d°=%d°。" % (a, 90 - a, 90 - a, a + 90)
        ans = 90 + a
        return mk_fill(q, str(ans), [str(ans)], ex)
    a, b = rng.randint(1, 11), rng.randint(1, 11)
    d = abs(30 * a - 5.5 * b) if rng.random() < 0.5 else None
    if rng.random() < 0.5:
        # clock angle at h:m
        hh = rng.randint(1, 12); mm = rng.choice([0, 30])
        ang = abs(30 * hh - 5.5 * mm)
        ang = min(ang, 360 - ang)
        angs = int(round(ang))
        q = "%d 点 %02d 分时，钟面上时针与分针的夹角是多少度？" % (hh, mm)
        return mk_fill(q, str(angs), [str(angs)], "时针位置=%d×30°+0.5×%d°，分针位置=6×%d°，夹角=|%d-%d|=%d°（取小于180°的角）。" % (hh, mm, mm, 30 * hh, 6 * mm, angs))
    # angle bisector / complementary
    a = rng.choice([30, 40, 50, 60, 70, 80, 100, 120])
    ans = a // 2 if a % 2 == 0 else (a + 1) // 2
    q = "OC 平分 ∠AOB，∠AOB=%d°，则 ∠AOC= ? 度" % a
    return mk_fill(q, str(ans), [str(ans)], "角平分线把角分成相等的两部分，∠AOC=%d°÷2=%d°。" % (a, ans))


def f_power(level, rng):
    a = rng.randint(2, 6); m = rng.randint(2, 5); n = rng.randint(2, 4)
    if level == 1:
        ans = m + n
        q = "计算：a^%d · a^%d = a^?，指数是（ ）" % (m, n)
        return mk_fill(q, str(ans), [str(ans)], "同底数幂相乘，底数不变，指数相加：%d+%d=%d。" % (m, n, ans))
    if level == 2:
        c = rng.randint(2, 5)
        ans = c ** 3 * a
        q = "计算：(%dx)³ 的系数是（ ）" % c
        ans = c ** 3
        return mk_choice(q, str(ans), num_choices(ans, [3 * c, c * c, c ** 2, c ** 3 + 1]), "积的乘方等于各因式分别乘方：(%dx)³=%d x³。" % (c, c ** 3), [str(ans)])
    x = rng.randint(2, 7)
    # (x+a)(x-a) or (x+a)^2 value
    a = rng.randint(1, 6)
    if rng.random() < 0.5:
        val = x * x - a * a
        q = "当 x=%d 时，(x+%d)(x-%d) 的值是（ ）" % (x, a, a)
        return mk_fill(q, str(val), [str(val)], "平方差公式：(x+%d)(x-%d)=x²-%d，代入得 %d-%d=%d。" % (a, a, a * a, x * x, a * a, val))
    val = (x + a) ** 2
    q = "当 x=%d 时，(x+%d)² 的值是（ ）" % (x, a)
    return mk_choice(q, str(val), num_choices(val, [x * x + a * a, val - 2 * a, val + a, (x - a) ** 2]), "完全平方公式：(x+%d)²=x²+%dx+%d，代入得 %d+%d+%d=%d。" % (a, 2 * a, a * a, x * x, 2 * a * x, a * a, val), [str(val)])


def f_parallel(level, rng):
    if level == 1:
        a = rng.randint(30, 80)
        ans = 180 - a
        q = "两条直线相交，其中一个角为 %d°，它的邻补角是多少度？" % a
        return mk_fill(q, str(ans), [str(ans)], "邻补角互补：180°-%d°=%d°。" % (a, ans))
    if level == 2:
        a = rng.randint(35, 75)
        ans = 180 - a
        q = "已知 a∥b，直线 c 与它们相交，∠1 与 ∠2 是同旁内角，∠1=%d°，则 ∠2= ? 度" % a
        return mk_fill(q, str(ans), [str(ans)], "两直线平行，同旁内角互补：180°-%d°=%d°。" % (a, ans))
    a, b = rng.randint(20, 50), rng.randint(20, 60)
    ans = a + b
    q = "已知 AB∥CD，点 E 在两平行线之间，∠BAE=%d°，∠DCE=%d°，则 ∠AEC= ? 度" % (a, b)
    return mk_choice(q, str(ans), num_choices(ans, [abs(a - b), 180 - ans, ans + 10, a]), "过点 E 作平行线，∠AEC=∠BAE+∠DCE=%d+%d=%d°。" % (a, b, ans), [str(ans)])


def f_pythag(level, rng):
    triples = [(3, 4, 5), (5, 12, 13), (8, 15, 17), (7, 24, 25), (6, 8, 10), (9, 12, 15), (9, 40, 41), (20, 21, 29)]
    if level == 1:
        a, b, c = rng.choice(triples)
        q = "直角三角形的两条直角边分别为 %d 和 %d，斜边长是多少？" % (a, b)
        return mk_fill(q, str(c), [str(c)], "由勾股定理：c²=%d²+%d²=%d+%d=%d，c=%d。" % (a, b, a * a, b * b, c * c, c))
    if level == 2:
        a, b, c = rng.choice(triples)
        which = rng.choice(["leg", "hyp"])
        if which == "leg":
            q = "直角三角形斜边为 %d，一条直角边为 %d，另一条直角边是多少？" % (c, a)
            ans = b
            ex = "另一条直角边²=%d²-%d²=%d，所以为 %d。" % (c, a, b * b, b)
        else:
            q = "直角三角形两条直角边分别为 %d 和 %d，斜边上的高与斜边的乘积等于多少？" % (a, b)
            ans = a * b
            return mk_fill(q, str(ans), [str(ans)], "三角形面积=1/2×两直角边乘积=1/2×斜边×斜边上的高，所以斜边×高=%d×%d=%d。" % (a, b, ans))
        return mk_fill(q, str(ans), [str(ans)], ex)
    a, b, c = rng.choice(triples)
    m = rng.choice([2, 3, 4, 5])
    ans = a * m
    q = "直角三角形两条直角边之比为 %d:%d，斜边为 %d，则较短的直角边是多少？" % (a, b, c * m)
    return mk_fill(q, str(a * m), [str(a * m)], "由勾股定理，三边之比为 %d:%d:%d，斜边为 %d=%d×%d，所以较短的直角边为 %d×%d=%d。" % (a, b, c, c * m, c, m, a, m, a * m))


def f_real(level, rng):
    if level == 1:
        n = rng.choice([4, 9, 16, 25, 36, 49, 64, 81, 100, 121, 144])
        kind = rng.choice(["sqrt", "cube"])
        if kind == "sqrt":
            ans = int(math.isqrt(n)); q = "计算：√%d = ?" % n
            return mk_fill(q, str(ans), [str(ans)], "%d²=%d，所以 √%d=%d。" % (ans, n, n, ans))
        k = rng.randint(2, 5); ans = k
        q = "计算：∛%d = ?" % (k ** 3)
        return mk_fill(q, str(ans), [str(ans)], "%d³=%d，所以 ∛%d=%d。" % (k, k ** 3, k ** 3, k))
    if level == 2:
        n = rng.choice([12, 18, 20, 27, 32, 45, 48, 50, 72, 75, 98])
        # simplify sqrt(n) = a√b
        rest = n; a = 1; d = 2
        while d * d <= rest:
            while rest % (d * d) == 0:
                rest //= d * d; a *= d
            d += 1
        ans = "%d√%d" % (a, rest) if a > 1 else "√%d" % rest
        q = "化简：√%d = ?" % n
        return mk_fill(q, ans, [ans], "把 %d 分解为 %d×%d，√%d=%d√%d。" % (n, a * a, rest, n, a, rest))
    a = rng.randint(2, 9); b = rng.randint(1, 9)
    ans = a + b
    q = "若 √(a-%d) + |b-%d| = 0，则 a+b = ?" % (a, b) if False else "若 √(x-%d) + |y-%d| = 0，则 x+y = ?" % (a, b)
    return mk_fill(q, str(ans), [str(ans)], "算术平方根与绝对值都是非负数，和为 0 则各自为 0：x=%d，y=%d，x+y=%d。" % (a, b, ans))


def f_coord(level, rng):
    if level == 1:
        x, y = rng.randint(-9, 9), rng.randint(-9, 9)
        if rng.random() < 0.5:
            q = "点 P(%d, %d) 在第几象限？" % (x, y)
            ans = ("第一" if x > 0 and y > 0 else "第二" if x < 0 and y > 0 else "第三" if x < 0 and y < 0 else "第四" if x > 0 and y < 0 else "坐标轴上")
            if ans == "坐标轴上":
                ans = "坐标轴上"
            return mk_fill(q, ans, [ans], "根据横、纵坐标的符号判断象限。")
        q = "点 P(%d, %d) 到 x 轴的距离是多少？" % (x, y)
        ans = abs(y)
        return mk_fill(q, str(ans), [str(ans)], "点到 x 轴的距离等于纵坐标的绝对值：|%d|=%d。" % (y, ans))
    if level == 2:
        x, y = rng.randint(1, 9), rng.randint(1, 9)
        which = rng.choice(["x", "y", "o"])
        if which == "x":
            ans = "(%d,-%d)" % (x, y); q = "点 P(%d, %d) 关于 x 轴对称的点的坐标是？" % (x, y)
            ex = "关于 x 轴对称，横坐标不变、纵坐标互为相反数。"
        elif which == "y":
            ans = "(-%d,%d)" % (x, y); q = "点 P(%d, %d) 关于 y 轴对称的点的坐标是？" % (x, y)
            ex = "关于 y 轴对称，纵坐标不变、横坐标互为相反数。"
        else:
            ans = "(-%d,-%d)" % (x, y); q = "点 P(%d, %d) 关于原点对称的点的坐标是？" % (x, y)
            ex = "关于原点对称，横、纵坐标都互为相反数。"
        return mk_fill(q, ans, [ans], ex)
    x1, y1 = rng.randint(-8, 8), rng.randint(-8, 8)
    x2, y2 = rng.randint(-8, 8), rng.randint(-8, 8)
    if rng.random() < 0.5:
        ans = abs(x2 - x1) * abs(y2 - y1)
        q = "以 A(%d,%d)、B(%d,%d) 为对角顶点，且边平行于坐标轴的矩形面积是多少？" % (x1, y1, x2, y2)
        return mk_fill(q, str(ans), [str(ans)], "长=|%d-%d|=%d，宽=|%d-%d|=%d，面积=%d×%d=%d。" % (x2, x1, abs(x2 - x1), y2, y1, abs(y2 - y1), abs(x2 - x1), abs(y2 - y1), ans))
    ans = "(%d,%d)" % (x1 + 3, y1 - 2)
    q = "将点 A(%d,%d) 向右平移 3 个单位、再向下平移 2 个单位，所得点的坐标是？" % (x1, y1)
    return mk_fill(q, ans, [ans], "向右横坐标加 3，向下纵坐标减 2，得 (%d,%d)。" % (x1 + 3, y1 - 2))


def f_linearfn(level, rng):
    if level == 1:
        k, b = rng.randint(-5, 5) or 2, rng.randint(-9, 9)
        x = rng.randint(-5, 5); ans = k * x + b
        q = "一次函数 y=%dx%+d 中，当 x=%d 时，y = ?" % (k, b, x) if b >= 0 else "一次函数 y=%dx%+d 中，当 x=%d 时，y = ?" % (k, b, x)
        q = "一次函数 y=%dx%s%d 中，当 x=%d 时，y = ?" % (k, "+" if b >= 0 else "", b, x)
        return mk_fill(q, str(ans), [str(ans)], "代入 x=%d：y=%d×(%d)%s%d=%d。" % (x, k, x, "+" if b >= 0 else "", b, ans))
    if level == 2:
        k, b = rng.randint(1, 5), rng.randint(-8, 8)
        x1, y1 = rng.randint(0, 4), None
        y1 = k * x1 + b
        x2 = x1 + rng.randint(1, 3); y2 = k * x2 + b
        q = "一次函数图象经过点 (%d,%d) 和 (%d,%d)，它的解析式是 y= ?" % (x1, y1, x2, y2)
        ans = "%dx%s%d" % (k, "+" if b >= 0 else "", b) if b != 0 else "%dx" % k
        return mk_fill(q, ans, [ans, "y=" + ans], "设 y=kx+b，代入两点解得 k=%d，b=%d，所以 y=%s。" % (k, b, ans))
    k, b = rng.randint(1, 4), rng.randint(-6, 6)
    x = rng.randint(-4, 6); ans = k * x + b
    if rng.random() < 0.5:
        # intersection with x-axis
        xs = Fraction(-b, k)
        q = "一次函数 y=%dx%s%d 的图象与 x 轴交点的横坐标是多少？" % (k, "+" if b >= 0 else "", b)
        return mk_fill(q, frac_str(xs), frac_keywords(xs), "令 y=0，得 %dx%s%d=0，x=%s。" % (k, "+" if b >= 0 else "", b, frac_str(xs)))
    ans = abs(b) * abs(-b / k) / 2
    ans2 = Fraction(k, 2) * Fraction(-b, k) ** 2
    q = "直线 y=%dx%s%d 与 x 轴、y 轴围成的三角形面积是多少？" % (k, "+" if b >= 0 else "", b)
    return mk_fill(q, frac_str(ans2), frac_keywords(ans2), "与 x 轴交于 (%s,0)，与 y 轴交于 (0,%d)，面积=1/2×|%s|×|%d|=%s。" % (frac_str(Fraction(-b, k)), b, frac_str(Fraction(-b, k)), b, frac_str(ans2)))


def f_system(level, rng):
    if level == 1:
        x, y = rng.randint(-5, 6), rng.randint(-5, 6)
        a, b = rng.randint(1, 4), rng.randint(1, 4)
        c = a * x + b * y
        q = "解方程组：{ %dx + %dy = %d, x - y = %d }，则 x+y = ?" % (a, b, c, x - y)
        return mk_fill(q, str(x + y), [str(x + y)], "由 x-y=%d 得 x=y+%d，代入第一式解得 y=%d，x=%d，x+y=%d。" % (x - y, x - y, y, x, x + y))
    if level == 2:
        x, y = rng.randint(-4, 6), rng.randint(-4, 6)
        a, b, c, d = rng.randint(2, 5), rng.randint(1, 4), rng.randint(1, 5), rng.randint(2, 5)
        e = a * x + b * y; f = c * x - d * y
        q = "解方程组：{ %dx + %dy = %d, %dx - %dy = %d }，则 x = ?" % (a, b, e, c, d, f)
        return mk_fill(q, str(x), [str(x)], "加减消元：第一式×%d、第二式×%d 后相加消去 y，解得 x=%d。" % (d, b, x))
    # word problem: chickens & rabbits style
    heads = rng.randint(8, 20); rabbits = rng.randint(2, heads - 2); chickens = heads - rabbits
    legs = 2 * chickens + 4 * rabbits
    q = "笼中共有 %d 个头、%d 条腿，鸡和兔各有多少只？兔有多少只？" % (heads, legs)
    return mk_fill(q, str(rabbits), [str(rabbits)], "设兔 x 只、鸡 y 只，x+y=%d，4x+2y=%d，解得兔 %d 只、鸡 %d 只。" % (heads, legs, rabbits, chickens))


def f_stats(level, rng):
    if level == 1:
        n = rng.randint(4, 6); vals = [rng.randint(60, 100) for _ in range(n)]
        s = sum(vals); ans = Fraction(s, n)
        q = "一组数据：%s，它们的平均数是多少？" % "、".join(map(str, vals))
        return mk_fill(q, frac_str(ans), frac_keywords(ans), "平均数=总和÷个数=%d÷%d=%s。" % (s, n, frac_str(ans)))
    if level == 2:
        n = rng.randint(5, 7); vals = [rng.randint(1, 20) for _ in range(n)]
        q = "一组数据：%s，它们的中位数是多少？" % "、".join(map(str, vals))
        sv = sorted(vals); ans = Fraction(sv[n // 2] if n % 2 else (sv[n // 2 - 1] + sv[n // 2]), 1 if n % 2 else 2)
        return mk_fill(q, frac_str(ans), frac_keywords(ans), "排序后为 %s，中位数为 %s。" % ("、".join(map(str, sv)), frac_str(ans)))
    n = 5; vals = [rng.randint(60, 100) for _ in range(n - 1)]
    mean = rng.randint(70, 90)
    last = mean * n - sum(vals)
    q = "一组数据 %s、x 的平均数是 %d，则 x = ?" % ("、".join(map(str, vals)), mean)
    return mk_fill(q, str(last), [str(last)], "由平均数定义：%s+x=%d×%d=%d，x=%d。" % ("+".join(map(str, vals)), mean, n, mean * n, last))


def f_ineq(level, rng):
    if level == 1:
        a = rng.randint(2, 6); x = rng.randint(-4, 8)
        b = rng.randint(-8, 8); c = a * x + b
        q = "解不等式：%dx + (%d) > %d，则 x 的取值范围是 x > ?" % (a, b, c)
        return mk_fill(q, str(x), [str(x)], "移项得 %dx>%d-(%d)=%d，两边除以 %d 得 x>%d。" % (a, c, b, c - b, a, x))
    if level == 2:
        a, b = rng.randint(1, 4), rng.randint(1, 4)
        x = rng.randint(-3, 5)
        lo = x - 2; hi = x + 3
        q = "不等式组 { x > %d, x ≤ %d } 的整数解共有多少个？" % (lo, hi)
        ans = hi - lo
        return mk_fill(q, str(ans), [str(ans)], "整数解为 %s，共 %d 个。" % ("、".join(str(i) for i in range(lo + 1, hi + 1)), ans))
    price = rng.randint(20, 60); budget = rng.randint(200, 500); n = budget // price
    q = "每本练习本 %d 元，用不超过 %d 元最多可以买多少本？" % (price, budget)
    return mk_fill(q, str(n), [str(n)], "%d÷%d=%d……%d，所以最多买 %d 本。" % (budget, price, n, budget - n * price, n))


def f_factor(level, rng):
    if level == 1:
        a = rng.randint(2, 6); b = rng.randint(2, 9)
        ans = "%d(x+%d)" % (a, b)
        q = "因式分解：%dx+%d = ?" % (a, a * b)
        return mk_fill(q, ans, [ans], "提取公因式 %d：%dx+%d=%d(x+%d)。" % (a, a, a * b, a, b))
    if level == 2:
        a = rng.randint(2, 9); b = rng.randint(2, 9)
        if rng.random() < 0.5:
            ans = "(x+%d)(x-%d)" % (a, a); q = "因式分解：x² - %d = ?" % (a * a)
            return mk_fill(q, ans, [ans], "平方差公式：x²-%d=x²-%d²=(x+%d)(x-%d)。" % (a * a, a, a, a))
        ans = "(x+%d)²" % a; q = "因式分解：x² + %dx + %d = ?" % (2 * a, a * a)
        return mk_fill(q, ans, [ans], "完全平方公式：x²+%dx+%d=(x+%d)²。" % (2 * a, a * a, a))
    a, b = rng.randint(2, 5), rng.randint(1, 6)
    ans = "%d(x+%d)(x-%d)" % (a, b, b)
    q = "因式分解：%dx² - %d = ?" % (a, a * b * b)
    return mk_fill(q, ans, [ans], "先提公因式 %d，再用平方差：%dx²-%d=%d(x²-%d)=%d(x+%d)(x-%d)。" % (a, a, a * b * b, a, b * b, a, b, b))


def f_fraction(level, rng):
    if level == 1:
        x = rng.randint(2, 9)
        q = "当 x = ? 时，分式 (x-%d)/(x+%d) 的值为 0？" % (x, rng.randint(1, 5))
        return mk_fill(q, str(x), [str(x)], "分式值为 0 需分子为 0 且分母不为 0，所以 x=%d。" % x)
    if level == 2:
        a = rng.randint(2, 9)
        ans = "x+%d" % a
        q = "化简：(x²-%d)/(x-%d) = ?" % (a * a, a)
        return mk_fill(q, ans, [ans, "x + %d" % a], "分子分解为 (x+%d)(x-%d)，约去 (x-%d) 得 x+%d。" % (a, a, a, a))
    a = rng.randint(1, 5)
    q = "解分式方程：2/(x+%d) = 1/(x-%d)，则 x = ?" % (a, a)
    ans = 3 * a
    return mk_fill(q, str(ans), [str(ans)], "去分母：2(x-%d)=x+%d，2x-%d=x+%d，解得 x=%d；检验分母 x-%d=%d≠0，成立。" % (a, a, 2 * a, a, ans, a, 2 * a))


def f_quad(level, rng):
    if level == 1:
        r = rng.randint(1, 9)
        q = "解方程：x² = %d，则 x 的正根是多少？" % (r * r)
        return mk_fill(q, str(r), [str(r)], "x²=%d，x=±%d，正根为 %d。" % (r * r, r, r))
    if level == 2:
        a, b = rng.randint(1, 7), rng.randint(1, 7)
        if rng.random() < 0.5:
            q = "解方程：x² - %dx = 0，则较大的根是多少？" % (a + b)
            return mk_fill(q, str(a + b), [str(a + b)], "x(x-%d)=0，x=0 或 x=%d，较大根为 %d。" % (a + b, a + b, a + b))
        q = "一元二次方程 x² - %dx + %d = 0 的两根之和是多少？" % (a + b, a * b)
        return mk_fill(q, str(a + b), [str(a + b)], "由根与系数的关系，两根之和等于 -(-%d)=%d。" % (a + b, a + b))
    # discriminant / roots
    a, b = rng.randint(1, 6), rng.randint(-8, 8)
    if rng.random() < 0.5:
        q = "解方程：x² + %dx + %d = 0，则较大的根是多少？" % (b, a * (a + b) if False else 0)
        # ensure factorable: roots r1,r2
    r1, r2 = rng.randint(-6, 6), rng.randint(-6, 6)
    s = r1 + r2; p = r1 * r2
    q = "解方程：x² - (%d)x + (%d) = 0，则较大的根是多少？" % (s, p)
    return mk_fill(q, str(max(r1, r2)), [str(max(r1, r2))], "因式分解得 (x-%d)(x-%d)=0，两根为 %d、%d，较大根为 %d。" % (r1, r2, r1, r2, max(r1, r2)))


def f_prob(level, rng):
    if level == 1:
        n = rng.randint(4, 12); k = rng.randint(1, n - 1)
        fr = Fraction(k, n)
        q = "袋中有 %d 个除颜色外都相同的小球，其中 %d 个红球，随机摸出一个是红球的概率是多少？" % (n, k)
        return mk_fill(q, frac_str(fr), frac_keywords(fr), "概率=红球数÷总球数=%d/%d=%s。" % (k, n, frac_str(fr)))
    if level == 2:
        a, b = rng.randint(2, 5), rng.randint(2, 5)
        fr = Fraction(2, a * b)
        q = "同时抛掷两枚质地均匀的硬币，两枚都正面朝上的概率是多少？"
        return mk_fill(q, "1/4", ["1/4", "0.25", "四分之一"], "共有 4 种等可能结果，两枚都正面朝上只有 1 种，概率为 1/4。")
    a, b = rng.randint(2, 4), rng.randint(2, 5)
    fr = Fraction(a, a + b)
    q = "袋中有 %d 个红球和 %d 个白球，随机摸出一个球，摸到红球的概率是多少？" % (a, b)
    return mk_fill(q, frac_str(fr), frac_keywords(fr), "总球数 %d+%d=%d，红球 %d 个，概率=%d/%d=%s。" % (a, b, a + b, a, a, a + b, frac_str(fr)))


def f_similar(level, rng):
    if level == 1:
        a, b = rng.randint(2, 9), rng.randint(2, 9)
        k = rng.randint(1, 5)
        q = "△ABC∽△DEF，相似比为 %d:%d，若 AB=%d，则 DE = ?" % (a, b, a * k)
        return mk_fill(q, str(b * k), [str(b * k)], "相似三角形对应边成比例：AB/DE=%d/%d，即 %d/DE=%d/%d，所以 DE=%d。" % (a, b, a * k, a, b, b * k))
    if level == 2:
        while True:
            a, b = rng.randint(2, 5), rng.randint(2, 5)
            if math.gcd(a, b) == 1:
                break
        ans = "%d:%d" % (a * a, b * b)
        q = "两个相似三角形的相似比为 %d:%d，则它们的面积比是多少？（写成 a:b）" % (a, b)
        return mk_fill(q, ans, [ans, "%d/%d" % (a * a, b * b)], "相似三角形面积比等于相似比的平方：(%d:%d)²=%d:%d。" % (a, b, a * a, b * b))
    s1 = rng.randint(1, 3); r = rng.randint(2, 4); h = s1 * r; s2 = rng.randint(2, 5)
    ans = r * s2
    q = "同一时刻，身高 %d m 的小明影长为 %d m，旗杆影长为 %d m，则旗杆高多少米？" % (h, s1, s2)
    return mk_fill(q, str(ans), [str(ans)], "同一时刻物高与影长成比例：h/%d=%d/%d，h=%d×%d/%d=%d m。" % (s1, h, s1, h, s2, s1, ans))


def f_inverse(level, rng):
    if level == 1:
        k = rng.choice([2, 3, 4, 6, 8, 12, -2, -3, -4, -6])
        x = rng.randint(1, 6)
        ans = Fraction(k, x)
        q = "反比例函数 y=%d/x 中，当 x=%d 时，y = ?" % (k, x)
        return mk_fill(q, frac_str(ans), frac_keywords(ans), "代入 x=%d 得 y=%d/%d=%s。" % (x, k, x, frac_str(ans)))
    if level == 2:
        k = rng.choice([6, 8, 10, 12, -6, -8, -12])
        q = "反比例函数 y=k/x 的图象经过点 (%d, %d)，则 k = ?" % (rng.choice([1, 2, 3]), k // rng.choice([1, 2, 3]) if False else 0)
        x0 = rng.choice([1, 2, 3]); y0 = k // x0
        q = "反比例函数 y=k/x 的图象经过点 (%d, %d)，则 k = ?" % (x0, y0)
        return mk_fill(q, str(k), [str(k)], "把点坐标代入：k=xy=%d×%d=%d。" % (x0, y0, k))
    x0 = rng.randint(1, 4); k = rng.choice([4, 6, 8, 12]); y0 = k // x0
    q = "点 A(%d, %d) 在反比例函数 y=k/x 的图象上，则 k = ?；若点 B(%d, m) 也在图象上，则 m = ?" % (x0, y0, 2 * x0)
    m = Fraction(k, 2 * x0)
    kws = [str(k), frac_str(m)] + ([str(m.numerator)] if m.denominator == 1 else [])
    return mk_fill(q, "%d,%s" % (k, frac_str(m)), kws, "k=xy=%d×%d=%d；m=k/(%d)=%s。" % (x0, y0, k, 2 * x0, frac_str(m)))


def f_trig(level, rng):
    special = [("30", "1/2", "√3/2", "√3/3"), ("45", "√2/2", "√2/2", "1"), ("60", "√3/2", "1/2", "√3")]
    if level == 1:
        deg, s, c, t = rng.choice(special)
        fn = rng.choice(["sin", "cos", "tan"])
        val = {"sin": s, "cos": c, "tan": t}[fn]
        q = "计算：%s %s° = ?" % (fn, deg)
        return mk_fill(q, val, [val], "特殊角三角函数值：%s %s°=%s。" % (fn, deg, val))
    if level == 2:
        a, b, c = rng.choice([(3, 4, 5), (5, 12, 13), (8, 15, 17), (6, 8, 10)])
        fn = rng.choice(["sin", "cos", "tan"])
        val = {"sin": "%d/%d" % (a, c), "cos": "%d/%d" % (b, c), "tan": "%d/%d" % (a, b)}[fn]
        q = "在 Rt△ABC 中，∠C=90°，AC=%d，BC=%d，则 %s A = ?" % (b, a, fn)
        return mk_fill(q, val, [val], "AB=√(%d²+%d²)=%d，%s A=%s。" % (b, a, c, fn, val))
    import math as _m
    h = rng.choice([10, 12, 20, 30]); a = rng.choice([30, 45, 60])
    # height of tower from distance at elevation a: h = d*tan(a); choose d so h integer-ish
    d = rng.choice([10, 20, 30, 40])
    if a == 30:
        hh = Fraction(d, 1) * Fraction(1, 1) / 1
        ans = "%.2f" % (d / 3 ** 0.5)
        q = "在距离塔底 %d 米的 A 处测得塔顶仰角为 30°，则塔高约为多少米？（√3≈1.73，精确到 0.1）" % d
        ex = "塔高=%d×tan30°=%d×√3/3≈%.1f 米。" % (d, d, d / 3 ** 0.5)
        return mk_fill(q, "%.1f" % (d / 3 ** 0.5), ["%.1f" % (d / 3 ** 0.5), "%.2f" % (d / 3 ** 0.5)], ex)
    if a == 45:
        q = "在距离塔底 %d 米的 A 处测得塔顶仰角为 45°，则塔高是多少米？" % d
        return mk_fill(q, str(d), [str(d)], "塔高=%d×tan45°=%d 米。" % (d, d))
    q = "在距离塔底 %d 米的 A 处测得塔顶仰角为 60°，则塔高是多少米？（√3≈1.73，精确到 0.1）" % d
    ans = d * 3 ** 0.5
    return mk_fill(q, "%.1f" % ans, ["%.1f" % ans, "%.2f" % ans], "塔高=%d×tan60°=%d√3≈%.1f 米。" % (d, d, ans))


def f_quadfn(level, rng):
    if level == 1:
        a = rng.choice([1, 2, -1, 3]); h = rng.randint(-5, 5); k = rng.randint(-9, 9)
        q = "二次函数 y=%d(x-%d)²%+d 的顶点坐标是？" % (a, h, k) if k >= 0 else "二次函数 y=%d(x-%d)²%d 的顶点坐标是？" % (a, h, k)
        q = "二次函数 y=%d(x-%s%d)²%s%d 的顶点坐标是？" % (a, "-" if h >= 0 else "+", abs(h), "+" if k >= 0 else "", k) if False else "二次函数 y=%d(x%s%d)²%s%d 的顶点坐标是？" % (a, "-" if h >= 0 else "+", abs(h), "+" if k >= 0 else "", k)
        ans = "(%d,%d)" % (h, k)
        return mk_fill(q, ans, [ans, "%d,%d" % (h, k)], "顶点式 y=a(x-h)²+k 的顶点为 (h,k)，即 (%d,%d)。" % (h, k))
    if level == 2:
        b = rng.randint(-8, 8); c = rng.randint(-9, 9)
        a = rng.choice([1, -1, 2])
        ans = Fraction(-b, 2 * a)
        q = "二次函数 y=%dx²%+dx%+d 的对称轴是直线 x = ?" % (a, b, c) if False else "二次函数 y=%dx²%s%dx%s%d 的对称轴是直线 x = ?" % (a, "+" if b >= 0 else "", b, "+" if c >= 0 else "", c)
        return mk_fill(q, frac_str(ans), frac_keywords(ans), "对称轴 x=-b/(2a)=-(%d)/(2×%d)=%s。" % (b, a, frac_str(ans)))
    a = rng.choice([1, -1, 2]); h = rng.randint(-3, 4); k = rng.randint(-8, 8)
    q = "二次函数 y=%d(x%s%d)²%s%d 的最小值是多少？" % (a, "-" if h >= 0 else "+", abs(h), "+" if k >= 0 else "", k) if a > 0 else "二次函数 y=%d(x%s%d)²%s%d 的最大值是多少？" % (a, "-" if h >= 0 else "+", abs(h), "+" if k >= 0 else "", k)
    ans = k if a > 0 else k
    ex = "顶点式为 (%d,%d)，开口%s，所以%s值为 %d。" % (h, k, "向上" if a > 0 else "向下", "最小" if a > 0 else "最大", ans)
    return mk_fill(q, str(ans), [str(ans)], ex)


def f_circle(level, rng):
    if level == 1:
        r = rng.randint(2, 12)
        q = "圆的半径为 %d cm，它的周长是多少 cm？（结果保留 π）" % r
        ans = "%dπ" % (2 * r)
        return mk_fill(q, ans, [ans, "%dπ" % (2 * r)], "周长 C=2πr=2π×%d=%dπ cm。" % (r, 2 * r))
    if level == 2:
        a = rng.choice([20, 30, 40, 50, 60, 70, 80])
        q = "在 ⊙O 中，弧 AB 所对的圆心角为 %d°，则它所对的圆周角是多少度？" % (a * 2)
        return mk_fill(q, str(a), [str(a)], "同弧所对的圆周角等于圆心角的一半：%d°÷2=%d°。" % (a * 2, a))
    r = rng.randint(3, 10); a = rng.choice([60, 90, 120, 180])
    ans = Fraction(a, 360)
    q = "扇形的圆心角为 %d°、半径为 %d，它的面积占所在圆面积的几分之几？" % (a, r)
    return mk_fill(q, "%d/%d" % (a, 360), frac_keywords(ans) + ["%d/360" % a], "扇形面积占圆面积的 %d/360=%s。" % (a, frac_str(ans)))


def f_polygon(level, rng):
    if level == 1:
        n = rng.randint(4, 12)
        ans = (n - 2) * 180
        q = "%d 边形的内角和是多少度？" % n
        return mk_fill(q, str(ans), [str(ans)], "n 边形内角和=(n-2)×180°=(%d-2)×180°=%d°。" % (n, ans))
    if level == 2:
        n = rng.randint(4, 12)
        ans = 360 // n if 360 % n == 0 else Fraction(360, n)
        q = "一个正 %d 边形的每个外角是多少度？" % n
        return mk_fill(q, frac_str(ans) if isinstance(ans, Fraction) else str(ans), frac_keywords(ans) if isinstance(ans, Fraction) else [str(ans)], "多边形外角和为 360°，正 n 边形每个外角=360°/n=360°/%d=%s°。" % (n, frac_str(ans) if isinstance(ans, Fraction) else str(ans)))
    a, b = rng.randint(4, 12), rng.randint(4, 12)
    ans = "(%d,%d)" % (a, b)
    q = "平行四边形的周长为 %d，一边长为 %d，则与它相邻的另一边长是多少？" % (2 * (a + b), a)
    return mk_fill(q, str(b), [str(b)], "平行四边形对边相等，周长=2(邻边和)，邻边和=%d÷2=%d，另一边=%d-%d=%d。" % (2 * (a + b), a + b, a + b, a, b))


def f_special(level, rng):
    if level == 1:
        a, b = rng.randint(3, 12), rng.randint(3, 12)
        if rng.random() < 0.5:
            q = "矩形的两条邻边分别为 %d 和 %d，它的面积是多少？" % (a, b)
            return mk_fill(q, str(a * b), [str(a * b)], "矩形面积=长×宽=%d×%d=%d。" % (a, b, a * b))
        q = "菱形的两条对角线分别为 %d 和 %d，它的面积是多少？" % (2 * a, 2 * b)
        return mk_fill(q, str(2 * a * b), [str(2 * a * b)], "菱形面积=对角线乘积的一半=1/2×%d×%d=%d。" % (2 * a, 2 * b, 2 * a * b))
    if level == 2:
        a = rng.randint(3, 12)
        d = rng.randint(4, 20)
        ans = "√(%d²+%d²)" % (a, d)
        # only use Pythagorean-friendly for numeric
        tri = rng.choice([(3, 4, 5), (5, 12, 13), (6, 8, 10), (8, 15, 17), (9, 12, 15)])
        q = "矩形的长为 %d、宽为 %d，它的对角线长是多少？" % (tri[0], tri[1])
        return mk_fill(q, str(tri[2]), [str(tri[2])], "对角线²=%d²+%d²=%d，对角线=%d。" % (tri[0], tri[1], tri[2] ** 2, tri[2]))
    tri = rng.choice([(3, 4, 5), (6, 8, 10), (5, 12, 13)])
    k = rng.randint(2, 4)
    q = "菱形的对角线长分别为 %d 和 %d，则它的边长是多少？" % (tri[0] * k * 2, tri[1] * k * 2)
    return mk_fill(q, str(tri[2] * k), [str(tri[2] * k)], "菱形对角线互相垂直平分，边长=√((%d)²+(%d)²)=%d。" % (tri[0] * k, tri[1] * k, tri[2] * k))


def f_triangle(level, rng):
    if level == 1:
        a, b = rng.randint(30, 80), rng.randint(30, 80)
        ans = 180 - a - b
        q = "在 △ABC 中，∠A=%d°，∠B=%d°，则 ∠C= ? 度" % (a, b)
        return mk_fill(q, str(ans), [str(ans)], "三角形内角和为 180°，∠C=180°-%d°-%d°=%d°。" % (a, b, ans))
    if level == 2:
        a = rng.randint(30, 70)
        ans = a * 2
        q = "等腰三角形的一个底角为 %d°，则它的顶角是多少度？" % a
        return mk_fill(q, str(180 - 2 * a), [str(180 - 2 * a)], "等腰三角形两底角相等，顶角=180°-2×%d°=%d°。" % (a, 180 - 2 * a))
    a, b = rng.randint(2, 8), rng.randint(1, 5)
    if rng.random() < 0.5:
        q = "等腰三角形的腰长为 %d，底边长为 %d，它的周长是多少？" % (a, a + b)
        return mk_fill(q, str(3 * a + b), [str(3 * a + b)], "等腰三角形两腰相等，周长=%d×2+(%d)=%d。" % (a, a + b, 3 * a + b))
    q = "三角形两边长分别为 %d 和 %d，第三边长为整数，则第三边最长是多少？" % (a, b)
    return mk_fill(q, str(a + b - 1), [str(a + b - 1)], "三角形两边之和大于第三边，所以第三边 < %d+%d=%d，最长整数为 %d。" % (a, b, a + b, a + b - 1))


FAMILIES = [
    ("7a2", f_rational), ("7a2", f_numberline), ("7a3", f_poly), ("7a5", f_linear),
    ("7a4", f_geom7), ("7b1", f_power), ("7b2", f_parallel), ("8a1", f_pythag),
    ("8a2", f_real), ("8a3", f_coord), ("8a4", f_linearfn), ("8a5", f_system),
    ("8a6", f_stats), ("8b2", f_ineq), ("8b4", f_factor), ("8b5", f_fraction),
    ("9a2", f_quad), ("9a3", f_prob), ("9a4", f_similar), ("9a6", f_inverse),
    ("9b1", f_trig), ("9b2", f_quadfn), ("9b3", f_circle), ("8b6", f_polygon),
    ("9a1", f_special), ("7b4", f_triangle),
]


def load_old():
    p = os.path.join(PLAIN, "problems_old277.json")
    if not os.path.exists(p):
        p = os.path.join(PLAIN, "problems.json")
    try:
        d = json.load(io.open(p, encoding="utf-8"))
        return d.get("questions", [])
    except Exception:
        return []


def main():
    os.makedirs(PLAIN, exist_ok=True)
    old = load_old()
    if old and not os.path.exists(os.path.join(PLAIN, "problems_old277.json")):
        io.open(os.path.join(PLAIN, "problems_old277.json"), "w", encoding="utf-8").write(json.dumps({"questions": old}, ensure_ascii=False))

    bank = []
    seen = set()
    qid = 0
    # old curated MC questions first (difficulty 2 by default)
    GRADE_BOOK = {"7a": ("7", "7a"), "7b": ("7", "7b"), "8a": ("8", "8a"), "8b": ("8", "8b"), "9a": ("9", "9a"), "9b": ("9", "9b")}
    for q in old:
        if "options" not in q or not isinstance(q.get("answer"), int):
            continue
        topic = q.get("topic") or "综合"
        gk = q.get("grade") if q.get("grade") in GRADE_BOOK else "8a"
        grade, book = GRADE_BOOK[gk]
        chapter = q.get("chapter") or "综合练习"
        qid += 1
        ans = q["options"][q["answer"]]
        kws = [LETTERS[q["answer"]], ans]
        bank.append({"id": qid, "grade": grade, "book": book, "chapter": chapter, "topic": topic,
                     "difficulty": 2, "type": "choice", "q": q["q"], "options": q["options"],
                     "answer": q["answer"], "answerText": ans, "keywords": kws,
                     "explain": q.get("explain", ""), "curated": True})
        seen.add(q["q"])

    target = 10500
    attempts = 0
    fi = 0
    while len(bank) < target and attempts < 120000:
        attempts += 1
        key, fn = FAMILIES[fi % len(FAMILIES)]
        fi += 1
        level = rng_choice_level = random.choice([1, 2, 3])
        try:
            # separate RNG per family/level so distributions stay balanced
            rng = random.Random(100000 + attempts * 7919 + level * 37)
            content = fn(level, rng)
        except Exception:
            continue
        if not content or content["q"] in seen:
            continue
        grade, book, chapter, topic = CH[key]
        qid += 1
        content.update({"id": qid, "grade": grade, "book": book, "chapter": chapter, "topic": topic,
                        "difficulty": level, "points": 3 if content["type"] == "choice" else 5,
                        "curated": False})
        bank.append(content)
        seen.add(content["q"])

    # fill difficulty balance if needed: top up level 1/3
    def count(level=None, typ=None):
        return sum(1 for q in bank if (level is None or q["difficulty"] == level) and (typ is None or q["type"] == typ))

    print("bank total", len(bank), "levels", [count(l) for l in (1, 2, 3)], "types", [count(None, t) for t in ("choice", "fill")])

    # ---------------- exam papers ----------------
    provinces = [
        ("beijing", "北京", 1.12), ("shanghai", "上海", 1.15), ("jiangsu", "江苏", 1.12), ("zhejiang", "浙江", 1.12),
        ("guangdong", "广东", 1.05), ("shandong", "山东", 1.06), ("hubei", "湖北", 1.08), ("hunan", "湖南", 1.08),
        ("henan", "河南", 1.04), ("hebei", "河北", 1.0), ("sichuan", "四川", 1.0), ("chongqing", "重庆", 1.04),
        ("tianjin", "天津", 1.0), ("anhui", "安徽", 1.0), ("fujian", "福建", 1.02), ("liaoning", "辽宁", 0.96),
        ("jilin", "吉林", 0.94), ("heilongjiang", "黑龙江", 0.94), ("shaanxi", "陕西", 1.0), ("shanxi", "山西", 0.95),
        ("jiangxi", "江西", 0.98), ("guangxi", "广西", 0.9), ("yunnan", "云南", 0.9), ("guizhou", "贵州", 0.88),
        ("gansu", "甘肃", 0.9), ("hainan", "海南", 0.94), ("neimenggu", "内蒙古", 0.9), ("xinjiang", "新疆", 0.88),
        ("ningxia", "宁夏", 0.88), ("qinghai", "青海", 0.86), ("xizang", "西藏", 0.85),
    ]
    levels = [("easy", "基础卷"), ("medium", "提高卷"), ("hard", "压轴卷")]
    by_lt = {}
    for q in bank:
        by_lt.setdefault((q["difficulty"], q["type"], q["topic"]), []).append(q)
    all_topics = sorted(set(q["topic"] for q in bank if not q.get("curated")))
    choice_topics = sorted(set(q["topic"] for q in bank if q["type"] == "choice" and not q.get("curated")))
    fill_topics = sorted(set(q["topic"] for q in bank if q["type"] == "fill" and not q.get("curated")))

    def pick_q(rng, typ, d, topic, used):
        for dd in (d, 2, 1, 3):
            cand = [q for q in by_lt.get((dd, typ, topic), []) if q["id"] not in used]
            if cand:
                return rng.choice(cand)
        return None

    papers = []
    pid = 0
    for pi, (pk, pname, factor) in enumerate(provinces):
        for li, (lk, lname) in enumerate(levels):
            base = {0: [1, 1, 2], 1: [2, 2, 3], 2: [2, 3, 3]}[li]
            mix = []
            for d in base:
                if factor >= 1.08 and d < 3:
                    mix.append(d + 1 if random.random() < 0.45 else d)
                elif factor <= 0.9 and d > 1:
                    mix.append(d - 1 if random.random() < 0.45 else d)
                else:
                    mix.append(d)
            for setno in (1, 2):
                rng = random.Random(900000 + pi * 1000 + li * 50 + setno)
                used = set()
                qs = []
                # 10 choice (3 pts each) + 10 fill/short (7 pts each) = 100, topics spread out
                ct = choice_topics[:]
                rng.shuffle(ct)
                for i in range(10):
                    d = mix[i % len(mix)]
                    q = None
                    for j in range(len(ct)):
                        t = ct[(i + j) % len(ct)]
                        q = pick_q(rng, "choice", d, t, used)
                        if q is not None:
                            break
                    if q is None:
                        cand = [x for x in bank if x["type"] == "choice" and x["difficulty"] == d and x["id"] not in used]
                        q = rng.choice(cand)
                    used.add(q["id"])
                    qs.append({"qid": q["id"], "points": 3, "section": 0})
                ft = fill_topics[:]
                rng.shuffle(ft)
                for i in range(10):
                    d = mix[(i + 1) % len(mix)]
                    q = None
                    for j in range(len(ft)):
                        t = ft[(i + j) % len(ft)]
                        q = pick_q(rng, "fill", d, t, used)
                        if q is not None:
                            break
                    if q is None:
                        cand = [x for x in bank if x["type"] == "fill" and x["difficulty"] == d and x["id"] not in used]
                        q = rng.choice(cand)
                    used.add(q["id"])
                    qs.append({"qid": q["id"], "points": 7, "section": 1})
                pid += 1
                total = sum(x["points"] for x in qs)
                papers.append({
                    "id": "p%03d" % pid, "province": pk, "provinceName": pname,
                    "level": lk, "levelName": lname, "set": setno,
                    "title": "%s · %s · 第%d套" % (pname, lname, setno),
                    "minutes": 90 if li < 2 else 100, "total": total,
                    "sections": [{"name": "一、选择题（每题 3 分）", "from": 0, "to": 10},
                                 {"name": "二、填空与简答（每题 7 分，说出答案关键词即得分）", "from": 10, "to": 20}],
                    "questions": qs,
                })
    exam = {"provinces": [{"key": k, "name": n, "factor": f} for k, n, f in provinces],
            "levels": [{"key": k, "name": n} for k, n in levels],
            "papers": papers,
            "note": "省份难度系数为通用备考难度参考（非官方数据）；每省 3 个难度 × 2 套 = 6 套卷，共 31 省 186 套。"}
    json.dump({"version": 2, "count": len(bank), "questions": bank}, io.open(os.path.join(PLAIN, "problems.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump(exam, io.open(os.path.join(PLAIN, "exams.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    print("papers", len(papers), "provinces", len(provinces))


if __name__ == "__main__":
    main()
