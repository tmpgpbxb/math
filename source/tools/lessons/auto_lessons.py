# -*- coding: utf-8 -*-
"""Auto-generate per-课时 storyboards (one video per textbook section) from:
  - textbook section text (OCR): knowledge key points + examples (例/解)
  - question bank (secure_plain/problems.json): interactive quiz + after-class practice
Then render with make_lessons.build_video/build_pptx (same TTS + PIL + ffmpeg pipeline).

Usage:
  python auto_lessons.py --dry 7a          # just print/save storyboards for review
  python auto_lessons.py --build 7a        # render videos+PPT for all sections of 7a
  python auto_lessons.py --build 7a-s01 7a-s02
"""
import os, sys, json, re, time

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import make_lessons as ML
from lessons_data import LESSONS as HAND_LESSONS, UNITS as HAND_UNITS

ROOT = r"E:\goupibxb"
CUR = os.path.join(HERE, "curriculum.json")
BANK = os.path.join(ROOT, "mathapp", "content", "secure_plain", "problems.json")
STORY_OUT = os.path.join(HERE, "auto_storyboards.json")
SITE = os.path.join(ROOT, "mathapp", "site")

COLOR_BY_BOOK = {"7a": "green", "7b": "blue", "8a": "green", "8b": "yellow", "9a": "orange", "9b": "purple"}

STOP = set("的 与 及 和 运算 认识 探索 初步 用 与 关系 性质 应用 解法 意义 表示 计算 条件 认识 感受 进一步 世界 丰富 变化 数据 收集 整理 简单 基本 图形 现实 变量 之间 可能性 频率 稳定性 等可能 事件 概率 轴对称 性质 三角形 全等 条件 利用 测距离 特殊化 转化 归纳 直观 分析 问题 解决 策略 回顾 思考".split())


def load_cur():
    return json.load(open(CUR, encoding="utf-8"))


def load_bank():
    d = json.load(open(BANK, encoding="utf-8"))
    return d["questions"]


def load_knowledge():
    d = json.load(open(os.path.join(ROOT, "mathapp", "site", "data", "knowledge.json"), encoding="utf-8"))
    m = {}
    for g in d.get("grades", []):
        for ch in g.get("chapters", []):
            m[(g.get("key"), ch.get("title"))] = ch.get("content", "")
    return m


def clean(t):
    t = t.replace("（图", "（").replace("(图", "(")
    t = re.sub(r"（[^）]*图[^）]*）", "", t)
    t = re.sub(r"如图\s*[\d\-—]*", "", t)
    return t.strip()


