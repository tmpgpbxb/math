# -*- coding: utf-8 -*-
import io

MAN = r"C:\goupibxb\mathapp\android\AndroidManifest.xml"
MAIN = r"C:\goupibxb\mathapp\android\src\com\gpbxbxh\math\MainActivity.java"
PDF = r"C:\goupibxb\mathapp\android\src\com\gpbxbxh\math\PdfActivity.java"


def patch(path, pairs):
    s = io.open(path, encoding="utf-8").read()
    for old, new, label in pairs:
        if old not in s:
            print("MISS", label)
            continue
        s = s.replace(old, new, 1)
    io.open(path, "w", encoding="utf-8", newline="\n").write(s)


patch(MAN, [
    ('    </application>',
     '        <activity\n            android:name=".ExercisesActivity"\n            android:exported="false" />\n    </application>',
     'manifest'),
])

patch(MAIN, [
    ('        root.addView(row);\n\n        sv.addView(root);',
     '        root.addView(row);\n'
     '        LinearLayout row2 = new LinearLayout(this);\n'
     '        row2.setOrientation(LinearLayout.HORIZONTAL);\n'
     '        LinearLayout.LayoutParams r2lp = new LinearLayout.LayoutParams(\n'
     '                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);\n'
     '        r2lp.topMargin = Ui.dp(this, 10);\n'
     '        TextView exBtn = Ui.button(this, "课后习题（课本原文）", Ui.SECONDARY_CONTAINER, 0xFFBFCBEA, Ui.ON_SECONDARY_CONTAINER);\n'
     '        exBtn.setOnClickListener(new View.OnClickListener() {\n'
     '            public void onClick(View v) { startActivity(new Intent(MainActivity.this, ExercisesActivity.class)); }\n'
     '        });\n'
     '        row2.addView(exBtn);\n'
     '        root.addView(row2, r2lp);\n\n        sv.addView(root);',
     'home exercises button'),
])

patch(PDF, [
    ('    private String bookName = "book";',
     '    private String bookName = "book";\n'
     '    private String bookKey = "7a";\n'
     '    private JSONArray ocrPages = null;',
     'fields'),
    ('        TextView saveTip = Ui.text(this, "批注自动保存", 11.5f, Ui.ON_SURFACE_VARIANT, false);\n        bar.addView(saveTip);',
     '        TextView textBtn = Ui.text(this, "文字", 12.5f, Ui.PRIMARY, true);\n'
     '        textBtn.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0);\n'
     '        textBtn.setOnClickListener(new View.OnClickListener() {\n'
     '            public void onClick(View v) { showOcrText(); }\n'
     '        });\n'
     '        bar.addView(textBtn);\n'
     '        TextView saveTip = Ui.text(this, "批注自动保存", 11.5f, Ui.ON_SURFACE_VARIANT, false);\n'
     '        bar.addView(saveTip);',
     'text button'),
    ('        bookName = Store.baseName(url);',
     '        bookName = Store.baseName(url);\n'
     '        java.util.regex.Matcher km = java.util.regex.Pattern.compile("bsd2024-(7a|7b|8a|8b|9a|9b)").matcher(url);\n'
     '        if (km.find()) bookKey = km.group(1);',
     'book key'),
    ('    private void openPdf(File file) {',
     '    private void showOcrText() {\n'
     '        if (ocrPages != null) { showPageText(); return; }\n'
     '        status.setText("正在加载本页文字…");\n'
     '        Net.get(MainActivity.BASE + "data/booktext/" + bookKey + ".json", new Net.Cb() {\n'
     '            public void done(String body, Exception error) {\n'
     '                if (body == null) { status.setText("文字加载失败"); return; }\n'
     '                try {\n'
     '                    ocrPages = new JSONObject(body).getJSONArray("pages");\n'
     '                    showPageText();\n'
     '                } catch (Exception e) { status.setText("文字解析失败：" + e.getMessage()); }\n'
     '            }\n'
     '        });\n'
     '    }\n\n'
     '    private void showPageText() {\n'
     '        String txt = "";\n'
     '        if (ocrPages != null && pageIndex < ocrPages.length()) txt = ocrPages.optString(pageIndex, "");\n'
     '        if (txt.length() == 0) txt = "本页没有识别到文字";\n'
     '        ScrollView sv = new ScrollView(this);\n'
     '        TextView tv = Ui.text(this, txt, 14, Ui.ON_SURFACE, false);\n'
     '        tv.setLineSpacing(Ui.dp(this, 3), 1f);\n'
     '        tv.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 14));\n'
     '        sv.addView(tv);\n'
     '        new android.app.AlertDialog.Builder(this).setTitle("第 " + (pageIndex + 1) + " 页 · 课文（OCR）")\n'
     '                .setView(sv).setPositiveButton("关闭", null).show();\n'
     '    }\n\n'
     '    private void openPdf(File file) {',
     'ocr text methods'),
])
print("patched")
