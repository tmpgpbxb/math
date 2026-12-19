# -*- coding: utf-8 -*-
"""Rebuild exercises/booktext/bookchapters/answers from AI-vision transcripts (+ RapidOCR filler)."""
import io
import json
import os
import re
import shutil
import sys

C = r"C:\goupibxb\mathapp\content"
D = r"C:\goupibxb\mathapp\site\data"
OFFSETS = {"7a": 7, "7b": 4, "8a": 9, "8b": 6, "9a": 7, "9b": 4}
ORIG = os.path.join(C, "orig")
KEYS = ["7a", "7b", "8a", "8b", "9a", "9b"]
NOISE = re.compile(r"^[0Oo。.,，·•\-—\s的到过吆能河至@]{1,10}$")
TAIL_PAGE = re.compile(r"^(?:[·•\-—\s]*\d{1,3}[·•\-—\s]*|第\s*\d+\s*页|\d{1,3}\s*/\s*\d{1,3}|[\[（(]\s*\d{1,3}\s*[\]）)]|[Pp]\.?\s*\d{1,3})$")


def clean(t):
    if t is None:
        return ""
    t = t.replace("\r\n", "\n").replace("\r", "\n")
    lines = [re.sub(r"[ \t\u3000]+", " ", ln).strip() for ln in t.split("\n")]
    lines = [ln for ln in lines if ln]
    while lines and (TAIL_PAGE.match(lines[-1]) or NOISE.match(lines[-1])):
        lines.pop()
    out = []
    for ln in lines:
        if NOISE.match(ln):
            continue
        out.append(ln)
    return "\n".join(out).strip()


def read(path):
    if os.path.exists(path):
        try:
            return io.open(path, encoding="utf-8", errors="ignore").read()
        except Exception:
            return ""
    return ""


def sec_from_text(t):
    tt = re.sub(r"\s+", "", t)
    m = re.search(r"习[题題](\d)[.．·,，]?(\d)", tt)
    if m:
        return "习题 %s.%s" % (m.group(1), m.group(2))
    if "总复习题" in tt:
        return "总复习题"
    if "复习题" in tt:
        return "复习题"
    return None


def backup():
    bk = os.path.join(C, "pre_vision")
    os.makedirs(bk, exist_ok=True)
    for name in ("exercises.json", "answers.json"):
        src = os.path.join(ORIG, name)
        if os.path.exists(src):
            shutil.copy2(src, os.path.join(bk, name))
    for sub in ("booktext", "bookchapters"):
        src = os.path.join(ORIG, sub)
        dst = os.path.join(bk, sub)
        os.makedirs(dst, exist_ok=True)
        for f in os.listdir(src):
            if f.endswith(".json"):
                shutil.copy2(os.path.join(src, f), os.path.join(dst, f))


def build_pages():
    """Return (booktext dict, page_text map, stats)."""
    old_bt = {k: json.load(io.open(os.path.join(ORIG, "booktext", k + ".json"), encoding="utf-8")) for k in KEYS}
    page_text = {}
    stats = {"vision": 0, "book": 0, "rapid": 0, "old": 0, "missing": []}
    for k in KEYS:
        n = len(old_bt[k]["pages"])
        m = {}
        for p in range(1, n + 1):
            v = read(os.path.join(C, "vision", "ex", k, "%03d.txt" % p))
            if v.strip():
                m[p] = clean(v)
                stats["vision"] += 1
                continue
            vb = read(os.path.join(C, "vision", "book", k, "%03d.txt" % p))
            if vb.strip():
                m[p] = clean(vb)
                stats["book"] += 1
                continue
            r = read(os.path.join(C, "rapid", k, "%03d.txt" % p))
            if r.strip():
                m[p] = clean(r)
                stats["rapid"] += 1
                continue
            o = old_bt[k]["pages"][p - 1] if p - 1 < len(old_bt[k]["pages"]) else ""
            if o.strip():
                m[p] = clean(o)
                stats["old"] += 1
                stats["missing"].append((k, p))
            else:
                m[p] = ""
                stats["missing"].append((k, p))
        page_text[k] = m
    return old_bt, page_text, stats


