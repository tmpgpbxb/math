import io, os, re
SRC = r"C:\goupibxb\mathapp\android\src\com\gpbxh\math"
SRC = r"C:\goupibxb\mathapp\android\src\com\gpbxbxh\math"
# ExercisesActivity
p = os.path.join(SRC, "ExercisesActivity.java")
s = io.open(p, encoding="utf-8").read()
s = s.replace('String label = "第 " + (page + 1) + " 页";', 'String label = "第 " + page + " 页";')
s = s.replace('showText("第 " + (page + 1) + " 页"', 'showText("第 " + page + " 页"')
s = s.replace('(s.optInt("teacherPage") + 1)', 's.optInt("teacherPage")')
io.open(p, "w", encoding="utf-8", newline="\n").write(s)
# PdfActivity title
p = os.path.join(SRC, "PdfActivity.java")
s = io.open(p, encoding="utf-8").read()
s = s.replace('new android.app.AlertDialog.Builder(this).setTitle("第 " + (pageIndex + 1) + " 页 · 课文（OCR）")',
              'new android.app.AlertDialog.Builder(this).setTitle("第 " + printedPage() + " 页 · 课文（AI 识别）")')
if "printedPage()" in s and "private int printedPage()" not in s:
    s = s.replace("    private void showOcrText() {", """    private int printedPage() {
        int off = 0;
        if ("7a".equals(bookKey)) off = 7;
        else if ("7b".equals(bookKey)) off = 4;
        else if ("8a".equals(bookKey)) off = 9;
        else if ("8b".equals(bookKey)) off = 6;
        else if ("9a".equals(bookKey)) off = 7;
        else if ("9b".equals(bookKey)) off = 4;
        int p = pageIndex + 1 - off;
        return p > 0 ? p : pageIndex + 1;
    }

    private void showOcrText() {""")
io.open(p, "w", encoding="utf-8", newline="\n").write(s)
# print OCR mentions
for f in os.listdir(SRC):
    if f.endswith(".java"):
        for i, ln in enumerate(io.open(os.path.join(SRC, f), encoding="utf-8").read().split("\n"), 1):
            if "OCR" in ln:
                print(f, i, ln.strip()[:120])
