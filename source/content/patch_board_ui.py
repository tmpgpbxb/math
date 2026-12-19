# -*- coding: utf-8 -*-
import io

MAIN = r"C:\goupibxb\mathapp\android\src\com\gpbxbxh\math\MainActivity.java"
s = io.open(MAIN, encoding="utf-8").read()
start = s.index("    private View buildBoard() {")
end = s.index("    /* ------------------------------------------------------------ practice */")
new = '''    private View buildBoard() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tools.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 4));
        final String[] names = {"点", "线段", "直线", "射线", "圆", "三角形", "角", "中点", "平行", "垂直", "移动", "删除"};
        final int[] modes = {BoardView.MODE_POINT, BoardView.MODE_SEGMENT, BoardView.MODE_LINE, BoardView.MODE_RAY,
                BoardView.MODE_CIRCLE, BoardView.MODE_TRIANGLE, BoardView.MODE_ANGLE, BoardView.MODE_MIDPOINT,
                BoardView.MODE_PARALLEL, BoardView.MODE_PERP, BoardView.MODE_MOVE, BoardView.MODE_DELETE};

        boardView = new BoardView(this);
        boardView.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 16, this));

        final TextView[] chips = new TextView[names.length];
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            final int m = modes[i];
            final TextView b = Ui.text(this, names[i], 13, Ui.ON_SURFACE_VARIANT, true);
            b.setPadding(Ui.dp(this, 13), Ui.dp(this, 8), Ui.dp(this, 13), Ui.dp(this, 8));
            b.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 20, this));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 8);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    boardView.setMode(m);
                    for (int k = 0; k < chips.length; k++) {
                        boolean on = k == idx;
                        chips[k].setTextColor(on ? Ui.ON_PRIMARY_CONTAINER : Ui.ON_SURFACE_VARIANT);
                        chips[k].setBackgroundDrawable(on
                                ? Ui.roundStroke(Ui.PRIMARY_CONTAINER, Ui.PRIMARY, 20, MainActivity.this)
                                : Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 20, MainActivity.this));
                    }
                    if (idx == 6) Toast.makeText(MainActivity.this, "角：依次点 A、顶点、B", Toast.LENGTH_SHORT).show();
                    if (idx == 8 || idx == 9) Toast.makeText(MainActivity.this, "先点一条线段/直线，再点一个点", Toast.LENGTH_SHORT).show();
                    if (idx == 7) Toast.makeText(MainActivity.this, "依次点两个已有的点", Toast.LENGTH_SHORT).show();
                }
            });
            chips[i] = b;
            tools.addView(b, lp);
        }
        chips[0].setTextColor(Ui.ON_PRIMARY_CONTAINER);
        chips[0].setBackgroundDrawable(Ui.roundStroke(Ui.PRIMARY_CONTAINER, Ui.PRIMARY, 20, this));
        hsv.addView(tools);
        root.addView(hsv);

        TextView tip = Ui.text(this, "点一下或按住拖动画图 · 「移动」拖动顶点/空白处平移 · 「删除」点选对象 · 网格吸附已开启",
                11.5f, Ui.ON_SURFACE_VARIANT, false);
        tip.setPadding(Ui.dp(this, 16), Ui.dp(this, 2), Ui.dp(this, 16), Ui.dp(this, 6));
        root.addView(tip);

        LinearLayout boardBox = new LinearLayout(this);
        boardBox.setOrientation(LinearLayout.VERTICAL);
        boardBox.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);
        boardBox.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        boardView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        boardBox.addView(boardView);
        root.addView(boardBox);

        HorizontalScrollView ahsv = new HorizontalScrollView(this);
        ahsv.setHorizontalScrollBarEnabled(false);
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 12));
        TextView undo = Ui.button(this, "撤销", Ui.SECONDARY_CONTAINER, 0xFFBFCBEA, Ui.ON_SECONDARY_CONTAINER);
        undo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { boardView.undo(); }
        });
        actions.addView(undo);
        TextView redo = Ui.button(this, "重做", Ui.SECONDARY_CONTAINER, 0xFFBFCBEA, Ui.ON_SECONDARY_CONTAINER);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.leftMargin = Ui.dp(this, 8);
        redo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { boardView.redo(); }
        });
        actions.addView(redo, rlp);
        TextView clear = Ui.button(this, "清空", Ui.WHITE, 0xFFEDEDED, Ui.ERROR);
        clear.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 24, this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(this, 8);
        clear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { boardView.clearAll(); }
        });
        actions.addView(clear, lp);
        TextView zi = Ui.button(this, "放大", Ui.WHITE, 0xFFEDEDED, Ui.PRIMARY);
        zi.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 24, this));
        LinearLayout.LayoutParams zlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        zlp.leftMargin = Ui.dp(this, 8);
        zi.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { boardView.zoomBy(1.25f); }
        });
        actions.addView(zi, zlp);
        TextView zo = Ui.button(this, "缩小", Ui.WHITE, 0xFFEDEDED, Ui.PRIMARY);
        zo.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 24, this));
        LinearLayout.LayoutParams zolp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        zolp.leftMargin = Ui.dp(this, 8);
        zo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { boardView.zoomBy(0.8f); }
        });
        actions.addView(zo, zolp);
        ahsv.addView(actions);
        root.addView(ahsv);

        return root;
    }

'''
s = s[:start] + new + s[end:]
io.open(MAIN, "w", encoding="utf-8", newline="\n").write(s)
print("MainActivity board toolbar patched")
