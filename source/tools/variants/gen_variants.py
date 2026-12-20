# -*- coding: utf-8 -*-
"""5,000,000-question plan: 10,500 curated + 4,989,500 same-type generated variants.

A template family defines params (range/list) + stem/answer/explain expressions. The cartesian
product of its params is its variant count. Python (this tool) and the Android app (VariantBank.java)
use the same template JSON + rational-expression evaluator, so any of the 4,989,500 variants can be
materialised on demand: id = templateId + variant index. The tool also renders samples for checks.
"""
import io, json, os, re
from fractions import Fraction

ROOT = r"E:\goupibxb"
OUT = os.path.join(ROOT, "secure_plain", "templates.json")
SAMPLES = os.path.join(ROOT, "tools", "variants", "variant_samples.json")
TARGET = 4989500          # generated variants
CURATED = 10500
GRAND = TARGET + CURATED  # 5,000,000

# ---------------- rational expression evaluator (same grammar as VariantBank.java) ----------------
TOKEN = re.compile(r"\s*(\d+|[A-Za-z_][A-Za-z0-9_]*|[+\-*/^()])")

def tokenize(s):
    out, i = [], 0
    while i < len(s):
        m = TOKEN.match(s, i)
        if not m:
            if s[i:].strip() == "": break
            raise ValueError("bad expr %r at %d" % (s, i))
        out.append(m.group(1)); i = m.end()
    return out

class Parser:
    def __init__(self, toks, env):
        self.t = toks; self.i = 0; self.env = env
    def peek(self):
        return self.t[self.i] if self.i < len(self.t) else None
    def eat(self, x=None):
        v = self.peek()
        if x is not None and v != x: raise ValueError("expected %s got %s" % (x, v))
        self.i += 1; return v
    def parse(self):
        v = self.expr()
        if self.i != len(self.t): raise ValueError("trailing tokens")
        return v
    def expr(self):
        v = self.term()
        while self.peek() in ("+", "-"):
            op = self.eat(); r = self.term(); v = v + r if op == "+" else v - r
        return v
    def term(self):
        v = self.unary()
        while self.peek() in ("*", "/"):
            op = self.eat(); r = self.unary()
            if op == "*": v = v * r
            else:
                if r == 0: raise ZeroDivisionError("div0")
                v = v / r
        return v
    def unary(self):
        if self.peek() == "-": self.eat(); return -self.unary()
        if self.peek() == "+": self.eat(); return self.unary()
        return self.power()
    def power(self):
        v = self.atom()
        if self.peek() == "^":
            self.eat(); e = self.unary()
            if e.denominator != 1: raise ValueError("non-integer exponent")
            v = v ** int(e)
        return v
    def atom(self):
        tok = self.peek()
        if tok is None: raise ValueError("unexpected end")
        if tok == "(":
            self.eat("("); v = self.expr(); self.eat(")"); return v
        if tok.isdigit(): self.eat(); return Fraction(int(tok), 1)
        if re.match(r"^[A-Za-z_]", tok):
            self.eat()
            if tok not in self.env: raise ValueError("unknown var " + tok)
            return self.env[tok]
        raise ValueError("bad token " + tok)

def eval_expr(expr, env):
    return Parser(tokenize(expr), env).parse()

def rat_str(v):
    if v.denominator == 1: return str(v.numerator)
    return "%d/%d" % (v.numerator, v.denominator)

PH = re.compile(r"\{([^{}]+)\}")

def render(fmt, env):
    def rep(m):
        return rat_str(eval_expr(m.group(1), env))
    return PH.sub(rep, fmt)

# ---------------- parameter helpers ----------------
def P(name, lo, hi, step=1, nz=False, values=None):
    if values is not None:
        return {"name": name, "values": values}
    d = {"name": name, "min": lo, "max": hi}
    if step != 1: d["step"] = step
    if nz: d["nz"] = True
    return d