HINTS = {
    "加减": ["加法", "减法", "加", "减", "+", "-"], "乘除": ["乘法", "除法", "乘", "除", "×", "÷"],
    "乘方": ["乘方", "²", "³", "⁴", "幂", "次方", "科学记数法"], "混合": ["混合", "+", "×"],
    "方程": ["方程", "解方程", "x="], "应用": ["应用", "多少", "求"], "角": ["角", "°", "度"],
    "线段": ["线段", "直线", "射线", "中点", "长度"], "平行": ["平行", "同位角", "内错角", "同旁内角"],
    "三角形": ["三角形", "△", "内角", "外角"], "全等": ["全等", "SSS", "SAS", "ASA", "AAS", "HL"],
    "勾股": ["勾股", "直角", "斜边", "平方"], "实数": ["实数", "平方根", "立方根", "根号", "√", "无理数"],
    "坐标": ["坐标", "象限", "点"], "函数": ["函数", "y=", "一次函数", "正比例"], "方程组": ["方程组", "二元一次"],
    "数据": ["数据", "平均", "中位", "众数", "方差", "统计"], "概率": ["概率", "可能", "随机"],
    "轴对称": ["轴对称", "对称轴", "对称"], "因式": ["因式", "分解", "公因式"], "分式": ["分式", "分式方程"],
    "不等式": ["不等式", "解集", "≤", "≥"], "圆": ["圆", "半径", "弧", "圆周角", "圆心角", "切线"],
    "相似": ["相似", "比例", "位似"], "投影": ["投影", "视图", "主视图", "俯视图"], "二次": ["二次函数", "抛物线", "顶点", "对称轴"],
    "统计": ["统计", "样本", "调查", "扇形", "频数"], "证明": ["证明", "命题", "定理", "反例"],
    "位置": ["位置", "坐标", "有序数对"], "菱形": ["菱形", "矩形", "正方形", "平行四边形"],
    "有理数": ["正数", "负数", "相反数", "绝对值", "数轴", "有理数", "整数", "分数"],
    "立体": ["立体", "平面", "展开", "折叠", "截面", "视图", "几何体"],
    "平面图形": ["展开", "折叠", "截面", "视图", "几何体", "多边形", "圆"],
    "收集": ["收集", "调查", "普查", "抽样", "样本", "总体", "个体"],
    "整理": ["整理", "统计图", "扇形", "条形", "折线", "频数"],
    "表示": ["表示", "统计图", "扇形", "条形", "折线", "频数"],
    "确定": ["确定", "位置", "有序数对"], "定义": ["定义", "命题", "条件", "结论", "真命题", "假命题"],
    "等可能": ["等可能", "概率"], "感受": ["可能", "不可能", "必然"], "频率": ["频率", "稳定", "估计"],
    "轴对称": ["轴对称", "对称轴", "对称", "等腰", "等边"], "简单": ["简单", "对称图形"],
    "变量": ["变量", "自变量", "因变量", "关系式", "图象", "表格"],
    "现实": ["变量", "自变量", "因变量"], "三角形": ["三角形", "△", "内角", "外角", "三边", "中线", "高"],
    "全等": ["全等", "SSS", "SAS", "ASA", "AAS", "HL"], "探索": ["探索", "条件", "判定"],
    "利用": ["利用", "全等", "测量", "距离"], "概率": ["概率", "可能", "随机", "等可能"],
    "相似": ["相似", "比例", "位似", "成比例"], "图形": ["图形", "相似", "平移", "旋转", "轴对称"],
    "投影": ["投影", "视图", "主视图", "俯视图", "左视图"], "视图": ["投影", "视图", "主视图", "俯视图"],
    "二次函数": ["二次函数", "抛物线", "顶点", "对称轴"], "函数": ["函数", "y=", "一次函数", "正比例", "反比例"],
    "圆": ["圆", "半径", "弧", "圆周角", "圆心角", "切线", "垂径", "弦"],
    "统计": ["统计", "样本", "调查", "扇形", "频数", "频率"],
    "证明": ["证明", "命题", "定理", "反例"], "勾股": ["勾股", "直角", "斜边", "平方"],
    "除法": ["除法", "÷", "除以", "商"], "幂": ["幂", "底数", "指数", "乘方"],
    "公式": ["平方差", "完全平方", "公式"], "测量": ["测量", "距离", "全等"],
    "表格": ["表格", "自变量", "因变量"], "关系式": ["关系式", "y=", "自变量", "因变量"],
    "图象": ["图象", "图像", "自变量", "因变量"], "全等三角形": ["全等", "SSS", "SAS", "ASA", "AAS", "HL"],
    "三角形全等": ["全等", "SSS", "SAS", "ASA", "AAS", "HL"], "轴对称图形": ["轴对称", "对称轴", "等腰", "等边"],
    "频率": ["频率", "稳定", "估计"], "可能性": ["可能", "不可能", "必然"],
    "垂径": ["垂径", "弦", "圆心到", "距离", "平分弦", "弓形"],
    "切线长": ["切线长", "切线", "PA", "PB", "外一点"],
    "确定圆": ["确定圆", "不在同一条直线", "外接圆", "三个点"],
    "内接": ["内接", "正多边形", "正六边形", "正三角形", "中心角", "边心距"],
    "弧长": ["弧长", "扇形", "面积", "圆心角"],
    "圆周角": ["圆周角", "圆心角", "同弧", "所对"],
    "位置关系": ["切线", "相切", "相离", "相交", "位置关系", "圆心到"],
    "锐角三角": ["sin", "cos", "tan", "正弦", "余弦", "正切", "锐角", "三角"],
    "解直角": ["解直角", "斜边", "仰角", "俯角", "坡度", "三角"],
    "测高": ["测高", "仰角", "高度", "测量", "塔"],
    "待定系数": ["表达式", "经过", "待定系数", "顶点", "对称轴"],
}


