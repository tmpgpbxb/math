# ---------------- auto-generated drills ----------------
rng = random.Random(20261219)
BASE_COUNT = 84
# reset to the original 84 questions + authored additions only
existing = []
new_qs = []
existing_qs = set()
for q in data["questions"][:BASE_COUNT]:
    existing.append(q)
    existing_qs.add(q["q"])


def add(topic, q, opts, ans, explain, grade="", chapter=""):
    if q in existing_qs:
        return
    existing_qs.add(q)
    new_qs.append({"q": q, "options": opts, "answer": ans, "explain": explain,
                   "topic": topic, "grade": grade, "chapter": chapter})


def shuffle_opts(correct, distractors):
    opts = [correct] + [d for d in distractors if d != correct]
    seen = set()
    uniq = []
    for o in opts:
        if o not in seen:
            seen.add(o)
            uniq.append(o)
    if len(uniq) < 4:
        return None, None
    opts = uniq[:4]
    rng.shuffle(opts)
    return opts, opts.index(correct)


def fmt_num(n):
    if isinstance(n, float) and n.is_integer():
        n = int(n)
    if isinstance(n, float):
        return ("%.2f" % n).rstrip("0").rstrip(".")
    return str(n)


def poly_term(c):
    if c == 1:
        return "x"
    if c == -1:
        return "-x"
    return "%dx" % c


def poly_str(coef, const):
    s = ""
    if coef != 0:
        s = poly_term(coef)
    if const != 0 or not s:
        if s:
            s += (" + %d" % const) if const > 0 else (" - %d" % (-const))
        else:
            s = str(const)
    return s


def factor_str(v):
    return "(x + %d)" % v if v >= 0 else "(x - %d)" % (-v)


def eq_root_str(v):
    return "x = %d" % v


# 1) 有理数
for _ in range(6):
    a, b = rng.randint(-12, 12), rng.randint(-12, 12)
    if b == 0:
        b = 3
    c = a + b
    opts, ans = shuffle_opts(str(c), [str(c + 2), str(c - 2), str(-c), str(a - b)])
    if opts:
        add("有理数", "计算：%d + (%d) = ?" % (a, b), opts, ans,
            "异号相加取绝对值较大数的符号，并用较大绝对值减去较小绝对值：%d + (%d) = %d。" % (a, b, c),
            "7a", "第二章 有理数及其运算")
for _ in range(5):
    a, b = rng.randint(-9, 9), rng.randint(-9, 9)
    if a == 0 or b == 0:
        b = 3
    c = a * b
    opts, ans = shuffle_opts(str(c), [str(c + a), str(-c), str(a + b), str(c - b)])
    if opts:
        add("有理数", "计算：(%d) × (%d) = ?" % (a, b), opts, ans,
            "同号得正、异号得负，并把绝对值相乘，结果为 %d。" % c, "7a", "第二章 有理数及其运算")
for _ in range(4):
    a = rng.randint(2, 5)
    b = rng.randint(-4, 4)
    c = a ** 2 + b
    opts, ans = shuffle_opts(str(c), [str(a * 2 + b), str(-a ** 2 + b), str(c + 2), str(a ** 2 - b)])
    if opts:
        add("有理数", "计算：%d² + (%d) = ?" % (a, b), opts, ans,
            "%d² = %d，再加 %d，得 %d。" % (a, a * a, b, c), "7a", "第二章 有理数及其运算")

# 2) 一元一次方程
for _ in range(8):
    a = rng.choice([2, 3, 4, 5])
    x = rng.randint(-6, 8)
    b = rng.randint(-9, 9)
    if b == 0:
        b = 3
    c = a * x + b
    sign = "+" if b > 0 else "-"
    q = "解方程：%dx %s %d = %d" % (a, sign, abs(b), c)
    opts, ans = shuffle_opts("x = %d" % x, ["x = %d" % (x + 1), "x = %d" % (x - 1), "x = %d" % (-x)])
    if opts:
        add("一元一次方程", q, opts, ans,
            "移项得 %dx = %d，两边除以 %d 得 x = %d。" % (a, c - b, a, x), "7a", "第五章 一元一次方程")

# 3) 整式加减
for _ in range(6):
    a = rng.randint(1, 6)
    c = rng.choice([v for v in range(-4, 7) if v != a and v != 0])
    b, d = rng.randint(-8, 8), rng.randint(-8, 8)
    if b == 0:
        b = 2
    if d == 0:
        d = -3
    correct = poly_str(a - c, b - d)
    candidates = [poly_str(a + c, b + d), poly_str(c - a, d - b), poly_str(a - c, b + d), poly_str(a - c, b - d + 2)]
    opts, ans = shuffle_opts(correct, candidates)
    if not opts:
        continue
    q = "化简：(%s) - (%s) = ?" % (poly_str(a, b), poly_str(c, d))
    add("整式", q, opts, ans,
        "去括号、合并同类项：x 项系数为 %d - %d = %d，常数项为 %d - (%d) = %d。" % (a, c, a - c, b, d, b - d),
        "7a", "第三章 整式及其加减")

