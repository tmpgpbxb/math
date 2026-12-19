# -*- coding: utf-8 -*-
"""Android: partner green theme on board + partner credit; bump version to 1.2."""
import io

BV = r"C:\goupibxb\mathapp\android\src\com\gpbxbxh\math\BoardView.java"
MA = r"C:\goupibxb\mathapp\android\src\com\gpbxbxh\math\MainActivity.java"
MAN = r"C:\goupibxb\mathapp\android\AndroidManifest.xml"

# ---- BoardView: green theme ----
b = io.open(BV, encoding="utf-8").read()
if "setGreenTheme" not in b:
    b = b.replace("    private boolean snapGrid = true;", "    private boolean snapGrid = true;\n    private boolean greenTheme = false;")
    b = b.replace("""    public void setMode(int m) {""", """    public void setGreenTheme(boolean on) {
        greenTheme = on;
        applyTheme();
        invalidate();
    }

    private void applyTheme() {
        int main = greenTheme ? 0xFF2E7D32 : Ui.PRIMARY;
        int aux = greenTheme ? 0xFF1B5E20 : 0xFF7B1FA2;
        shapePaint.setColor(main);
        pointPaint.setColor(main);
        auxPaint.setColor(aux);
        previewPaint.setColor(greenTheme ? 0x80557A55 : 0x80555F71);
        measurePaint.setColor(greenTheme ? 0xFF2E7D32 : Ui.ON_SURFACE_VARIANT);
    }

    public void setMode(int m) {""")
    # call applyTheme at end of init: before closing of init method - insert before "    public void setMode" already has applyTheme addition; do at construction after init()
    b = b.replace("    public BoardView(Context context) {\n        super(context);\n        init();\n    }",
                  "    public BoardView(Context context) {\n        super(context);\n        init();\n        applyTheme();\n    }")
    io.open(BV, "w", encoding="utf-8", newline="\n").write(b)
    print("BoardView patched")
else:
    print("BoardView already patched")

# ---- MainActivity: theme toggle + partner credit ----
m = io.open(MA, encoding="utf-8").read()
if "绿化带主题" not in m:
    old = """        actions.addView(grid, glp);
        ahsv.addView(actions);
        root.addView(ahsv);

        return root;
    }"""
    new = """        actions.addView(grid, glp);
        final boolean[] green = {false};
        final TextView theme = Ui.button(this, "绿化带主题", Ui.WHITE, 0xFFEDEDED, Ui.SUCCESS);
        theme.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 24, this));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = Ui.dp(this, 8);
        theme.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                green[0] = !green[0];
                boardView.setGreenTheme(green[0]);
                theme.setText(green[0] ? "绿化带主题：开" : "绿化带主题");
                Toast.makeText(MainActivity.this,
                        green[0] ? "绿化带主题已开启（合作伙伴：绿化带食品供应无限公司）" : "已恢复默认蓝色主题",
                        Toast.LENGTH_SHORT).show();
            }
        });
        actions.addView(theme, tlp);
        ahsv.addView(actions);
        root.addView(ahsv);

        TextView partner = Ui.text(this,
                "画板合作伙伴：绿化带食品供应无限公司（虚构）· 学生餐 / 大马饲料 / 课间加餐盒 ↗",
                11, Ui.PRIMARY, true);
        partner.setPadding(Ui.dp(this, 16), Ui.dp(this, 2), Ui.dp(this, 16), Ui.dp(this, 8));
        partner.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://tmpgpbxb.github.io/lvhuadai/")));
                } catch (Exception ignored) {}
            }
        });
        root.addView(partner);

        return root;
    }"""
    if old in m:
        m = m.replace(old, new, 1)
        io.open(MA, "w", encoding="utf-8", newline="\n").write(m)
        print("MainActivity patched")
    else:
        print("MISS MainActivity anchor")
else:
    print("MainActivity already patched")

# ---- manifest version ----
s = io.open(MAN, encoding="utf-8").read()
s = s.replace('android:versionCode="2"', 'android:versionCode="3"').replace('android:versionName="1.1"', 'android:versionName="1.2"')
io.open(MAN, "w", encoding="utf-8", newline="\n").write(s)
print("manifest:", 'versionCode="3"' in s, 'versionName="1.2"' in s)