def tokens(title):
    # drop leading "1 " and generic words; keep chunks + section topic hints
    t = re.sub(r"^\d+\s*", "", title)
    t = re.sub(r"[（(].*?[）)]", "", t)
    parts = re.split(r"[、，,与和及/的\s]+", t)
    out = []
    for p in parts:
        p = p.strip()
        if len(p) >= 2 and p not in STOP:
            out.append(p[:6])
    if not out:
        out = [t[:4]]
    for k, hs in HINTS.items():
        if k in t:
            out.extend(hs)
    if "加减" in t:
        out.extend(["加", "减"])
    if "乘除" in t:
        out.extend(["乘", "除"])
    if "乘方" in t:
        out.extend(["乘方", "幂", "科学记数法"])
    return out


def good_sentence(s):
    s = clean(s)
    s = re.sub(r"^[（(]?\d+[）)、.]\s*", "", s).strip()
    if len(s) < 10 or len(s) > 58:
        return None
    if any(x in s for x in ("？", "?", "如图", "图1", "图2", "图3", "图4", "图5", "同伴", "交流", "请", "你能", "思考", "议一议", "做一做", "尝试", "解：", "解:", "答案", "填", "统计表")):
        return None
    if s.count("=") >= 2 or s.count("|") >= 2:
        return None
    if re.search(r"图\s*\d", s):
        return None
    if s.startswith("例"):
        return None
    if re.match(r"^\d+\s+[\u4e00-\u9fff]", s):
        return None
    if s.startswith("（提示") or s.startswith("(提示"):
        return None
    zh = sum(1 for ch in s if "\u4e00" <= ch <= "\u9fff")
    if zh < len(s) * 0.45:
        return None
    if s.count("，") + s.count("、") > 7:
        return None
    return s


def split_sents(txt):
    out = []
    for ln in re.split(r"[\n。；;]", txt):
        s = good_sentence(ln)
        if s:
            out.append(s)
    return out


def extract_points(text, maxn=3, chapter_content="", title=""):
    """Prefer section-specific definition/property sentences (matched to the section title),
    then chapter summary."""
    tt = tokens(title) if title else []
    body = text
    for cut in ("随堂练习", "习题", "做一做", "尝试·交流", "尝试·思考", "思考·交流"):
        i = body.find(cut)
        if i > 120:
            body = body[:i]
    m = re.search(r"例\s*\d+", body)
    if m and m.start() > 80:
        body = body[:m.start()]
    sec_sents = split_sents(body)
    all_sents = split_sents(text)
    kb_sents = split_sents(chapter_content)
    KEY = ("叫做", "叫作", "称为", "定义", "性质", "公式", "法则", "定义", "规定", "记作", "表示", "等于", "是", "有", "可以", "不能", "必须", "步骤", "方法", "意义", "组成", "分为", "相加", "相减", "相乘", "相除", "符号", "绝对值", "同号", "异号", "数轴", "相反数", "倒数", "乘方", "幂", "系数", "次数", "同类项", "方程", "解", "三角形", "角", "线段", "平行", "垂直", "全等", "相似", "函数", "坐标", "概率", "统计", "圆", "勾股", "平方根", "实数", "因式", "分式", "对称", "旋转", "平移", "投影", "视图", "判别式", "根")
    res, seen = [], set()
    def add(s):
        if s in seen:
            return
        seen.add(s); res.append(s)
    def rank(sents):
        scored = []
        for idx, s in enumerate(sents):
            sc = 0
            if any(t and t in s for t in tt):
                sc += 3
            if any(w in s for w in KEY):
                sc += 1
            if sc > 0:
                scored.append((sc, -idx, s))
        scored.sort(reverse=True)
        return [s for _, _, s in scored]
    for s in rank(sec_sents):
        add(s)
        if len(res) >= maxn:
            break
    if len(res) < maxn:
        for s in rank(all_sents):
            add(s)
            if len(res) >= maxn:
                break
    if len(res) < 2:
        for s in kb_sents:
            add(s)
            if len(res) >= 2:
                break
    if not res:
        res = ["本节要点：" + re.sub(r"^\d+\s*", "", text.strip().splitlines()[0] if text.strip() else "课时")]
    return res[:maxn]