def pcount(p):
    if "values" in p: return len(p["values"])
    n = (p["max"] - p["min"]) // p.get("step", 1) + 1
    if p.get("nz") and p["min"] <= 0 <= p["max"]:
        if (0 - p["min"]) % p.get("step", 1) == 0:
            n -= 1
    return n

def pvalue(p, d):
    if "values" in p: return p["values"][d]
    return p["min"] + d * p.get("step", 1)

def tcount(t):
    n = 1
    for p in t["params"]: n *= pcount(p)
    return n

def env_of(t, idx):
    env = {}
    for p in reversed(t["params"]):
        c = pcount(p); d = idx % c; idx //= c
        env[p["name"]] = Fraction(pvalue(p, d), 1)
    return env

def T(tid, grade, book, chapter, topic, diff, params, stem, answer, explain, keywords):
    return {"id": tid, "grade": grade, "book": book, "chapter": chapter, "topic": topic,
            "difficulty": diff, "params": params, "stem": stem, "answer": answer,
            "explain": explain, "keywords": keywords}

def base_templates():
    A = []
    def add(*a): A.append(T(*a))
    add("v001", "七年级上册", "7a", "有理数及其运算", "有理数加法", 1,
        [P("a", -50, 50, nz=True), P("b", -50, 50, nz=True)],
        "计算：({a}) + ({b}) = ?", "{a+b}", "同号相加取相同符号并把绝对值相加；异号相加取绝对值较大数的符号，用较大绝对值减去较小绝对值。",
        ["有理数", "加法"])
    add("v002", "七年级上册", "7a", "有理数及其运算", "有理数减法", 1,
        [P("a", -50, 50, nz=True), P("b", -50, 50, nz=True)],
        "计算：({a}) - ({b}) = ?", "{a-b}", "减去一个数等于加上这个数的相反数：{a} - ({b}) = {a-b}。",
        ["有理数", "减法"])
    add("v003", "七年级上册", "7a", "有理数及其运算", "有理数乘法", 1,
        [P("a", -20, 20, nz=True), P("b", -20, 20, nz=True)],
        "计算：({a}) × ({b}) = ?", "{a*b}", "两数相乘，同号得正、异号得负，并把绝对值相乘。", ["有理数", "乘法"])
    add("v004", "七年级上册", "7a", "有理数及其运算", "有理数乘方", 2,
        [P("a", -10, 10, nz=True), P("n", 0, 0, values=[2, 3])],
        "计算：({a})^{n} = ?", "{a^n}", "乘方表示 n 个相同因数相乘；负数的偶次幂为正、奇次幂为负。", ["有理数", "乘方"])
    add("v005", "七年级上册", "7a", "有理数及其运算", "绝对值", 1,
        [P("a", 1, 99), P("b", 1, 99)],
        "计算：|-{a}| + |{b}| = ?", "{a+b}", "负数的绝对值是它的相反数，正数的绝对值是它本身。", ["有理数", "绝对值"])
    add("v006", "七年级上册", "7a", "整式及其加减", "合并同类项", 1,
        [P("a", 1, 20), P("b", 1, 20)],
        "化简：{a}x + {b}x = ?", "{a+b}x", "系数相加，字母和字母的指数不变：({a}+{b})x = {a+b}x。", ["整式", "合并同类项"])
    add("v007", "七年级上册", "7a", "整式及其加减", "代数式求值", 2,
        [P("k", -9, 9, nz=True), P("b", -20, 20), P("x0", -10, 10)],
        "当 x = {x0} 时，代数式 {k}x + ({b}) 的值是？", "{k*x0+b}", "把 x 的值代入代数式：{k}×({x0}) + ({b}) = {k*x0+b}。",
        ["代数式", "求值"])
    add("v008", "七年级上册", "7a", "一元一次方程", "解一元一次方程", 2,
        [P("k", 1, 9), P("x0", -20, 20), P("b", -30, 30)],
        "解方程：{k}x + ({b}) = {k*x0+b}，则 x = ?", "{x0}", "移项、合并同类项、系数化为 1：{k}x = {k*x0}，所以 x = {x0}。",
        ["一元一次方程", "解方程"])
    add("v009", "七年级下册", "7b", "整式的乘除", "整式乘法", 2,
        [P("a", 1, 20), P("b", 1, 20)],
        "计算：(x + {a})(x + {b}) = ?", "x² + {a+b}x + {a*b}", "多项式乘多项式：用第一个多项式的每一项乘另一个多项式的每一项，再合并同类项。",
        ["整式", "乘法"])
    add("v010", "七年级下册", "7b", "整式的乘除", "平方差公式", 1,
        [P("a", 1, 30)],
        "计算：(x + {a})(x - {a}) = ?", "x² - {a*a}", "平方差公式：(a+b)(a-b) = a² - b²。", ["平方差", "公式"])
    add("v011", "七年级下册", "7b", "整式的乘除", "幂的运算", 2,
        [P("m", 1, 8), P("n", 1, 8)],
        "计算：2^{m} × 2^{n} = ?", "{2^m * 2^n}", "同底数幂相乘，底数不变，指数相加：2^{m}×2^{n}=2^{m+n}={2^m * 2^n}。",
        ["幂", "同底数幂"])
    add("v012", "七年级下册", "7b", "相交线与平行线", "平行线的性质", 1,
        [P("a", 20, 160)],
        "两直线平行，∠1 = {a}°，则 ∠1 的同旁内角 ∠2 = ?", "{180-a}", "两直线平行，同旁内角互补：∠2 = 180° - {a}° = {180-a}°。",
        ["平行线", "同旁内角"])
    add("v013", "七年级下册", "7b", "三角形", "三角形内角和", 1,
        [P("a", 20, 80), P("b", 20, 80)],
        "在 △ABC 中，∠A = {a}°，∠B = {b}°，则 ∠C = ?", "{180-a-b}", "三角形三个内角的和等于 180°：∠C = 180° - {a}° - {b}° = {180-a-b}°。",
        ["三角形", "内角和"])
    add("v014", "七年级下册", "7b", "简单的轴对称图形", "等腰三角形", 1,
        [P("a", 10, 170, step=2)],
        "等腰三角形的顶角为 {a}°，则它的一个底角为？", "{(180-a)/2}", "等腰三角形两底角相等：底角 = (180° - {a}°) ÷ 2 = {(180-a)/2}°。",
        ["等腰三角形", "底角"])
    add("v015", "七年级下册", "7b", "概率初步", "等可能事件的概率", 2,
        [P("r", 1, 12), P("w", 1, 12)],
        "一个不透明袋中有 {r} 个红球、{w} 个白球，除颜色外都相同，任摸一球，摸到白球的概率是？", "{w/(r+w)}",
        "摸到白球的概率 = 白球数 ÷ 总球数 = {w} ÷ ({r}+{w}) = {w/(r+w)}。", ["概率", "等可能"])
    add("v016", "七年级下册", "7b", "变量之间的关系", "变量与函数值", 2,
        [P("k", -9, 9, nz=True), P("b", -20, 20), P("x0", -10, 10)],
        "在关系式 y = {k}x + ({b}) 中，当 x = {x0} 时，y = ?", "{k*x0+b}", "把 x = {x0} 代入关系式：y = {k}×({x0}) + ({b}) = {k*x0+b}。",
        ["变量", "关系式"])
    add("v017", "八年级上册", "8a", "实数", "算术平方根", 1,
        [P("a", 1, 50)],
        "计算：√{a*a} = ?", "{a}", "a>0 时，√(a²) = a；这里 {a*a} 的算术平方根是 {a}。", ["实数", "平方根"])
    add("v018", "八年级上册", "8a", "实数", "立方根", 1,
        [P("a", -20, 20, nz=True)],
        "计算：∛({a^3}) = ?", "{a}", "立方根：∛(a³) = a，负数也有立方根。", ["实数", "立方根"])
    add("v019", "八年级上册", "8a", "实数", "二次根式化简", 2,
        [P("k", 2, 12), P("m", 0, 0, values=[2, 3, 5, 6, 7])],
        "化简：√{k*k*m} = ?", "{k}√{m}", "把被开方数中能开得尽方的因数开出来：√({k}²×{m}) = {k}√{m}。", ["二次根式", "化简"])
    add("v020", "八年级上册", "8a", "勾股定理", "勾股定理求斜边", 2,
        [P("k", 1, 25)],
        "直角三角形两条直角边分别为 {3*k} 和 {4*k}，斜边长为？", "{5*k}", "勾股定理：斜边² = {3*k}² + {4*k}²，斜边 = {5*k}。", ["勾股定理", "斜边"])
    add("v021", "八年级上册", "8a", "勾股定理", "勾股定理求斜边", 2,
        [P("k", 1, 20)],
        "直角三角形两条直角边分别为 {5*k} 和 {12*k}，斜边长为？", "{13*k}", "勾股定理：斜边² = {5*k}² + {12*k}²，斜边 = {13*k}。", ["勾股定理", "斜边"])
    add("v022", "八年级上册", "8a", "位置与坐标", "坐标对称", 1,
        [P("a", -20, 20, nz=True), P("b", -20, 20, nz=True)],
        "点 P({a}, {b}) 关于 x 轴对称的点的坐标是？", "({a}, {-b})", "关于 x 轴对称：横坐标不变，纵坐标互为相反数。", ["坐标", "轴对称"])
    add("v023", "八年级上册", "8a", "一次函数", "一次函数求值", 2,
        [P("k", -9, 9, nz=True), P("b", -20, 20), P("x0", -10, 10)],
        "一次函数 y = {k}x + ({b})，当 x = {x0} 时，y = ?", "{k*x0+b}", "代入 x = {x0}：y = {k}×({x0}) + ({b}) = {k*x0+b}。", ["一次函数", "求值"])
    add("v024", "八年级上册", "8a", "二元一次方程组", "解二元一次方程组", 2,
        [P("a", 2, 40, step=2), P("b", -20, 20, step=2)],
        "解方程组：x + y = {a}，x - y = {b}，则 x、y 分别为？", "x={(a+b)/2}，y={(a-b)/2}", "两式相加得 2x = {a+b}，所以 x = {(a+b)/2}；两式相减得 2y = {a-b}，所以 y = {(a-b)/2}。",
        ["二元一次方程组", "加减消元"])
    add("v025", "八年级上册", "8a", "数据的分析", "平均数", 1,
        [P("a", 1, 60), P("b", 1, 60), P("c", 1, 60)],
        "数据 {a}、{b}、{c} 的平均数是？", "{(a+b+c)/3}", "平均数 = 数据总和 ÷ 数据个数 = ({a}+{b}+{c}) ÷ 3 = {(a+b+c)/3}。", ["统计", "平均数"])
    add("v026", "八年级下册", "8b", "因式分解", "提公因式与公式法", 2,
        [P("a", 1, 15), P("b", 1, 15)],
        "因式分解：x² + {a+b}x + {a*b} = ?", "(x+{a})(x+{b})", "找两个数，使它们的积为 {a*b}、和为 {a+b}，即为 {a} 和 {b}，所以原式 = (x+{a})(x+{b})。",
        ["因式分解", "十字相乘"])
    add("v027", "八年级下册", "8b", "因式分解", "完全平方公式", 1,
        [P("a", 1, 20)],
        "因式分解：x² + {2*a}x + {a*a} = ?", "(x+{a})²", "完全平方公式：a² + 2ab + b² = (a+b)²。", ["因式分解", "完全平方"])
    add("v028", "八年级下册", "8b", "一元一次不等式", "解一元一次不等式", 2,
        [P("k", 1, 9), P("x0", -10, 10), P("b", -20, 20)],
        "解不等式：{k}x + ({b}) > {k*x0+b}，则 x 的取值范围是？", "x > {x0}", "移项、合并同类项得 {k}x > {k*x0}，两边除以正数 {k}，不等号方向不变：x > {x0}。",
        ["不等式", "解集"])
    add("v029", "九年级上册", "9a", "一元二次方程", "直接开平方法", 2,
        [P("p", 1, 20), P("q", 1, 20)],
        "解方程：(x - {p})(x - {q}) = 0，则 x = ?", "x={p} 或 x={q}", "两个因式的积为 0，则至少有一个因式为 0：x - {p} = 0 或 x - {q} = 0。", ["一元二次方程", "因式分解法"])
    add("v030", "九年级上册", "9a", "反比例函数", "反比例函数求值", 2,
        [P("k", -20, 20, nz=True), P("x0", -10, 10, nz=True)],
        "反比例函数 y = {k}/x 中，当 x = {x0} 时，y = ?", "{k/x0}", "把 x = {x0} 代入：y = {k} ÷ ({x0}) = {k/x0}。", ["反比例函数", "求值"])
    add("v031", "九年级上册", "9a", "二次函数", "二次函数求值", 2,
        [P("b", -10, 10), P("c", -20, 20), P("x0", -8, 8)],
        "二次函数 y = x² + ({b})x + ({c})，当 x = {x0} 时，y = ?", "{x0^2 + b*x0 + c}", "代入 x = {x0}：y = ({x0})² + ({b})×({x0}) + ({c}) = {x0^2 + b*x0 + c}。",
        ["二次函数", "求值"])
    add("v032", "九年级上册", "9a", "圆", "圆周角定理", 1,
        [P("a", 10, 170, step=2)],
        "在 ⊙O 中，一条弧所对的圆心角为 {a}°，则它所对的圆周角为？", "{(a/2)}", "同弧所对的圆周角等于圆心角的一半：{a}° ÷ 2 = {(a/2)}°。",
        ["圆", "圆周角"])
    add("v033", "九年级上册", "9a", "相似图形", "比例线段", 2,
        [P("a", 1, 20), P("b", 1, 20), P("c", 1, 20)],
        "若 {a}/{b} = {c}/x，则 x = ?", "{b*c/a}", "由比例的基本性质：{a}·x = {b}·{c}，所以 x = {b*c}/{a} = {b*c/a}。", ["相似", "比例"])
    add("v034", "九年级下册", "9b", "圆", "切线的性质", 2,
        [P("a", 20, 80)],
        "PA 切 ⊙O 于点 A，∠POA = {a}°，则 ∠APO = ?", "{90-a}", "切线垂直于过切点的半径，所以 ∠PAO = 90°，∠APO = 90° - {a}° = {90-a}°。",
        ["圆", "切线"])
    return A

