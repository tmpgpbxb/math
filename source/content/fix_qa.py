# -*- coding: utf-8 -*-
"""Apply content QA corrections found in manual review."""
import io
import json

PR = r"C:\goupibxb\mathapp\site\data\problems.json"
KN = r"C:\goupibxb\mathapp\site\data\knowledge.json"

pr = json.load(io.open(PR, encoding="utf-8"))
changed = []
for q in pr["questions"]:
    text = q["q"]
    if text == "方程 2x + 3y = 12 的正整数解 (x, y) 有几组？":
        q["answer"] = 1  # B. 1 组
        q["explain"] = "y 为正整数：y=2 时 x=3；y=1 时 x=4.5，y=3 时 x=1.5，y=4 时 x=0（不是正整数）。所以只有 (3, 2) 这一组正整数解。"
        changed.append(("problem Q54 answer 2组→1组", text))
    elif text == "计算：√2 × √8 = ?":
        if q["options"][1] == "√16":
            q["options"][1] = "√10"
            changed.append(("problem Q28 选项 √16→√10", text))
    elif text.startswith("下列条件中能判定两个直角三角形全等的是"):
        if q["options"][1] == "两边对应相等":
            q["options"][1] = "两个锐角对应相等"
            changed.append(("problem Q59 选项 两边对应相等→两个锐角对应相等", text))

json.dump(pr, io.open(PR, "w", encoding="utf-8"), ensure_ascii=False, indent=1)

kn = json.load(io.open(KN, encoding="utf-8"))
for g in kn["grades"]:
    for ch in g["chapters"]:
        ex = ch.get("exercises") or []
        if g["grade"] == "七年级下册" and ch["title"] == "第三章 概率初步":
            for e in ex:
                if e["q"] == "掷一枚均匀骰子，点数大于 4 的概率是？" and e["options"][3] == "2/6":
                    e["options"][3] = "1/4"
                    changed.append(("7b 概率初步 ex1 选项 2/6→1/4", e["q"]))
        if g["grade"] == "七年级下册" and ch["title"] == "第四章 三角形":
            for e in ex:
                if e["q"].startswith("等腰三角形的一个外角为 100°"):
                    e["q"] = "等腰三角形的一个外角为 100°，若这个外角是顶角的外角，则它的底角为？"
                    e["options"] = ["50°", "80°", "100°", "40°"]
                    e["answer"] = 0
                    e["explain"] = "顶角的外角为 100°，则顶角为 180° - 100° = 80°；两底角相等，(180° - 80°) ÷ 2 = 50°。"
                    changed.append(("7b 三角形 ex2 改为无歧义题", e["q"]))
        if g["grade"] == "八年级上册" and ch["title"] == "第一章 勾股定理":
            for e in ex:
                if e["q"] == "直角三角形两直角边为 9 和 12，斜边为？" and e["options"][3] == "√225 以外":
                    e["options"][3] = "√369"
                    changed.append(("8a 勾股定理 ex1 选项 √225 以外→√369", e["q"]))
        if g["grade"] == "八年级下册" and ch["title"] == "第五章 分式与分式方程":
            for e in ex:
                if e["q"].startswith("约分：x² - 1 / (x + 1)"):
                    e["q"] = "约分：(x² - 1)/(x + 1)（x ≠ -1）"
                    changed.append(("8b 分式 ex1 表达式加括号", e["q"]))
        if g["grade"] == "八年级下册" and ch["title"] == "第四章 因式分解":
            if "提，公因式法" in ch.get("content", ""):
                ch["content"] = ch["content"].replace("提，公因式法", "提公因式法")
                changed.append(("8b 因式分解 知识点错字", "提，公因式法"))
        if g["grade"] == "九年级上册" and ch["title"] == "第五章 二次函数":
            ch["exercises"] = [
                {"q": "下列函数中，是二次函数的是？", "options": ["y = 2x + 1", "y = x²", "y = 1/x", "y = x³"],
                 "answer": 1, "explain": "二次函数的一般形式是 y = ax² + bx + c（a ≠ 0），y = x² 符合。"},
                {"q": "抛物线 y = 2(x - 1)² - 3 的顶点坐标是？", "options": ["(1, -3)", "(-1, -3)", "(1, 3)", "(-1, 3)"],
                 "answer": 0, "explain": "顶点式 y = a(x - h)² + k 的顶点为 (h, k)，这里 h = 1，k = -3。"},
            ]
            changed.append(("9a 二次函数 换成与九下不重复的题", "第五章 二次函数"))

json.dump(kn, io.open(KN, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print("changes:")
for c in changed:
    print(" -", c[0], "|", c[1])