def extract_examples(text, maxn=2):
    """Extract textbook 例N ... 解 ... blocks (skip figure-heavy ones)."""
    body = text
    idx = [m.start() for m in re.finditer(r"例\s*\d+", body)]
    out = []
    for k, st in enumerate(idx):
        en = idx[k + 1] if k + 1 < len(idx) else len(body)
        for cut in ("随堂练习", "做一做", "议一议", "想一想", "尝试·思考", "尝试·交流", "观察·思考", "习题"):
            j = body.find(cut, st)
            if j > 0:
                en = min(en, j)
        blk = body[st:en].strip()
        if len(blk) < 12:
            continue
        m = re.search(r"\n?\s*解[：:]?", blk)
        if not m:
            continue
        q = blk[:m.start()].strip()
        sol = blk[m.end():].strip()
        q = re.sub(r"^例\s*\d+\s*", "", q).strip()
        q = clean(re.sub(r"\s+", " ", q))
        if not q or len(q) > 80 or any(x in q for x in ("如图", "图1", "图2", "图 1", "图 2", "（图", "(图")):
            continue
        sol = re.sub(r"\s+", " ", clean(sol))[:180]
        if not sol:
            continue
        chunks = re.split(r"(?<=[。；;])", sol)
        steps = []
        for c in chunks:
            c = c.strip()
            if len(c) < 2:
                continue
            if any(x in c for x in ("？", "?", "想法", "依据", "交流", "思考")):
                continue
            if len(c) > 38:
                c = c[:36] + "…"
            steps.append(c)
            if len(steps) >= 2:
                break
        if not steps:
            continue
        ans = ""
        for c in reversed(steps):
            if "=" in c:
                # take text after the last '='
                tail = c.split("=")[-1].strip("。；; ")
                if 0 < len(tail) <= 24 and "（" not in tail[:2]:
                    ans = tail
                else:
                    ans = c
                break
        if not ans:
            ans = steps[-1]
        ans = re.sub(r"^(所以|因此|即|故)\s*", "", ans).strip("。；; ")
        ans = re.sub(r"^[（(]?\d+[）)、.]\s*", "", ans)
        if len(ans) > 28:
            ans = ans[:26] + "…"
        out.append({"q": q, "steps": steps, "answer": ans or steps[-1][:26]})
        if len(out) >= maxn:
            break
    return out


