import io
p = r"C:\goupibxb\mathapp\content\make_problems_extra.py"
s = io.open(p, encoding="utf-8").read()

# helper fmt_pi after fmt_num
s = s.replace('''def poly_term(c):''', '''def fmt_pi(v):
    if abs(v - 1) < 1e-9:
        return "π"
    return fmt_num(v) + "π"


def poly_term(c):''')

# explanation sign formatting in 整式
s = s.replace('''        "去括号、合并同类项：x 项系数为 %d - %d = %d，常数项为 %d - (%d) = %d。" % (a, c, a - c, b, d, b - d),''',
'''        "去括号、合并同类项：x 项系数为 %d - (%d) = %d，常数项为 %d - (%d) = %d。" % (a, c, a - c, b, d, b - d),''')

# 一元二次方程 roots nonzero + semantic distinct options + skip duplicate
old = '''for _ in range(5):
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
        "9a", "第二章 一元二次方程")'''
new = '''rpool = [-6, -5, -4, -3, -2, -1, 1, 2, 3, 4, 5, 6]
for _ in range(5):
    r1, r2 = rng.sample(rpool, 2)
    s = -(r1 + r2)
    prod = r1 * r2
    if s == -5 and prod == 6:
        r1, r2 = rng.sample([v for v in rpool if v not in (2, 3)], 2)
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
    target = tuple(sorted((r1, r2)))
    cand_pairs = [(-r1, -r2), (r1 + 1, r2 - 1), (r1 - 1, r2 + 1), (r1 + 2, r2 - 2), (r1 + r2, prod)]
    cands = []
    for a, b in cand_pairs:
        if a == b or tuple(sorted((a, b))) == target:
            continue
        cands.append("x = %d 或 x = %d" % (a, b))
    opts, ans = shuffle_opts(correct, cands)
    if not opts:
        continue
    add("一元二次方程", q, opts, ans,
        "因式分解得 %s%s = 0，所以 x = %d 或 x = %d。" % (factor_str(-r1), factor_str(-r2), r1, r2),
        "9a", "第二章 一元二次方程")'''
if old in s:
    s = s.replace(old, new)
    print("quad generator replaced")
else:
    print("MISS quad generator")

# arc / sector use fmt_pi
s = s.replace('''    l = n * r / 180.0
    correct = (fmt_num(l) + "π")
    cands = [fmt_num(l * 2) + "π", fmt_num(l / 2) + "π", fmt_num(n * r * r / 360.0) + "π", fmt_num(l + 1) + "π"]''',
'''    l = n * r / 180.0
    correct = fmt_pi(l)
    cands = [fmt_pi(l * 2), fmt_pi(l / 2), fmt_pi(n * r * r / 360.0), fmt_pi(l + 1)]''')
s = s.replace('''        "弧长 l = nπR/180 = %d × π × %d / 180 = %sπ。" % (n, r, fmt_num(l)), "9b", "第三章 圆")''',
'''        "弧长 l = nπR/180 = %d × π × %d / 180 = %s。" % (n, r, fmt_pi(l)), "9b", "第三章 圆")''')
s = s.replace('''    s = n * r * r / 360.0
    correct = fmt_num(s) + "π"
    cands = [fmt_num(s * 2) + "π", fmt_num(s / 2) + "π", fmt_num(n * r / 180.0) + "π", fmt_num(s + 2) + "π"]''',
'''    s = n * r * r / 360.0
    correct = fmt_pi(s)
    cands = [fmt_pi(s * 2), fmt_pi(s / 2), fmt_pi(n * r / 180.0), fmt_pi(s + 2)]''')
s = s.replace('''        "S = nπR²/360 = %d × π × %d / 360 = %sπ。" % (n, r * r, fmt_num(s)), "9b", "第三章 圆")''',
'''        "S = nπR²/360 = %d × π × %d / 360 = %s。" % (n, r * r, fmt_pi(s)), "9b", "第三章 圆")''')
io.open(p, "w", encoding="utf-8", newline="\n").write(s)
print("written")
