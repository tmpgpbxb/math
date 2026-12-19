# -*- coding: utf-8 -*-
"""OCR cleanup pipeline: traditional->simplified + common misrecognition fixes.
Applies to published data: booktext, bookchapters, exercises, answers."""
import io
import json
import os
import re
import shutil

from opencc import OpenCC

ROOT = r"C:\goupibxb\mathapp\content"
SITE = r"C:\goupibxb\mathapp\site\data"
BACKUP = os.path.join(ROOT, "pre_clean")
os.makedirs(BACKUP, exist_ok=True)
cc = OpenCC("t2s")

STATS = {}


def bump(k, n=1):
    STATS[k] = STATS.get(k, 0) + n


def clean(text):
    if not text:
        return text

    # 1) traditional -> simplified
    t2 = cc.convert(text)
    if t2 != text:
        bump("t2s")
    text = t2

    def rep(pattern, repl, name, flags=0):
        nonlocal text
        new, n = re.subn(pattern, repl, text, flags=flags)
        if n:
            bump(name, n)
            text = new

    # 2) chapter headings / common character confusions
    rep(r"第([一二三四五六七八九十\d]{1,2})[童覃]", r"第\1章", "chapter-zhang")
    rep(r"兀", "元", "wu->yuan")
    rep(r"丿何体", "几何体", "jihe-ti")
    rep(r"丿何", "几何", "jihe")
    rep(r"丿条", "几条", "jitiao")
    rep(r"丿个", "几个", "jige")
    rep(r"丿点", "几点", "jidian")
    rep(r"亠个", "一个", "yige")
    rep(r"习处(\d)", r"习题\1", "xichu->xiti")
    rep(r"厶", "△", "sansi->triangle")
    rep(r"丨", "｜", "shu->bar")
    rep(r"丄", "⊥", "shang->perp")
    rep(r"上圄", "上册", "shangce")
    rep(r"下圄", "下册", "xiace")
    rep(r"相圄", "相同", "xiangtong")
    rep(r"周圄", "周围", "zhouwei")
    rep(r"粼学", "数学", "linxue")
    rep(r"如圈", "如图", "rutu")
    rep(r"三形", "三角形", "sanxing")
    rep(r"乖", "垂", "guai->chui")
    rep(r"内客", "内容", "neirong")
    rep(r"深人", "深入", "shenru")
    rep(r"儿何", "几何", "erhe")
    rep(r"倩测", "猜测", "qiance")
    rep(r"几材", "几何", "jicai")
    rep(r"分副", "分别", "fenfu")
    rep(r"胤开", "展开", "yinkai")
    rep(r"察如所示", "观察如图所示", "chareg")

    # 3) numeric minus: OCR often reads "-" as Chinese "一"
    rep(r"(\d)[ \t]*一[ \t]*(\d)", r"\1-\2", "minus-digit")
    rep(r"([A-Za-z])[ \t]*一[ \t]*(\d)", r"\1-\2", "minus-letter-digit")
    rep(r"(\d)[ \t]*一[ \t]*([A-Za-z])", r"\1-\2", "minus-digit-letter")
    rep(r"([（(=＝，,、；;：:])[ \t]*一[ \t]*(\d)", r"\1-\2", "minus-before-digit")
    rep(r"（[ \t]*一[ \t]*([a-zA-Z])", r"（-\1", "minus-before-letter")
    rep(r"\([ \t]*一[ \t]*([a-zA-Z])", r"(-\1", "minus-before-letter2")
    rep(r"=[ \t]*一[ \t]*([a-zA-Z])", r"=-\1", "minus-eq-letter")
    rep(r"([\u4e00-\u9fff])[ \t]*一[ \t]*(\d)", r"\1-\2", "minus-cjk-digit")

    # 4) figure / section number style
    rep(r"图[ \t]*卜", "图1-", "figure-bu")
    rep(r"图[ \t]*(\d+)[ \t]*[.．·\-—][ \t]*(\d+)", r"图\1-\2", "figure-dash")
    rep(r"习题[ \t]*(\d)[ \t]*[.．·,，][ \t]*(\d)", r"习题 \1.\2", "xiti-space")
    rep(r"复习题[ \t]*(\d)[ \t]*[.．·,，]", r"复习题 \1.", "fuxiti-space")

    # 5) decimals written with full-width dots / list numbering dots
    rep(r"(\d)[ \t]*[．·][ \t]*(?=[\u4e00-\u9fff（(])", r"\1. ", "list-dot")
    rep(r"(\d)[ \t]*[.．][ \t]*(\d)", r"\1.\2", "decimal-dot")

    # 6) running headers
    rep(r"(?:数学|教师教学用书)[ \t]*[《〈>][ \t]*[七八九]年级[ \t]*[上下]?册?[ \t]*[》〉]?", "", "header-book")
    rep(r"教师教学用书[ \t]*[》〉]?[ \t]*年[缎级]?[ \t]*[上下]?", "", "header-teacher")
    rep(r"义务教育教科书[ \t]*数学[ \t]*[七八九]年级[ \t]*[上下]册", "", "header-textbook")
    rep(r"《[ \t]*[七八九]年级[ \t]*[上下]册[ \t]*》", "", "header-year")

    rep(r"《[ \t]*第[一二三四五六七八九十]+章[ \t]*[^》\n]{0,10}[ \t]*》", "", "header-chapter")
    rep(r"第[一二三四五六七八九十]+章[ \t]*[|｜丨][ \t]*[\u4e00-\u9fff]{2,10}", "", "header-running")
    rep(r"《[ \t]*[七八九]年级[ \t]*[上下]册", "", "header-year2")
    rep(r"数学教师教学用书", "", "header-math-teacher")

    # 7) CJK spacing compaction (OCR inserts spaces around CJK/punctuation)
    punct = "，。、；：？！（）《》〈〉「」【】“”‘’"
    rep(r"(?<=[\u4e00-\u9fff])[ \t]+(?=[" + punct + r"])", "", "space-cjk-punct1")
    rep(r"(?<=[" + punct + r"])[ \t]+(?=[\u4e00-\u9fff])", "", "space-cjk-punct2")
    rep(r"(?<=[\u4e00-\u9fff])[ \t]+(?=[0-9A-Za-z])", "", "space-cjk-digit")
    rep(r"(?<=[0-9A-Za-z])[ \t]+(?=[\u4e00-\u9fff])", "", "space-digit-cjk")
    rep(r"(?<=[（(])[ \t]+", "", "space-after-paren")
    rep(r"[ \t]+(?=[）)])", "", "space-before-paren")
    rep(r"习题(\d+\.\d+)", r"习题 \1", "xiti-final-space")
    rep(r"复习题(\d+)", r"复习题 \1", "fuxiti-final-space")
    rep(r"[ \t]{2,}", " ", "multi-space")

    return text


