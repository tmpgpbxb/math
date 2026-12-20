# -*- coding: utf-8 -*-
"""Expand exam papers from 186 (31 prov x 3 levels x 2 sets) to 1116 (x 12 sets) using the
10,500 curated bank; qids stay valid for ExamActivity review. Run after bank data exists."""
import io, json, os, random
ROOT = r"E:\goupibxb"
PLAIN = os.path.join(ROOT, "mathapp", "content", "secure_plain")
bank = json.load(io.open(os.path.join(PLAIN, "problems.json"), encoding="utf-8"))["questions"]
old = json.load(io.open(os.path.join(PLAIN, "exams.json"), encoding="utf-8"))
provinces = [(p["key"], p["name"], p["factor"]) for p in old["provinces"]]
levels = [(l["key"], l["name"]) for l in old["levels"]]
SETS = 12
by_lt = {}
for q in bank:
    by_lt.setdefault((q["difficulty"], q["type"], q["topic"]), []).append(q)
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
        for setno in range(1, SETS + 1):
            rng = random.Random(1100000 + pi * 1000 + li * 100 + setno * 7 + setno * setno)
            mix = []
            for d in base:
                if factor >= 1.08 and d < 3 and rng.random() < 0.45: mix.append(d + 1)
                elif factor <= 0.9 and d > 1 and rng.random() < 0.45: mix.append(d - 1)
                else: mix.append(d)
            used = set(); qs = []
            ct = choice_topics[:]; rng.shuffle(ct)
            for i in range(10):
                d = mix[i % len(mix)]; q = None
                for j in range(len(ct)):
                    t = ct[(i + j) % len(ct)]
                    q = pick_q(rng, "choice", d, t, used)
                    if q is not None: break
                if q is None:
                    cand = [x for x in bank if x["type"] == "choice" and x["difficulty"] == d and x["id"] not in used]
                    q = rng.choice(cand)
                used.add(q["id"]); qs.append({"qid": q["id"], "points": 3, "section": 0})
            ft = fill_topics[:]; rng.shuffle(ft)
            for i in range(10):
                d = mix[(i + 1) % len(mix)]; q = None
                for j in range(len(ft)):
                    t = ft[(i + j) % len(ft)]
                    q = pick_q(rng, "fill", d, t, used)
                    if q is not None: break
                if q is None:
                    cand = [x for x in bank if x["type"] == "fill" and x["difficulty"] == d and x["id"] not in used]
                    q = rng.choice(cand)
                used.add(q["id"]); qs.append({"qid": q["id"], "points": 7, "section": 1})
            pid += 1
            papers.append({
                "id": "p%04d" % pid, "province": pk, "provinceName": pname,
                "level": lk, "levelName": lname, "set": setno,
                "title": "%s · %s · 第%d套" % (pname, lname, setno),
                "minutes": 90 if li < 2 else 100, "total": 100,
                "sections": [{"name": "一、选择题（每题 3 分）", "from": 0, "to": 10},
                             {"name": "二、填空与简答（每题 7 分，说出答案关键词即得分）", "from": 10, "to": 20}],
                "questions": qs,
            })
# validate
ids = set(q["id"] for q in bank)
for p in papers:
    assert len(p["questions"]) == 20
    assert all(x["qid"] in ids for x in p["questions"])
    assert len(set(x["qid"] for x in p["questions"])) == 20
exam = {"provinces": [{"key": k, "name": n, "factor": f} for k, n, f in provinces],
        "levels": [{"key": k, "name": n} for k, n in levels], "papers": papers,
        "note": "省份难度系数为通用备考难度参考（非官方数据）；每省 3 个难度 × 12 套 = 36 套，共 31 省 1116 套；题目来自 10,500 精选题库。"}
json.dump(exam, io.open(os.path.join(PLAIN, "exams.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
print("papers", len(papers), "sets", SETS, "sections ok; unique titles", len(set(p["title"] for p in papers)))