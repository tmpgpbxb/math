# -*- coding: utf-8 -*-
"""Build the new 狗屁补习班 promo (code-rendered M3 scenes, no PPT, no Rongge images)."""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import promo_lib as L

A = r"E:\goupibxb\gpbxb\assets"
M = r"E:\goupibxb\mathapp\content"
ICON = r"E:\goupibxb\mathapp\android\res\drawable\logo.png"
OUT = r"E:\goupibxb\gpbxb\assets\promo-2026.mp4"
WORK = r"E:\goupibxb\tools\promo\work-gpbxb"

SPEC = {
    "scenes": [
        dict(key="s1", kind="hero", brand="狗屁补习班", voice="狗屁补习班，一间从侏罗纪开到现在的初中数学补习班，就在君兰中学正对面。",
             title="狗屁补习班", subs=["一间从侏罗纪开到现在的", "初中数学补习班"],
             chips=["君兰中学正对面", "小班教学", "随到随学"], icon=ICON, image=os.path.join(A, "storefront.jpg"),
             img_box=(1150, 300, 670, 430), chips_y=790, min_dur=5.0),
        dict(key="s2", kind="bullets", brand="狗屁补习班", voice="数学学得像狗屁？先把狗屁放一边，把数学讲明白。同步课本，跟紧北师大版进度；专题突破，哪块不行补哪块；错题复盘，下次课先过一遍。",
             title="数学学得像狗屁？", sub="先把狗屁放一边，把数学讲明白。",
             items=[dict(num="课", t="同步课本", d="跟紧北师大版进度，课本例题逐题讲", bg=L.P_CONTAINER, color=L.PRIMARY),
                    dict(num="专", t="专题突破", d="计算、几何、函数、统计，哪块不行补哪块", bg=L.GREEN_C, color=L.GREEN),
                    dict(num="错", t="错题复盘", d="每次课后整理错题，下次课先过一遍", bg=L.AMBER_C, color=(150, 90, 0))],
             image=os.path.join(M, "board_green.png"), img_box=(1250, 260, 520, 640), min_dur=7.0),
        dict(key="s3", kind="bullets", brand="狗屁补习班", voice="金牌讲师荣哥，一线教学经验，擅长把难题讲通俗。先讲人话，再讲公式，课堂气氛经常热烈到哑口无言。",
             title="金牌讲师 · 荣哥", sub="先讲人话，再讲公式",
             items=[dict(num="讲", t="一线教学经验", d="擅长把难题讲通俗，不绕弯子", bg=L.P_CONTAINER, color=L.PRIMARY),
                    dict(num="人", t="先讲人话", d="先说明白为什么，再写公式", bg=L.GREEN_C, color=L.GREEN),
                    dict(num="笑", t="课堂气氛", d="热烈到哑口无言（物理意义上）", bg=L.AMBER_C, color=(150, 90, 0))],
             min_dur=6.5),
        dict(key="s4", kind="cards", brand="狗屁补习班", voice="教学资源全部配齐：新版北师大版六册电子课本、二百七十七题同步题库、五百五十一页习题原文、一百四十三节教师答案，还有十节视频和三十四章知识清单。",
             title="教学资源，全都配齐", sub="课本 · 题库 · 视频 · 答案 · 知识清单",
             items=[dict(icon="课", t="6 册电子课本", d="新版北师大版 7–9 年级"),
                    dict(icon="题", t="277 题题库", d="分知识点 · 即时判题"),
                    dict(icon="答", t="551+143", d="习题原文页 + 教师答案"),
                    dict(icon="视", t="10 节视频", d="TTS 讲解 · 6 节全书复习"),
                    dict(icon="知", t="34 章知识清单", d="章节知识点 + 课后练习"),
                    dict(icon="AI", t="AI 视觉重录", d="1110 页逐页重读，不再用老 OCR")],
             cols=3, card_h=290, min_dur=9.0),
        dict(key="s5", kind="cards", brand="狗屁补习班", voice="附加服务：附带早中午餐，全天二十五小时服务留宿，免费大马接送，让学生便利，家长安心。",
             title="附加服务", sub="学生只管努力，剩下的都交给狗屁补习班",
             items=[dict(icon="餐", t="附带早中午餐", d="学生只管努力，吃饭交给我们"),
                    dict(icon="宿", t="全天 25 小时留宿", d="有需要的学生可以直接睡在班里"),
                    dict(icon="马", t="免费大马接送", d="不方便接送？大马出发，无需费用"),
                    dict(icon="安", t="学生便利，家长安心", d="一条龙服务，家长只管放心")],
             cols=2, card_h=250, min_dur=7.0),
        dict(key="s6", kind="bullets", brand="狗屁补习班", voice="入学先签条约：自愿放弃普高承诺书、大马饲料费代缴协议，还有初中数学补习价格表。签之前先笑一笑。",
             title="入学先签条约", sub="签之前先笑一笑",
             items=[dict(num="约", t="自愿放弃普高承诺书", d="具有不可撤销的法律效力（虽然并没有）", bg=L.P_CONTAINER, color=L.PRIMARY),
                    dict(num="料", t="大马饲料费代缴协议", d="大马未进食的，可等待，可步行，也可相信大马", bg=L.GREEN_C, color=L.GREEN),
                    dict(num="价", t="初中数学补习价格表", d="示例参考数据，实际请到荣哥办公室当面沟通", bg=L.AMBER_C, color=(150, 90, 0))],
             image=os.path.join(A, "horse.jpg"), img_box=(1270, 250, 500, 640), min_dur=7.0),
        dict(key="s7", kind="cards", brand="狗屁补习班", voice="合作伙伴，绿化带食品供应无限公司，负责学生餐、大马饲料和课间加餐盒。",
             title="合作伙伴", sub="绿化带食品供应无限公司",
             items=[dict(icon="餐", t="学生餐", d="营养搭配，吃得放心", bg=L.GREEN_C, color=L.GREEN),
                    dict(icon="料", t="大马饲料", d="大马的专属口粮", bg=L.AMBER_C, color=(150, 90, 0)),
                    dict(icon="盒", t="课间加餐盒", d="课间补充能量", bg=L.P_CONTAINER, color=L.PRIMARY)],
             cols=3, card_h=300, min_dur=5.5),
        dict(key="s8", kind="cta", brand="狗屁补习班", icon=ICON, voice="狗屁补习班，君兰中学正对面。访问官网，或者下载狗屁数学 App，让数学不再狗屁。",
             title="狗屁补习班", sub="君兰中学正对面 · 荣哥办公室", url="tmpgpbxb.github.io/gpbxb",
             url2="狗屁数学 App：tmpgpbxb.github.io/math", footer="让数学不再狗屁", min_dur=6.5),
    ]
}

if __name__ == "__main__":
    L.build(SPEC, OUT, WORK)