def book_chapters(k):
    d = json.load(io.open(os.path.join(D, "bookchapters", k + ".json"), encoding="utf-8"))
    return d["chapters"]


def chapter_of_img(k, img):
    chs = book_chapters(k)
    for i, c in enumerate(chs):
        if c["start"] <= img < c["end"]:
            return i + 1
    return None


def build_exercises(page_text):
    old = json.load(io.open(os.path.join(ORIG, "exercises.json"), encoding="utf-8"))
    report = []
    for b in old["books"]:
        k = b["key"]
        off = OFFSETS[k]
        cur = ""
        for e in b["exercises"]:
            img = e["page"]                      # old field: 1-based image index
            printed = img - off
            txt = page_text[k].get(img, "")
            hs = sec_from_text(txt)
            ch = chapter_of_img(k, img)
            if hs:
                if hs == "复习题":
                    cur = "复习题（第%d章）" % ch if ch else "复习题"
                elif hs == "总复习题":
                    cur = "总复习题"
                else:
                    cur = hs
            elif "随堂练习" in txt:
                cur = ""
            e["img"] = img
            e["page"] = printed
            e["text"] = txt
            e["section"] = cur
        report.append((k, len(b["exercises"]), sum(1 for e in b["exercises"] if e["section"])))
    json.dump(old, io.open(os.path.join(D, "exercises.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    return old, report


def build_booktext(old_bt, page_text):
    for k in KEYS:
        d = old_bt[k]
        d["offset"] = OFFSETS[k]
        d["pages"] = [page_text[k].get(p, "") for p in range(1, len(d["pages"]) + 1)]
        json.dump(d, io.open(os.path.join(D, "booktext", k + ".json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)


def build_chapters(old_bt, page_text):
    lines = []
    for k in KEYS:
        old = json.load(io.open(os.path.join(ORIG, "bookchapters", k + ".json"), encoding="utf-8"))
        for c in old["chapters"]:
            s, e = c["start"], c["end"]
            c["text"] = "\n".join(page_text[k][p] for p in range(s + 1, e + 1))
        json.dump(old, io.open(os.path.join(D, "bookchapters", k + ".json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
        lines.append("%s chapters=%d" % (k, len(old["chapters"])))
    return lines


def norm_sec(s):
    s = (s or "").strip()
    m = re.match(r"习[题題]\s*(\d)\s*[.．·,，]?\s*(\d)", s)
    if m:
        return "习题 %s.%s" % (m.group(1), m.group(2))
    if "总复习" in s:
        return "总复习题"
    if "复习" in s:
        return "复习题"
    return s


def build_answers():
    old = json.load(io.open(os.path.join(ORIG, "answers.json"), encoding="utf-8"))
    tasks = json.load(io.open(os.path.join(C, "vision_tasks", "ans_tasks.json"), encoding="utf-8"))["tasks"]
    by_key = {t["id"]: t for t in tasks}
    # section -> first printed page from rebuilt exercises (for studentPage matching)
    ex = json.load(io.open(os.path.join(D, "exercises.json"), encoding="utf-8"))
    sec_first = {}
    for b in ex["books"]:
        for e in b["exercises"]:
            s = e.get("section") or ""
            if s and s not in sec_first:
                sec_first[s] = e["page"]
    extra = {}
    try:
        for fn in sorted(os.listdir(os.path.join(C, "vision", "ans"))):
            if fn.startswith("extra") and fn.endswith(".json"):
                exd = json.load(io.open(os.path.join(C, "vision", "ans", fn), encoding="utf-8"))
                for e in exd:
                    extra[e["id"]] = e
    except Exception:
        pass
    missing = []
    newbooks = []
    need_more = []
    for b in old["books"]:
        k = b["key"]
        chap = None
        rows = []
        task_ids = ["%s_%02d" % (k, i) for i in range(len(b["sections"]))]
        extra_ids = [eid for eid, e in extra.items() if e.get("book") == k and eid not in task_ids]
        for tid in task_ids + extra_ids:
            idx = int(tid.split("_")[1])
            t = by_key.get(tid) or extra.get(tid)
            v = read(os.path.join(C, "vision", "ans", k, "%02d.txt" % idx))
            old_sec = ""
            if tid in by_key:
                old_sec = b["sections"][idx].get("section", "")
            else:
                old_sec = (extra.get(tid) or {}).get("section", "")
            if v.strip():
                text = clean(v)
            else:
                text = clean(b["sections"][idx].get("text", "")) if idx < len(b["sections"]) else ""
                missing.append(tid)
            flag = ("需扩页" in text) or ("未找到" in text)
            if "需扩页" in text:
                need_more.append(tid)
            text = re.sub(r"【需扩页[^】]*】", "", text)
            text = re.sub(r"【未找到答案[^】]*】", "", text).strip()
            # trust the heading written by the transcriber when it is a valid section title
            first = text.split("\n")[0].strip() if text else ""
            actual = norm_sec(first)
            if not (actual.startswith("习题") or actual in ("复习题", "总复习题")):
                actual = norm_sec(old_sec)
            if actual.startswith("习题"):
                mm = re.match(r"习题 (\d)", actual)
                if mm:
                    chap = int(mm.group(1))
                label = actual
            elif actual == "复习题":
                label = "复习题（第%d章）" % chap if chap else "复习题"
            elif actual == "总复习题":
                label = "总复习题"
            else:
                label = actual
            tpage = None
            if tid in extra:
                tpage = extra[tid].get("teacherPage")
            elif t:
                tpage = t.get("printed")
            elif idx < len(b["sections"]):
                tpage = b["sections"][idx].get("teacherPage")
            rows.append({
                "section": label,
                "rawSection": old_sec,
                "teacherPage": tpage,
                "studentPage": sec_first.get(label),
                "text": text,
                "order": (tpage if tpage is not None else 999, idx),
                "flag": flag,
            })
        rows.sort(key=lambda x: x["order"])
        # maintain chapter context in teacher-book order for review sections
        chap = None
        for r in rows:
            if r["section"].startswith("习题"):
                mm = re.match(r"习题 (\d)", r["section"])
                if mm:
                    chap = int(mm.group(1))
            elif r["section"] == "复习题":
                r["section"] = "复习题（第%d章）" % chap if chap else "复习题"
                r["studentPage"] = sec_first.get(r["section"])
        # de-duplicate: same label -> prefer unflagged, then longest text
        best = {}
        for r in rows:
            cur = best.get(r["section"])
            if cur is None:
                best[r["section"]] = r
                continue
            cand_key = (0 if r["flag"] else 1, len(r["text"]))
            cur_key = (0 if cur["flag"] else 1, len(cur["text"]))
            if cand_key > cur_key:
                best[r["section"]] = r
        dedup = sorted(best.values(), key=lambda x: x["order"])
        for r in dedup:
            r.pop("flag", None)
            r.pop("order", None)
        newbooks.append({"key": k, "title": b["title"], "sections": dedup})
    out = {"books": newbooks}
    json.dump(out, io.open(os.path.join(D, "answers.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    return missing, need_more


def main():
    backup()
    old_bt, page_text, stats = build_pages()
    print("pages: vision=%d rapid=%d old=%d missing=%d" % (stats["vision"], stats["rapid"], stats["old"], len(stats["missing"])))
    if stats["missing"]:
        print("missing sample:", stats["missing"][:20])
    ex, rep = build_exercises(page_text)
    print("exercises:", rep)
    build_booktext(old_bt, page_text)
    print("chapters:", build_chapters(old_bt, page_text))
    miss, more = build_answers()
    print("answers missing:", len(miss), miss[:20])
    print("answers need_more:", len(more), more)


if __name__ == "__main__":
    main()