def pick_questions(bank, book_key, chapter_title, sec_title, used, need_choice=1, need_fill=2):
    toks = tokens(sec_title)
    exact = [q for q in bank if q.get("book") == book_key and q.get("chapter") == chapter_title]
    # TOC and bank chapter numbers/names can differ (9a TOC 第三章 图形的相似 vs bank 第四章 图形的相似;
    # 9a TOC 第六章 概率 vs bank 第三章 概率). Match by distinctive title keywords, not just chapter number,
    # so we never pull an unrelated chapter that happens to share the same number.
    def _rest(t):
        r = re.sub(r"^第[一二三四五六七八九十]+章\s*", "", t or "")
        r = r.replace("图形的", "").replace("及其应用", "").replace("的", "")
        parts = [p for p in re.split(r"[与和、（）()]", r) if len(p) >= 2]
        return r, parts
    _, keys = _rest(chapter_title)
    prefix_pool = []
    if keys:
        for q in bank:
            if q.get("book") != book_key:
                continue
            qr, _ = _rest(q.get("chapter", ""))
            if any(k in qr for k in keys):
                prefix_pool.append(q)
    pool = list(exact)
    seen_ids = set(q["id"] for q in pool)
    for q in prefix_pool:
        if q["id"] not in seen_ids:
            pool.append(q); seen_ids.add(q["id"])
    if not pool:
        pool = [q for q in bank if q.get("book") == book_key]
    # small chapter (e.g. 8b 第一章 三角形的证明 only 3 bank items): borrow related chapters
    if len(pool) < 10:
        if "三角形" in chapter_title or any("三角形" in x for x in (sec_title,)):
            for q in bank:
                if q.get("book") in ("7b", "8a") and ("三角形" in q.get("chapter", "") or "勾股" in q.get("chapter", "")):
                    if q["id"] not in seen_ids:
                        pool.append(q); seen_ids.add(q["id"])
        if "平移" in chapter_title or "旋转" in chapter_title:
            for q in bank:
                if q.get("book") in ("8a", "7b") and ("坐标" in q.get("chapter", "") or "轴对称" in q.get("chapter", "")):
                    if q["id"] not in seen_ids:
                        pool.append(q); seen_ids.add(q["id"])
        # topic aliases: TOC chapter numbers/names differ from the bank (9a 相似=bank 图形的相似;
        # 概率; 二次函数; 投影与视图). Borrow chapters whose title/topic shares the topic keyword.
        aliases = []
        for kw in ("相似", "概率", "投影", "视图"):
            if kw in chapter_title: aliases.append(kw)
        if "二次函数" in chapter_title or "一元二次方程" in chapter_title:
            aliases += ["二次函数", "一元二次方程", "一次函数", "反比例函数"]
        if "特殊平行四边形" in chapter_title:
            aliases += ["平行四边形", "菱形", "矩形", "正方形"]
        if aliases:
            for q in bank:
                blob = q.get("chapter", "") + "|" + q.get("topic", "")
                if any(k in blob for k in aliases):
                    if q["id"] not in seen_ids:
                        pool.append(q); seen_ids.add(q["id"])

    small = len(pool) <= 8
    local = set()

    def score(q):
        s = 0
        blob = (q.get("q", "") + " " + q.get("answerText", "") + " " + q.get("topic", "") + " " + q.get("explain", ""))
        for t in toks:
            if t in blob:
                s += 4
        qq = q.get("q", "")
        st = sec_title
        if "加减" in st:
            if ("+" in qq or "−" in qq or "-" in qq) and "×" not in qq and "÷" not in qq:
                s += 6
            if "×" in qq or "÷" in qq:
                s -= 4
        if "乘除" in st:
            if "×" in qq or "÷" in qq or "·" in qq:
                s += 6
            if ("+" in qq or "−" in qq) and "×" not in qq and "÷" not in qq:
                s -= 3
        if "乘方" in st:
            if any(x in qq for x in ("²", "³", "⁴", "^", "幂", "次方")):
                s += 7
        if "混合" in st:
            if sum(1 for x in ("+", "−", "-", "×", "÷") if x in qq) >= 2:
                s += 5
        if q.get("curated"):
            s += 2
        if q.get("difficulty") == 2:
            s += 1
        return s

    def ok(q, typ):
        if typ == "choice":
            opts = q.get("options") or []
            return (len(q.get("q", "")) <= 55 and len(opts) in (2, 3, 4)
                    and all(len(str(o)) <= 22 for o in opts))
        return len(q.get("q", "")) <= 40 and 0 < len(q.get("answerText", "")) <= 28

    def take(typ, n):
        out = []
        cand = [q for q in pool if q.get("type") == typ and q.get("id") not in local and (small or q.get("id") not in used) and ok(q, typ)]
        if not cand:
            cand = [q for q in pool if q.get("type") == typ and q.get("id") not in local and (small or q.get("id") not in used)]
        if not cand:
            cand = [q for q in pool if q.get("type") == typ and ok(q, typ) and q.get("id") not in local]
        if not cand and typ == "choice":
            cand = [q for q in bank if q.get("book") == book_key and q.get("type") == "choice"
                    and q.get("id") not in local and (small or q.get("id") not in used) and ok(q, typ)]
            if not cand:
                cand = [q for q in bank if q.get("book") == book_key and q.get("type") == "choice"
                        and q.get("id") not in local and ok(q, typ)]
        scored = [q for q in cand if score(q) > 0]
        if scored:
            cand = scored
        cand.sort(key=lambda q: (-score(q), 0 if q.get("curated") else 1, q.get("id", 0)))
        for q in cand:
            if len(out) >= n:
                break
            if any(q.get("q") == x.get("q") for x in out):
                continue
            out.append(q)
            local.add(q.get("id"))
            if not small:
                used.add(q.get("id"))
        return out

    return take("choice", need_choice), take("fill", need_fill), take("choice", 2)


