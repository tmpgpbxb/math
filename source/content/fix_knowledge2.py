# -*- coding: utf-8 -*-
"""Restore knowledge.json from remote (old order) and rebuild chapters by short titles."""
import io
import json
import re
import urllib.request

URL = "https://raw.githubusercontent.com/gpbxbxh/math/main/data/knowledge.json"
req = urllib.request.Request(URL, headers={"User-Agent": "dsh"})
old = json.loads(urllib.request.urlopen(req, timeout=60).read().decode("utf-8"))
io.open(r"C:\goupibxb\mathapp\content\knowledge_old.json", "w", encoding="utf-8").write(
    json.dumps(old, ensure_ascii=False, indent=1))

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
ALIAS = {
    "第七章 证明": "第七章 平行线的证明",
    "第一章 三角形的证明及其应用": "第一章 三角形的证明",
    "第二章 不等式与不等式组": "第二章 一元一次不等式与一元一次不等式组",
}

def short(t):
    return re.sub(r"^第[一二三四五六七八九十\d]+章\s*", "", t).strip()

by_grade = {g["grade"]: g for g in old["grades"]}
new_grades = []
for gname, titles in NEW.items():
    g = by_grade[gname]
    pool = list(g["chapters"])
    used = set()
    chapters = []
    for title in titles:
        src = None
        for ch in pool:
            if ch["title"] == title or short(ch["title"]) == short(title):
                src = ch
                break
        if src is None and title in ALIAS:
            for ch in pool:
                if ch["title"] == ALIAS[title]:
                    src = ch
                    break
        if src is None:
            # clone from another grade: 9a 二次函数 <- 9b 二次函数
            if gname == "九年级上册" and short(title) == "二次函数":
                for g2 in old["grades"]:
                    if g2["grade"] == "九年级下册":
                        for ch in g2["chapters"]:
                            if short(ch["title"]) == "二次函数":
                                src = ch
                                break
        if src is not None:
            used.add(id(src))
            chapters.append(dict(src, title=title))
        else:
            chapters.append({"title": title, "content": "", "exercises": []})
            print("EMPTY", gname, title)
    dropped = [c["title"] for c in pool if id(c) not in used]
    if dropped:
        print("dropped", gname, dropped)
    new_grades.append({"grade": g["grade"], "book": g["book"], "key": g.get("key", ""), "chapters": chapters})

old["grades"] = new_grades
io.open(r"C:\goupibxb\mathapp\site\data\knowledge.json", "w", encoding="utf-8").write(
    json.dumps(old, ensure_ascii=False, indent=1))
print("done; empty total", sum(1 for g in new_grades for c in g["chapters"] if not c.get("content")))