# 4) 因式分解
for _ in range(6):
    p, qv = rng.randint(-6, 6), rng.randint(-6, 6)
    if p == 0 or qv == 0 or p == qv:
        qv = p + 1 if p != -6 else p - 1
    s = p + qv
    prod = p * qv
    # x^2 + s x + prod
    mid = ""
    if s != 0:
        mid = (" + " if s > 0 else " - ") + ("" if abs(s) == 1 else str(abs(s))) + "x"
    const_part = (" + %d" % prod) if prod > 0 else (" - %d" % (-prod))
    q = "分解因式：x²%s%s = ?" % (mid, const_part)
    correct = factor_str(p) + factor_str(qv)
    cands = [factor_str(-p) + factor_str(-qv), factor_str(p) + factor_str(-qv),
             factor_str(-p) + factor_str(qv), factor_str(p + 1) + factor_str(qv - 1)]
    opts, ans = shuffle_opts(correct, cands)
    if not opts:
        continue
    add("因式分解", q, opts, ans,
        "找两个数，积为 %d、和为 %d，即 %d 和 %d，所以原式 = %s。" % (prod, s, p, qv, correct),
        "8b", "第四章 因式分解")

# 5) 二次根式
for _ in range(6):
    k = rng.choice([2, 3, 4, 5])
    m = rng.choice([2, 3, 5, 6, 7])
    n = k * k * m
    correct = "%d√%d" % (k, m)
    cands = ["%d√%d" % (m, k), "√%d" % n, "%d√%d" % (k + 1, m), "%d√%d" % (k, m + 1)]
    opts, ans = shuffle_opts(correct, cands)
    if not opts:
        continue
    add("二次根式", "化简：√%d = ?" % n, opts, ans,
        "%d = %d² × %d，所以 √%d = %d√%d。" % (n, k, m, n, k, m), "8a", "第二章 实数")

# 6) 一元二次方程
for _ in range(5):
    r1, r2 = rng.randint(-6, 6), rng.randint(-6, 6)
    if r1 == r2:
        r2 += 1
    s = -(r1 + r2)
    prod = r1 * r2
    mid = ""
    if s != 0:
        mid = (" + " if s > 0 else " - ") + ("" if abs(s) == 1 else str(abs(s))) + "x"
    const_part = ""
    if prod != 0:
        const_part = (" + %d" % prod) if prod > 0 else (" - %d" % (-prod))
    q = "方程 x²%s%s = 0 的两个根是？" % (mid, const_part)
    correct = "x = %d 或 x = %d" % (r1, r2)
    cands = ["x = %d 或 x = %d" % (-r1, -r2), "x = %d 或 x = %d" % (r1 + 1, r2 - 1),
             "x = %d 或 x = %d" % (r1 + r2, prod), "x = %d 或 x = %d" % (r1 - 1, r2 + 1)]
    opts, ans = shuffle_opts(correct, cands)
    if not opts:
        continue
    add("一元二次方程", q, opts, ans,
        "因式分解得 %s%s = 0，所以 x = %d 或 x = %d。" % (factor_str(-r1), factor_str(-r2), r1, r2),
        "9a", "第二章 一元二次方程")

# 7) 弧长 / 扇形面积
arc_cases = [(3, 60), (6, 60), (9, 90), (4, 180), (12, 120), (8, 90)]
for r, n in arc_cases:
    l = n * r / 180.0
    correct = (fmt_num(l) + "π")
    cands = [fmt_num(l * 2) + "π", fmt_num(l / 2) + "π", fmt_num(n * r * r / 360.0) + "π", fmt_num(l + 1) + "π"]
    opts, ans = shuffle_opts(correct, cands)
    if not opts:
        continue
    add("圆", "半径为 %d、圆心角为 %d° 的弧长是？" % (r, n), opts, ans,
        "弧长 l = nπR/180 = %d × π × %d / 180 = %sπ。" % (n, r, fmt_num(l)), "9b", "第三章 圆")
sector_cases = [(4, 90), (6, 60), (9, 120), (8, 90), (12, 60), (10, 90)]
for r, n in sector_cases:
    s = n * r * r / 360.0
    correct = fmt_num(s) + "π"
    cands = [fmt_num(s * 2) + "π", fmt_num(s / 2) + "π", fmt_num(n * r / 180.0) + "π", fmt_num(s + 2) + "π"]
    opts, ans = shuffle_opts(correct, cands)
    if not opts:
        continue
    add("圆", "半径为 %d、圆心角为 %d° 的扇形面积是？" % (r, n), opts, ans,
        "S = nπR²/360 = %d × π × %d / 360 = %sπ。" % (n, r * r, fmt_num(s)), "9b", "第三章 圆")

# 8) 特殊角三角函数值
trig = [("sin 30°", "1/2"), ("cos 60°", "1/2"), ("sin 45°", "√2/2"), ("cos 45°", "√2/2"),
        ("tan 45°", "1"), ("sin 60°", "√3/2"), ("cos 30°", "√3/2"), ("tan 30°", "√3/3"), ("tan 60°", "√3")]