def fill_to_example(q):
    ex = q.get("explain", "") or ("正确答案：" + q.get("answerText", ""))
    ex = re.sub(r"\s+", " ", ex).strip()
    steps = []
    for c in re.split(r"(?<=[。；;])", ex)[:2]:
        c = c.strip()
        if len(c) > 0:
            steps.append(c[:38] + ("…" if len(c) > 38 else ""))
    if not steps:
        steps = ["答案是：" + q.get("answerText", "")]
    return {"q": q.get("q", ""), "steps": steps, "answer": (q.get("answerText", "") or "见解析")[:28]}


def make_storyboard(book, chapter, sec, bank, used, kb):
    sec_title = sec["title"].replace("…", "").replace("*", "").strip()
    text = sec.get("text", "")
    sid = sec["id"]; seq = sec["seq"]
    pts = extract_points(text, 3, kb.get((book["key"], chapter["title"]), ""), sec_title)
    examples = extract_examples(text, 2)
    choices, fills, extra_choices = pick_questions(bank, book["key"], chapter["title"], sec_title, used, 1, 2)
    # fallback example from chapter bank if the textbook section has no 例
    stems = set()
    if not examples:
        if fills:
            examples = [fill_to_example(fills[0])]
            stems.add(fills[0].get("q", ""))
        elif extra_choices:
            examples = [fill_to_example(extra_choices[0])]
            stems.add(extra_choices[0].get("q", ""))
    for ex in examples:
        stems.add(ex["q"])
    slides = []
    grade = book["grade"]
    tag = grade + " · " + chapter["title"]
    slides.append({"kind": "title", "sec": "知识讲解", "tag": tag, "title": sec_title,
                   "lines": [chapter["title"], "一个课时 · 一个视频", "知识讲解 + 例题 + 互动 + 课后练习"],
                   "narration": "同学们好，欢迎来到狗屁数学。今天我们学习%s，%s的第 %d 节：%s。" % (grade, chapter["title"], sec["index"], sec_title)})
    slides.append({"kind": "anim", "anim": "keypoints", "sec": "知识讲解", "title": "知识要点",
                   "lines": pts, "params": {"lines": pts},
                   "narration": "先看本节的知识要点。" + "；".join(pts) + "。"})
    if examples:
        ex = examples[0]
        slides.append({"kind": "example", "sec": "例题精讲", "label": "例题 1", "q": ex["q"],
                       "steps": ex["steps"], "answer": ex["answer"],
                       "narration": "例题一：" + ex["q"] + "。" + "".join(ex["steps"][:2])})
    if choices:
        q = choices[0]
        for cand in choices:
            if cand.get("q", "") not in stems:
                q = cand
                break
        stems.add(q.get("q", ""))
        slides.append({"kind": "quiz", "sec": "互动", "q": q.get("q", ""),
                       "options": q.get("options", []), "answer": q.get("answer", 0),
                       "explain": q.get("explain", "") or ("正确答案：" + q.get("answerText", "")),
                       "narration": "互动题：" + q.get("q", "") + "。暂停视频，选出你的答案。"})
    if len(examples) > 1:
        ex = examples[1]
        slides.append({"kind": "example", "sec": "例题精讲", "label": "例题 2", "q": ex["q"],
                       "steps": ex["steps"], "answer": ex["answer"],
                       "narration": "例题二：" + ex["q"] + "。" + "".join(ex["steps"][:2])})
    items = []
    concept = any(k in sec_title for k in ("认识", "感受", "丰富", "生活", "立体", "平面", "收集", "整理", "表示", "确定", "定义", "证明", "可能性", "频率", "等可能", "变量", "关系", "位置", "轴对称", "投影", "视图", "图形", "统计", "概率"))
    order = []
    if concept:
        order = [(q, "c") for q in extra_choices] + [(q, "f") for q in fills[:2]]
    else:
        order = [(q, "f") for q in fills[:2]] + [(q, "c") for q in extra_choices]
    for q, _t in order:
        if len(items) >= 2:
            break
        if q.get("q", "") in stems:
            continue
        items.append({"q": q.get("q", ""), "a": q.get("answerText", "")})
    if not items:
        for q in extra_choices + choices:
            if q.get("q", "") in stems:
                continue
            items.append({"q": q.get("q", ""), "a": q.get("answerText", "")})
            break
    if not items:
        for q in extra_choices + choices:
            items.append({"q": q.get("q", ""), "a": q.get("answerText", "")})
            break
    if items:
        slides.append({"kind": "practice", "sec": "课后练习", "label": "课后练习", "items": items,
                       "narration": "课后练习。" + "".join("第%d题，%s，答案是%s。" % (i + 1, it["q"], it["a"]) for i, it in enumerate(items))})
    slides.append({"kind": "summary", "sec": "小结", "title": "本节小结",
                   "lines": pts[:3] if pts else ["完成本节学习"], "narration": "最后小结。" + "；".join(pts[:3]) + "。我们下节课见！"})
    return {"id": sid, "title": sec_title, "grade": grade, "chapter": chapter["title"],
            "subtitle": "第 %d 节 · 一个课时一个视频" % sec["index"],
            "desc": "知识要点 %d 条 · 例题 %d 道 · 课后练习 %d 道 · 互动题 %d 道" % (len(pts), len(examples), len(items), len(choices)),
            "color": COLOR_BY_BOOK.get(book["key"], "green"), "xp": 20,
            "url": "videos/lesson-%s.mp4" % sid, "ppt": "pptx/lesson-%s.pptx" % sid,
            "poster": "videos/lesson-%s.jpg" % sid,
            "slides": slides}


