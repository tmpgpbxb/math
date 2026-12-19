package com.gpbxbxh.math;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.InputStream;

/**
 * 做题格式与给分说明：打开题库时自动弹出（可在弹窗里选“不再自动提示”），
 * 也可随时从题库顶部提示条 / 考试页入口重新查看；内含分类说明 + 5 张示例图。
 */
final class FormatHelp {
    private static final String PREFS = "gpbxb_prefs";
    private static final String KEY_AUTO = "bank_help_auto";

    private static final String[] IMAGES = {
            "help/fmt_1_fraction.jpg", "help/fmt_2_multicase.jpg", "help/fmt_3_expr.jpg",
            "help/fmt_4_keyword.jpg", "help/fmt_5_scoring.jpg"
    };

    private static final String TEXT =
            "【一】选择题\n直接点选项，或输入 A / B / C / D；输入选项内容（如“平行”“第一象限”）也识别。答对得满分，答错 0 分。\n\n"
            + "【二】整数 · 小数 · 百分数\n直接写数字：12、-3、0.75、25%。单位可省略（120、120°、120度 都算对）；元/本/米/厘米等不写不扣分。\n\n"
            + "【三】分数\n写成 3/4、-2/3、(x+1)/2：分子/分母，负号放最前面；也可写“四分之三”“负三分之二”；带分数化成假分数（1又1/2 → 3/2）。能化成有限小数的也可写小数（3/4 = 0.75）。分母不能为 0。\n\n"
            + "【四】根式\n用 √：√3、2√5、√(a+b)、∛8；不要写“根号3”（语音说“根号三”会自动转成 √3）。能化简的先化简。\n\n"
            + "【五】方程 · 根 · 方程组\n写成 x=2、x=-3；多根写 x=1 或 x=3（或 1,3）；方程组写 x=3,y=2（两个都对才满分）。\n\n"
            + "【六】坐标 · 点\n写成 (3,-2)、(-1,4)：带圆括号，x 在前、y 在后；写“x=3,y=-2”或“3,-2”也识别。\n\n"
            + "【七】代数式 · 不等式 · 范围\n代数式：x+3、3x-5、(x+1)/(x-1)、2x²-4x+1（不用写 y=）。\n"
            + "不等式：x>3、x≤5、2<x≤7；≥ 可写 >=，≤ 可写 <=；范围也可写成 -2≤x<3。\n\n"
            + "【八】多解 · 分类讨论（重点）\n"
            + "· 同一道题有多个结果时，用逗号或“或”分隔并全部写出：2,-3 或 2或-3；x=2 或 x=-3；3/4 或 -3/4。\n"
            + "· 分类讨论题：把每一种情况的结果都列出来，不能只写一种；缺解会按关键词命中比例给部分分。\n"
            + "· 例：|x|=3 → 3,-3；x²=4 → 2,-2；(x-2)(x+3)=0 → 2,-3；等腰三角形两边 2、5 → 2+2≤5 不成立，周长 12。\n"
            + "· 要求写过程时，用“当…时，…；当…时，…”表述（如：当 x≥1 时，…；当 x<1 时，…），按关键词给分。\n\n"
            + "【九】文字题 · 关键词 · 开放题\n写关键术语即可，不必照抄整句：平行、SSA、第一象限、增大、球；多个关键词用逗号分隔（平均数,中位数,众数），答全得满分。开放题写“答案不唯一”“例如…”等关键词即可；作图题写“如图所示”。\n\n"
            + "【十】判断题\n写“对/错”“是/否”。\n\n"
            + "【给分规则】\n"
            + "· 选择题：答对满分，答错 0 分。\n"
            + "· 填空/简答：按答案关键词命中比例给分——全中满分；部分命中按比例（至少 1 分）；未命中 0 分。\n"
            + "· 考试模拟：提交后才显示得分、参考答案、答案关键词与解析；题库练习：答完立即给分与解析。\n"
            + "· 语音作答：点“语音作答”说出关键词，识别结果会填入输入框并自动判分；识别不准可手动修改。\n";

    private FormatHelp() {}

    static boolean autoShow(Activity a) {
        SharedPreferences sp = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return sp.getBoolean(KEY_AUTO, true);
    }

    static void setAuto(Activity a, boolean v) {
        SharedPreferences sp = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit().putBoolean(KEY_AUTO, v).apply();
    }

    static void show(final Activity a) {
        if (a == null || a.isFinishing()) return;
        ScrollView sv = new ScrollView(a);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(a, 18), Ui.dp(a, 10), Ui.dp(a, 18), Ui.dp(a, 18));

        TextView head = Ui.text(a, "做题格式 & 给分说明", 18, Ui.PRIMARY, true);
        box.addView(head);
        TextView intro = Ui.text(a, "下面是各类答案的写法与给分规则，并附 5 张示例图。按格式作答，关键词命中即可得分；多解/分类讨论题要把每种情况都写出来。", 13, Ui.ON_SURFACE_VARIANT, false);
        intro.setLineSpacing(Ui.dp(a, 2), 1.05f);
        intro.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 8));
        box.addView(intro);

        TextView body = Ui.text(a, TEXT, 13, Ui.ON_SURFACE, false);
        body.setLineSpacing(Ui.dp(a, 3), 1.08f);
        box.addView(body);

        for (String name : IMAGES) {
            try {
                InputStream in = a.getAssets().open(name);
                Bitmap bm = BitmapFactory.decodeStream(in);
                try { in.close(); } catch (Exception ignored) {}
                if (bm == null) continue;
                ImageView iv = new ImageView(a);
                iv.setImageBitmap(bm);
                iv.setAdjustViewBounds(true);
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.topMargin = Ui.dp(a, 12);
                box.addView(iv, lp);
            } catch (Exception ignored) {
            }
        }
        TextView tail = Ui.text(a, "示例图：① 分数/小数/根式　② 多解/分类讨论　③ 方程/坐标/不等式　④ 文字/关键词/语音　⑤ 给分规则", 12, Ui.ON_SURFACE_VARIANT, false);
        tail.setPadding(0, Ui.dp(a, 12), 0, 0);
        box.addView(tail);
        sv.addView(box);

        AlertDialog.Builder b = new AlertDialog.Builder(a);
        b.setView(sv);
        b.setCancelable(true);
        b.setPositiveButton("开始做题", null);
        b.setNegativeButton("不再自动提示", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) { setAuto(a, false); }
        });
        AlertDialog dlg = b.create();
        try { dlg.show(); } catch (Exception ignored) {}
    }
}