for expr, val in trig:
    others = ["1/2", "√2/2", "√3/2", "√3/3", "√3", "1", "1/3"]
    opts, ans = shuffle_opts(val, [o for o in others if o != val][:3])
    if opts:
        add("锐角三角函数", "计算：%s = ?" % expr, opts, ans, "特殊角三角函数值：%s = %s。" % (expr, val),
            "9b", "第一章 直角三角形的边角关系")

# 9) 概率（两枚骰子点数和）
from math import gcd as _gcd


def prob_frac(num, den):
    g = _gcd(num, den)
    return "%d/%d" % (num // g, den // g)


pool = ["1/12", "1/9", "5/36", "1/6", "7/36", "1/4", "2/9", "5/18", "1/3", "11/36"]
for target in (4, 5, 6, 7, 8, 9):
    cnt = sum(1 for a in range(1, 7) for b in range(1, 7) if a + b == target)
    correct = prob_frac(cnt, 36)
    cands = [x for x in pool if x != correct][:3]
    opts, ans = shuffle_opts(correct, cands)
    if not opts:
        continue
    simp = " = " + correct if "%d/36" % cnt != correct else ""
    add("概率初步", "掷两枚均匀骰子，点数之和为 %d 的概率是？" % target, opts, ans,
        "共有 36 种等可能结果，和为 %d 的有 %d 种，概率为 %d/36%s。" % (target, cnt, cnt, simp),
        "9a", "第六章 概率的进一步认识")

# 10) 数据的分析
for _ in range(4):
    nums = [rng.randint(1, 12) for _ in range(5)]
    total = sum(nums)
    nums[0] += (5 - total % 5) % 5
    total = sum(nums)
    avg = total // 5
    correct = str(avg)
    cands = [str(avg + 1), str(avg - 1), str(total), str(avg + 2)]
    opts, ans = shuffle_opts(correct, cands)
    if opts:
        add("数据的分析", "数据 %s 的平均数是？" % "、".join(map(str, nums)), opts, ans,
            "平均数 = (%s) ÷ 5 = %d。" % ("+".join(map(str, nums)), avg), "8a", "第六章 数据的分析")

# 11) 一次函数
for _ in range(4):
    k = rng.choice([-3, -2, 2, 3, 4])
    b = rng.randint(-5, 5)
    if b == 0:
        b = 3
    x = rng.randint(-4, 5)
    if x == 0:
        x = 2
    y = k * x + b
    correct = fmt_num(y)
    cands = [fmt_num(y + 2), fmt_num(k * x - b), fmt_num(-y), fmt_num(y - k)]
    opts, ans = shuffle_opts(correct, cands)
    if not opts:
        continue
    q = "一次函数 y = %dx %s %d，当 x = %d 时，y = ?" % (k, "+" if b > 0 else "-", abs(b), x)
    add("一次函数", q, opts, ans,
        "代入得 y = %d × (%d) %s %d = %s。" % (k, x, "+" if b > 0 else "-", abs(b), correct), "8a", "第四章 一次函数")

# 12) 反比例函数
for k in (6, 8, 12, -6, -8, 12):
    x = rng.choice([v for v in (2, 3, 4, 6) if k % v == 0])
    if rng.random() < 0.5:
        x = -x
    y = k / x
    if not float(y).is_integer():
        continue
    correct = fmt_num(y)
    cands = [fmt_num(k * x), fmt_num(-y), fmt_num(y + 2), fmt_num(y - 2)]
    opts, ans = shuffle_opts(correct, cands)
    if opts:
        add("反比例函数", "反比例函数 y = %d/x，当 x = %d 时，y = ?" % (k, x), opts, ans,
            "y = %d ÷ (%d) = %s。" % (k, x, correct), "", "反比例函数")

# 13) 勾股定理求斜边
for a, b in [(5, 12), (8, 15), (9, 12), (12, 16), (7, 24), (20, 21)]:
    c = int((a * a + b * b) ** 0.5)
    opts, ans = shuffle_opts(str(c), [str(a + b), str(c + 1), str(c - 1), str(c + 2)])
    if opts:
        add("勾股定理", "直角三角形的两条直角边为 %d 和 %d，斜边为？" % (a, b), opts, ans,
            "斜边 = √(%d² + %d²) = √%d = %d。" % (a, b, a * a + b * b, c), "8a", "第一章 勾股定理")

data["questions"] = existing + new_qs

# validate
bad = 0
seen_q = set()
for q in data["questions"]:
    if q["q"] in seen_q:
        print("DUP:", q["q"]); bad += 1
    seen_q.add(q["q"])
    if len(q["options"]) != 4 or len(set(q["options"])) != 4 or not (0 <= q["answer"] < 4):
        print("BAD:", q["q"], q["options"], q["answer"]); bad += 1
print("added", len(new_qs), "total", len(data["questions"]), "bad", bad)
json.dump(data, io.open(PATH, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