def build_all(key):
    cur = load_cur()
    bank = load_bank()
    kb = load_knowledge()
    out = []
    for book in cur:
        if book["key"] != key:
            continue
        used = set()
        for ch in book["chapters"]:
            for sec in ch["sections"]:
                sb = make_storyboard(book, ch, sec, bank, used, kb)
                out.append(sb)
    return out


def main():
    args = sys.argv[1:]
    if not args:
        print("usage: auto_lessons.py --dry 7a | --build 7a | --build 7a-s01 ...")
        return
    mode = args[0]
    keys = args[1:]
    if mode == "--dry":
        all_sb = {}
        for k in keys:
            for sb in build_all(k):
                all_sb[sb["id"]] = sb
        prev = {}
        if os.path.exists(STORY_OUT):
            try:
                prev = json.load(open(STORY_OUT, encoding="utf-8"))
            except Exception:
                prev = {}
        prev.update(all_sb)
        json.dump(prev, open(STORY_OUT, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
        for sid, sb in all_sb.items():
            print(sid, sb["title"], "| slides", len(sb["slides"]))
            for sl in sb["slides"]:
                if sl["kind"] == "example":
                    print("    EX:", sl["q"][:60], "| steps", len(sl["steps"]), "| ans", sl["answer"][:24])
                elif sl["kind"] == "quiz":
                    print("    QZ:", sl["q"][:60], sl["options"][:4], "ans", sl["answer"])
                elif sl["kind"] == "practice":
                    print("    PR:", [(x["q"][:28], x["a"][:16]) for x in sl["items"]])
                elif sl["kind"] == "anim":
                    print("    KP:", [x[:36] for x in sl["lines"]])
        print("storyboards saved:", len(all_sb))
    elif mode == "--build":
        want = set(keys)
        sbs = []
        for k in ("7a", "7b", "8a", "8b", "9a", "9b"):
            for sb in build_all(k):
                if sb["id"] in want or k in want:
                    sbs.append(sb)
        for sb in sbs:
            print("== build", sb["id"], sb["title"], flush=True)
            lesson = dict(sb)
            durs, timeline, sections, quizzes, total = ML.build_timeline(lesson)
            vid = ML.build_video(lesson, durs, timeline)
            poster = ML.build_poster(lesson)
            ppt = ML.build_pptx(lesson, timeline, sections, quizzes)
            print("   %.1fs video %.1fMB ppt %s" % (total, os.path.getsize(vid) / 1048576.0, os.path.basename(ppt)), flush=True)
            sb["duration"] = round(total, 1)
            sb["sections"] = sections
            sb["quizzes"] = quizzes
            sb["desc"] = sb["desc"]
        # save meta
        prev = {}
        if os.path.exists(STORY_OUT):
            try:
                prev = json.load(open(STORY_OUT, encoding="utf-8"))
            except Exception:
                prev = {}
        for sb in sbs:
            prev[sb["id"]] = sb
        json.dump(prev, open(STORY_OUT, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
        print("built", len(sbs))
    elif mode == "--merge":
        # merge auto storyboards (with duration/sections/quizzes) into site lessons.json
        auto = json.load(open(STORY_OUT, encoding="utf-8"))
        cur = load_cur()
        p = os.path.join(SITE, "data", "lessons.json")
        lessons = json.load(open(p, encoding="utf-8"))
        # keep existing non-auto units (handcrafted + review + legacy)
        hand = [x for x in lessons["units"] if x["id"] not in ("7a", "7b", "8a", "8b", "9a", "9b")]
        hand_lessons = {}
        for u in lessons["units"]:
            for l in u["lessons"]:
                if not l["id"].startswith(("7a-s", "7b-s", "8a-s", "8b-s", "9a-s", "9b-s")):
                    hand_lessons.setdefault(u["id"], []).append(l)
        units = []
        for book in cur:
            ls = []
            # handcrafted picks kept in front for their book
            for l in hand_lessons.get(book["key"], []):
                ls.append(l)
            for ch in book["chapters"]:
                for sec in ch["sections"]:
                    sid = sec["id"]
                    sb = auto.get(sid)
                    if not sb:
                        continue
                    x = {k: v for k, v in sb.items() if k != "slides"}
                    x["category"] = book["grade"]
                    ls.append(x)
            units.append({"id": book["key"], "title": book["grade"], "color": COLOR_BY_BOOK.get(book["key"], "green"), "lessons": ls})
        units.extend(hand)
        flat = []
        for u in units:
            for l in u["lessons"]:
                x = dict(l); x["category"] = u["title"]; flat.append(x)
        lessons["units"] = units
        lessons["lessons"] = flat
        json.dump(lessons, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
        print("merged; units", [(u["title"], len(u["lessons"])) for u in units], "total", len(flat))


if __name__ == "__main__":
    main()
