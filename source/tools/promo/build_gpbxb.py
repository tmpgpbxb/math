# -*- coding: utf-8 -*-
"""Build the 狗屁补习班 promo (code-rendered M3 scenes, 60fps, G logo; no Rongge images, no owl)."""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import promo_lib as L

ICON = r"E:\goupibxb\mathapp\android\res\drawable\logo.png"
OUT = r"E:\goupibxb\gpbxb\assets\promo-2026.mp4"
OUT2 = r"E:\goupibxb\mathapp\site\promo\gpbxb-promo-2026.mp4"
WORK = r"E:\goupibxb\tools\promo\work-gpbxb"

SPEC = {
    "scenes": [
        dict(key="s1", kind="hero", brand="狗屁补习班", icon=ICON,
             voice="狗屁补习班，一间从侏罗纪开到现在的初中数学补习班，就在君兰中学正对面。",
             title="狗屁补习班", subs=["一间从侏罗纪开到现在的", "初中数学补习班"],
             chips=["君兰中学正对面", "小班教学", "随到随学"], chips_y=800, min_dur=5.5),
        dict(key="s2", kind="bullets", brand="狗屁补习班",
             voice="数学学得像狗屁？先把狗屁放一边，把数学讲明白。同步课本，跟紧北师大版进度；专题突破，哪块不行补哪块；错题复盘，下次课先过一遍。",
             title="数学学得像狗屁？", sub="先把狗屁放一边，把数学讲明白。",
             items=[dict(num="课", t="同步课本", d="跟紧北师大版进度，课本例题逐题讲", bg=L.P_CONTAINER, color=L.PRIMARY),
                    dict(num="专", t="专题突破", d="计算、几何、函数、统计，哪块不行补哪块", bg=L.GREEN_C, color=L.GREEN),
                    dict(num="错", t="错题复盘", d="每次课后整理错题，下次课先过一遍", bg=L.AMBER_C, color=(150, 90, 0))],
             min_dur=7.5),
        dict(key="s3", kind="cards", brand="狗屁补习班",
             voice="教学资源全部配齐：新版北师大版六册电子课本、一万多道同步题库、三十四章知识清单、五百五十一页习题原文、一百四十三节教师答案，还有七上十九个课时视频和全书复习课。",
             title="教学资源，全都配齐", sub="课本 · 题库 · 视频 · 答案 · 知识清单",
             items=[dict(icon="课", t="6 册电子课本", d="新版北师大版 7–9 年级"),
                    dict(icon="题", t="10000+ 题库", d="分知识点 · 即时判题"),
                    dict(icon="答", t="551 + 143", d="习题原文页 + 教师答案"),
                    dict(icon="视", t="7 上 19 课时", d="每节一个视频 + PPT；其余册更新中"),
                    dict(icon="知", t="34 章知识清单", d="章节知识点 + 课后练习"),
                    dict(icon="考", t="186 套考试卷", d="31 省 × 3 难度 × 2 套")],
             cols=3, card_h=290, min_dur=9.0),
        dict(key="s4", kind="cards", brand="狗屁补习班",
             voice="附加服务：附带早中午餐，全天二十五小时服务留宿，免费大马接送，让学生便利，家长安心。",
             title="附加服务", sub="学生只管努力，剩下的都交给狗屁补习班",
             items=[dict(icon="餐", t="附带早中午餐", d="学生只管努力，吃饭交给我们"),
                    dict(icon="宿", t="全天 25 小时留宿", d="有需要的学生可以直接睡在班里"),
                    dict(icon="马", t="免费大马接送", d="不方便接送？大马出发，无需费用"),
                    dict(icon="安", t="学生便利，家长安心", d="一条龙服务，家长只管放心")],
             cols=2, card_h=250, min_dur=7.5),
        dict(key="s5", kind="bullets", brand="狗屁补习班",
             voice="入学先签条约：自愿放弃普高承诺书、大马饲料费代缴协议，还有初中数学补习价格表。签之前先笑一笑。",
             title="入学先签条约", sub="签之前先笑一笑",
             items=[dict(num="约", t="自愿放弃普高承诺书", d="具有不可撤销的法律效力（虽然并没有）", bg=L.P_CONTAINER, color=L.PRIMARY),
                    dict(num="料", t="大马饲料费代缴协议", d="大马未进食的，可等待，可步行，也可相信大马", bg=L.GREEN_C, color=L.GREEN),
                    dict(num="价", t="初中数学补习价格表", d="示例参考数据，实际请到办公室当面沟通", bg=L.AMBER_C, color=(150, 90, 0))],
             min_dur=7.5),
        dict(key="s6", kind="cards", brand="狗屁补习班",
             voice="合作伙伴，绿化带食品供应无限公司，负责学生餐、大马饲料和课间加餐盒。",
             title="合作伙伴", sub="绿化带食品供应无限公司",
             items=[dict(icon="餐", t="学生餐", d="营养搭配，吃得放心", bg=L.GREEN_C, color=L.GREEN),
                    dict(icon="料", t="大马饲料", d="大马的专属口粮", bg=L.AMBER_C, color=(150, 90, 0)),
                    dict(icon="盒", t="课间加餐盒", d="课间补充能量", bg=L.P_CONTAINER, color=L.PRIMARY)],
             cols=3, card_h=300, min_dur=5.5),
        dict(key="s7", kind="cta", brand="狗屁补习班", icon=ICON,
             voice="狗屁补习班，君兰中学正对面。访问官网，或者下载狗屁数学应用，让数学不再狗屁。",
             title="狗屁补习班", sub="君兰中学正对面", url="tmpgpbxb.github.io/gpbxb",
             url2="狗屁数学 App：tmpgpbxb.github.io/math", footer="让数学不再狗屁", min_dur=6.5),
    ]
}

if __name__ == "__main__":
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    os.makedirs(os.path.dirname(OUT2), exist_ok=True)
    L.build(SPEC, OUT, WORK)
    try:
        import shutil
        shutil.copy2(OUT, OUT2)
        print("copied ->", OUT2)
    except Exception as e:
        print("copy failed", e)
