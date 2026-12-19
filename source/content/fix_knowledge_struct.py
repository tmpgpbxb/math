# -*- coding: utf-8 -*-
"""Align knowledge.json chapter order/titles with the 2024 BNU textbook tables of contents."""
import io
import json

PATH = r"C:\goupibxb\mathapp\site\data\knowledge.json"
kn = json.load(io.open(PATH, encoding="utf-8"))
by_grade = {g["grade"]: g for g in kn["grades"]}

def find(grade, old):
    for ch in by_grade[grade]["chapters"]:
        if ch["title"] == old:
            return ch
    return None

def clone(ch, title):
    d = dict(ch)
    d["title"] = title
    return d

NEW = {
    "七年级上册": ["第一章 丰富的图形世界", "第二章 有理数及其运算", "第三章 整式及其加减",
                  "第四章 基本平面图形", "第五章 一元一次方程", "第六章 数据的收集与整理"],
    "七年级下册": ["第一章 整式的乘除", "第二章 相交线与平行线", "第三章 概率初步",
                  "第四章 三角形", "第五章 轴对称", "第六章 变量之间的关系"],
    "八年级上册": ["第一章 勾股定理", "第二章 实数", "第三章 位置与坐标", "第四章 一次函数",
                  "第五章 二元一次方程组", "第六章 数据的分析", "第七章 证明"],
    "八年级下册": ["第一章 三角形的证明及其应用", "第二章 不等式与不等式组", "第三章 图形的平移与旋转",
                  "第四章 因式分解", "第五章 分式与分式方程", "第六章 平行四边形"],
    "九年级上册": ["第一章 特殊平行四边形", "第二章 一元二次方程", "第三章 图形的相似",
                  "第四章 投影与视图", "第五章 二次函数", "第六章 概率的进一步认识"],
    "九年级下册": ["第一章 直角三角形的边角关系", "第二章 二次函数", "第三章 圆"],
}

# where a new chapter title needs content cloned from another grade/chapter
CLONE = {
    ("九年级上册", "第五章 二次函数"): ("九年级下册", "第二章 二次函数"),
}

for grade_name, titles in NEW.items():
    g = by_grade[grade_name]
    old = list(g["chapters"])
    result = []
    for t in titles:
        src = None
        for ch in old:
            if ch["title"] == t:
                src = ch
                break
        if src is None:
            # renamed chapters: match by substance
            alias = {
                "第七章 证明": "第七章 平行线的证明",
                "第一章 三角形的证明及其应用": "第一章 三角形的证明",
                "第二章 不等式与不等式组": "第二章 一元一次不等式与一元一次不等式组",
            }.get(t)
            if alias:
                for ch in old:
                    if ch["title"] == alias:
                        src = ch
                        break
        if src is None and (grade_name, t) in CLONE:
            og, ot = CLONE[(grade_name, t)]
            src = find(og, ot)
            result.append(clone(src, t) if src else {"title": t, "content": "", "exercises": []})
            continue
        if src is not None:
            result.append(clone(src, t))
        else:
            result.append({"title": t, "content": "", "exercises": []})
    g["chapters"] = result
    print(grade_name, len(result), "chapters; empty:",
          [c["title"] for c in result if not c.get("content")])

json.dump(kn, io.open(PATH, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print("knowledge.json updated")