def backup(path):
    name = path.replace(SITE, "").strip("\\").replace("\\", "_")
    dst = os.path.join(BACKUP, name)
    if os.path.exists(path) and not os.path.exists(dst):
        shutil.copy2(path, dst)


# ---- booktext ----
for key in ["7a", "7b", "8a", "8b", "9a", "9b"]:
    p = os.path.join(SITE, "booktext", key + ".json")
    if not os.path.exists(p):
        continue
    backup(p)
    d = json.load(io.open(p, encoding="utf-8"))
    d["pages"] = [clean(x) for x in d["pages"]]
    json.dump(d, io.open(p, "w", encoding="utf-8"), ensure_ascii=False)

# ---- bookchapters ----
for key in ["7a", "7b", "8a", "8b", "9a", "9b"]:
    p = os.path.join(SITE, "bookchapters", key + ".json")
    if not os.path.exists(p):
        continue
    backup(p)
    d = json.load(io.open(p, encoding="utf-8"))
    for ch in d["chapters"]:
        body = clean(ch.get("text", ""))
        hdr = "【%s】" % ch["title"]
        ch["text"] = body if body.startswith(hdr) else (hdr + "\n" + body)
    json.dump(d, io.open(p, "w", encoding="utf-8"), ensure_ascii=False)

# ---- exercises ----
p = os.path.join(SITE, "exercises.json")
backup(p)
d = json.load(io.open(p, encoding="utf-8"))
for b in d["books"]:
    for it in b["exercises"]:
        it["text"] = clean(it.get("text", ""))
json.dump(d, io.open(p, "w", encoding="utf-8"), ensure_ascii=False)

# ---- answers ----
p = os.path.join(SITE, "answers.json")
backup(p)
d = json.load(io.open(p, encoding="utf-8"))
for b in d["books"]:
    for s in b["sections"]:
        s["text"] = clean(s.get("text", ""))
json.dump(d, io.open(p, "w", encoding="utf-8"), ensure_ascii=False)

print("rule hits:")
for k in sorted(STATS, key=lambda x: -STATS[x]):
    print("  %-22s %d" % (k, STATS[k]))