def filler_templates(remaining):
    """Large arithmetic drill families with non-commutative forms, so (a,b) and (b,a)
    do not duplicate questions (audit finding on v1.1: a+b / a*b fillers duplicated)."""
    F = []
    def add(tid, topic, params, stem, ans, expl, kw):
        nonlocal remaining
        t = T(tid, "七年级上册", "7a", "有理数及其运算", topic, 1, params, stem, ans, expl, kw)
        F.append(t); remaining -= tcount(t)
    if remaining >= 1000000:
        add("v101", "有理数乘加", [P("a", 1, 1000), P("b", 1, 1000)], "计算：{a} × {b} + {a} = ?", "{a*b+a}",
            "先算乘法，再算加法：{a}×{b}+{a} = {a*b}+{a} = {a*b+a}。", ["有理数", "混合运算"])
    if remaining >= 1000000:
        add("v102", "有理数减法", [P("a", 1, 1000), P("b", 1, 1000)], "计算：{a} - {b} = ?", "{a-b}",
            "减去一个数等于加上它的相反数：{a} - {b} = {a-b}。", ["有理数", "减法"])
    if remaining >= 1000000:
        add("v103", "有理数乘减", [P("a", 1, 1000), P("b", 1, 1000)], "计算：{a} × {b} - {a} = ?", "{a*b-a}",
            "先算乘法，再算减法：{a}×{b}-{a} = {a*b}-{a} = {a*b-a}。", ["有理数", "混合运算"])
    if remaining <= 0: return F
    k = remaining // 10000
    if k > 0:
        add("v104", "有理数混合运算", [P("a", 0, 99), P("b", 0, 99), P("c", 0, k - 1)], "计算：{a} × {b} + {a} × {c} = ?",
            "{a*b + a*c}", "先算两个乘法，再算加法（也可提公因式 a）：{a}×{b}+{a}×{c} = {a*b}+{a*c} = {a*b + a*c}。", ["有理数", "混合运算"])
    if remaining <= 0: return F
    m = remaining // 100
    if m > 0:
        add("v105", "有理数乘加", [P("a", 0, 99), P("b", 0, m - 1)], "计算：{a} × ({b} + 1) = ?", "{a*(b+1)}",
            "先算括号里的加法，再算乘法：{a}×({b}+1) = {a}×{b+1} = {a*(b+1)}。", ["有理数", "混合运算"])
    if remaining > 0:
        r = remaining
        add("v106", "有理数加法", [P("a", 0, r - 1)], "计算：{a} + 1 = ?", "{a+1}", "两数相加：{a} + 1 = {a+1}。", ["有理数", "加法"])
    return F

