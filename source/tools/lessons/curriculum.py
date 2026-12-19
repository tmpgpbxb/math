# -*- coding: utf-8 -*-
"""Parse textbook TOCs and slice per-section text from the OCR pages.

Output: curriculum.json
  [{key, grade, chapters:[{title, sections:[{id,title,index,chapter,page,text}]}]}]
Section = 教材目录中的「节」(一个课时一个视频的粒度)。
"""
import json, os, re, io

ROOT = r"E:\goupibxb"
BT = os.path.join(ROOT, "mathapp", "site", "data", "booktext")
OUT = os.path.join(ROOT, "tools", "lessons", "curriculum.json")
GRADES = {"7a": "七年级上册", "7b": "七年级下册", "8a": "八年级上册", "8b": "八年级下册", "9a": "九年级上册", "9b": "九年级下册"}


def parse_toc(key):
    d = json.load(open(os.path.join(BT, key + ".json"), encoding="utf-8"))
    pages = d["pages"]
    # collect TOC text (pages containing 目 录 / 目录, plus following page for longer TOCs)
    toc = ""
    offset = d.get("offset", 0)
    start = -1
    for i in range(min(14, len(pages))):
        if "目 录" in pages[i] or "目录" in pages[i]:
            start = i
            for j in range(i, min(i + 3, len(pages))):
                toc += pages[j] + "\n"
            break
    if start < 0:
        return [], pages
    chapters = []
    cur = None
    for raw in toc.splitlines():
        line = raw.strip()
        m = re.match(r"^第([一二三四五六七八九十]+)章\s*(.+?)\s*$", line)
        if m and "复习" not in line:
            cur = {"title": "第" + m.group(1) + "章 " + m.group(2).strip(), "sections": [], "endPage": 0}
            chapters.append(cur)
            continue
        if cur is None:
            continue
        if "回顾与思考" in line:
            mr = re.search(r"(\d+)\s*$", line)
            if mr:
                cur["endPage"] = int(mr.group(1))
            continue
        if any(x in line for x in ("复习题", "综合与实践", "总复习", "学习印记")):
            continue
        m = re.match(r"^[\*＊]?\s*(\d+)\s+(.+?)\s*(?:/|…|\.{3,}|·{3,})\s*(\d+)\s*$", line)
        if m:
            cur["sections"].append({"index": int(m.group(1)), "title": m.group(2).strip(), "page": int(m.group(3))})
    # only keep chapters that have sections
    return [c for c in chapters if c["sections"]], pages, offset


def clean_text(t):
    lines = []
    for ln in t.splitlines():
        s = ln.strip()
        if not s:
            continue
        if s in ("北师大版",) or re.fullmatch(r"\d{1,3}", s):
            continue
        if re.match(r"^第[一二三四五六七八九十]+章\s*\|", s):
            continue
        if re.match(r"^数学\s*\|\s*[七八九]年级", s):
            continue
        lines.append(s)
    return "\n".join(lines)


def slice_text(key, chapters, pages, offset):
    out = []
    for ci, ch in enumerate(chapters):
        for si, sec in enumerate(ch["sections"]):
            start = offset + sec["page"]
            if si + 1 < len(ch["sections"]):
                end = offset + ch["sections"][si + 1]["page"]
            elif ch.get("endPage"):
                end = offset + ch["endPage"]
            else:
                end = len(pages)
            if start < 0:
                start = 0
            if end <= start:
                end = start + 2
            end = min(end, len(pages))
            seg = clean_text("\n".join(pages[start:end]))
            out.append((ci, si, seg))
    return out


def main():
    result = []
    for key in ("7a", "7b", "8a", "8b", "9a", "9b"):
        chapters, pages, offset = parse_toc(key)
        segs = slice_text(key, chapters, pages, offset)
        textmap = {(ci, si): t for ci, si, t in segs}
        seq = 0
        for ci, ch in enumerate(chapters):
            for si, sec in enumerate(ch["sections"]):
                seq += 1
                sec["text"] = textmap.get((ci, si), "")
                sec["seq"] = seq
                sec["id"] = "%s-s%02d" % (key, seq)
        total = sum(len(c["sections"]) for c in chapters)
        print(key, "chapters", len(chapters), "sections", total, flush=True)
        result.append({"key": key, "grade": GRADES[key], "chapters": chapters})
    json.dump(result, open(OUT, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    print("written", OUT)


if __name__ == "__main__":
    main()
