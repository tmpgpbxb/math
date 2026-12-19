# -*- coding: utf-8 -*-
"""Build answers.json from teacher-book OCR; improved heading detection (mid-page, no-dot, review)."""
import io
import json
import os
import re

ROOT = r"C:\goupibxb\mathapp\content"
SITE = r"C:\goupibxb\mathapp\site\data"
KEYS = ["7a", "7b", "8a", "8b", "9a", "9b"]
NAMES = {"7a": "七年级上册", "7b": "七年级下册", "8a": "八年级上册",
         "8b": "八年级下册", "9a": "九年级上册", "9b": "九年级下册"}
DOT = re.compile(r"(?<!复)习[题題处](\d)[.．·,，](\d)")
NODOT = re.compile(r"(?<!复)习[题題处](\d)(\d)(?!\d)")
REVIEW = re.compile(r"复习[题題](?=\d)")


def norm(s):
    return re.sub(r"\s+", "", s)


def find_items(page, allow_nodot=True):
    """Return (normalized text, sorted [(pos, section)])."""
    t = norm(page)
    raw = []
    for m in DOT.finditer(t):
        raw.append((m.start(), m.end(), "习题 %s.%s" % (m.group(1), m.group(2))))
    used = set()
    for m in raw:
        for k in range(m[0], m[1]):
            used.add(k)
    if allow_nodot:
        for m in re.finditer(r"(?<!复)习[题題处](\d)[为乃](\d)", t):
            raw.append((m.start(), m.end(), "习题 %s.%s" % (m.group(1), m.group(2))))
        for m in NODOT.finditer(t):
            if any(k in used for k in range(m.start(), m.end())):
                continue
            x, y = int(m.group(1)), int(m.group(2))
            if x < 1 or y < 1 or x > 9 or y > 9:
                continue
            raw.append((m.start(), m.end(), "习题 %s.%s" % (x, y)))
    for m in REVIEW.finditer(t):
        raw.append((m.start(), m.end(), "复习题"))
    raw.sort()
    items = []
    for pos, end, sec in raw:
        if items and items[-1][0] == pos:
            continue
        items.append((pos, sec))
    return t, items


def page_has_items(page):
    t, items = find_items(page)
    return bool(items)


books = []
for key in KEYS:
    sc = os.path.join(ROOT, "ocr", "book_%s.json" % key)
    tc = os.path.join(ROOT, "tocr", "book_%s.json" % key)
    if not (os.path.exists(sc) and os.path.exists(tc)):
        print("skip", key)
        continue
    spages = json.load(io.open(sc, encoding="utf-8"))["pages"]
    tpages = json.load(io.open(tc, encoding="utf-8"))["pages"]

    # --- student sections ---
    st = {}
    review_student = []
    for i, p in enumerate(spages):
        if i < 9 or "目录" in p:
            continue
        t, items = find_items(p)
        for pos, sec in items:
            if sec == "复习题":
                review_student.append(i)
            else:
                st.setdefault(sec, i)

    # --- teacher sections ---
    teacher = []
    n = len(tpages)
    for i, p in enumerate(tpages):
        if i < 14 or "目录" in p:
            continue
        t, items = find_items(p)
        if not items:
            continue
        for k, (pos, sec) in enumerate(items):
            end = items[k + 1][0] if k + 1 < len(items) else len(t)
            text = t[pos:end]
            if sec.startswith("习题"):
                m2 = re.match(r"^习[题題处]\d[.．·,，]?\d", text)
                if m2:
                    rest = text[m2.end():].lstrip("．.·、,， ")
                    text = "习题 %s %s" % (sec.split(" ", 1)[1], rest)
            if k == len(items) - 1 and i + 1 < n:
                nt, nitem = find_items(tpages[i + 1])
                if not nitem:
                    text += "\n" + nt
            teacher.append({"section": sec, "page": i, "text": text.strip()})

    seen = {}
    tt = []
    for t in teacher:
        if t["section"] == "复习题":
            tt.append(t)  # keep all review answers (one per chapter)
        elif t["section"] not in seen:
            seen[t["section"]] = True
            tt.append(t)

    review_teacher = [t for t in tt if t["section"] == "复习题"]
    pair = {}
    sections = []
    for t in tt:
        sp = st.get(t["section"]) if t["section"] != "复习题" else None
        sections.append({
            "section": t["section"],
            "teacherPage": t["page"],
            "studentPage": sp,
            "text": t["text"],
        })
    books.append({"key": key, "title": NAMES[key], "sections": sections})
    print(key, "student", len(st), "+review", len(review_student),
          "| teacher", len(tt), "| review teacher", len(review_teacher),
          "| sections", [s["section"] for s in sections])

json.dump({"books": books}, io.open(os.path.join(SITE, "answers.json"), "w", encoding="utf-8"), ensure_ascii=False)
print("answers.json KB", round(os.path.getsize(os.path.join(SITE, "answers.json")) / 1024))