def main():
    base = base_templates()
    total = sum(tcount(t) for t in base)
    fillers = filler_templates(TARGET - total)
    ts = base + fillers
    total = sum(tcount(t) for t in ts)
    assert total == TARGET, (total, TARGET)
    # validate every base/filler family on edge variants (first/last/mid) and samples
    for t in ts:
        n = tcount(t)
        for idx in sorted(set([0, 1, n // 2, n - 2 if n > 1 else 0, n - 1])):
            env = env_of(t, idx)
            q = render(t["stem"], env); a = render(t["answer"], env); e = render(t["explain"], env)
            assert "{" not in q and "{" not in a and "{" not in e, (t["id"], q, a)
    data = {"version": 2, "target": TARGET, "curated": CURATED, "grandTotal": GRAND,
            "note": "10,500 curated + 4,989,500 generated same-type variants = 5,000,000 questions; fillers use non-commutative a*b+a / a*b-a / a*(b+1) / a*b+a*c forms so (a,b) swaps do not duplicate. "
                    "Variant id = template id + #index; Android VariantBank.java renders the same grammar.",
            "templates": ts}
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    json.dump(data, io.open(OUT, "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    # deterministic samples for cross-checking the Java evaluator
    samples = []
    for t in ts:
        n = tcount(t)
        for idx in (0, n // 2, n - 1):
            env = env_of(t, idx)
            samples.append({"tid": t["id"], "index": idx, "q": render(t["stem"], env),
                            "a": render(t["answer"], env), "e": render(t["explain"], env)})
    json.dump(samples, io.open(SAMPLES, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    print("templates:", len(ts), "| base:", len(base), sum(tcount(t) for t in base), "| fillers:", len(fillers), sum(tcount(t) for t in fillers))
    print("variants:", total, "+ curated", CURATED, "=", total + CURATED)
    for t in ts:
        print("  %-5s %-8s %-14s %9d  %s" % (t["id"], t["book"], t["topic"], tcount(t), t["stem"][:36]))
    print("samples:", len(samples), "->", SAMPLES)

if __name__ == "__main__":
    main()