# -*- coding: utf-8 -*-
"""Build the 狗屁数学 1.0 promo (code-rendered M3 scenes, 60fps, G logo, no owl, no PPT)."""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import promo_lib as L

ICON = r"E:\goupibxb\mathapp\android\res\drawable\logo.png"
OUT = r"E:\goupibxb\mathapp\site\promo\math-promo-2026.mp4"
WORK = r"E:\goupibxb\tools\promo\work-math"

SPEC = {
    "scenes": [
        dict(key="m1", kind="hero", brand="狗屁数学", icon=ICON,
             voice="狗屁数学一点零，一个课时一个视频的初中数学学习应用。免费，无广告。",
             title="狗屁数学 1.0", subs=["一个课时一个视频 · 10000+ 题库", "Material 3 · 加固版 · 免费无广告"],
             chips=["课时视频", "互动答题", "考试模拟", "学习路径"], chips_y=800, min_dur=6.0),
        dict(key="m2", kind="bullets", brand="狗屁数学",
             voice="每一节教材内容，配一个视频：先看知识讲解和演示动画，再看例题精讲，然后互动答题，最后是课后练习和小结。每一课都有配套课件可以下载。",
             title="一个课时，一个视频", sub="知识讲解 → 例题精讲 → 互动答题 → 课后练习 → 小结",
             items=[dict(num="讲", t="知识讲解 + 演示动画", d="把这一节讲清楚，镜头有切换动画", bg=L.P_CONTAINER, color=L.PRIMARY),
                    dict(num="例", t="例题精讲 + 课后练习", d="步骤逐条出现，答案交卷前不剧透", bg=L.GREEN_C, color=L.GREEN),
                    dict(num="练", t="互动答题 + 配套课件", d="看视频时弹出互动题，PPT 可下载", bg=L.AMBER_C, color=(150, 90, 0))],
             min_dur=8.0),
        dict(key="m3", kind="bullets", brand="狗屁数学",
             voice="一万多道题，分简单、中等、进阶三档，可以按知识点筛选，也可以输入题号跳题。考试模拟覆盖三十一个省、三种难度、每档两套卷；开考可以保存进度，交卷之后才显示答案和解析。",
             title="10000+ 题库 · 186 套考试", sub="分难度 · 可跳题 · 交卷后才看答案",
             items=[dict(num="题", t="10000+ 题库", d="简单 / 中等 / 进阶 · 按知识点筛选 · 跳题", bg=L.P_CONTAINER, color=L.PRIMARY),
                    dict(num="卷", t="186 套考试模拟", d="31 省 × 3 难度 × 2 套，按省份难度组卷", bg=L.GREEN_C, color=L.GREEN),
                    dict(num="考", t="进度保存 · 交卷后看答案", d="开考可选保存或不保存；交卷后统一给分与解析", bg=L.AMBER_C, color=(150, 90, 0))],
             min_dur=8.5),
        dict(key="m4", kind="bullets", brand="狗屁数学",
             voice="播放器支持边下边播、进度记忆、章节跳转和倍速；视频里遇到互动题会自动暂停，答对加经验值。首页有学习路径、连续天数和经验值。",
             title="看视频，也能做题", sub="边下边播 · 互动答题 · 学习路径",
             items=[dict(num="播", t="播放器更好用", d="边下边播、进度记忆、章节跳转、倍速、全屏", bg=L.P_CONTAINER, color=L.PRIMARY),
                    dict(num="答", t="视频里互动答题", d="到时间点自动暂停，答对加经验值，继续播放", bg=L.GREEN_C, color=L.GREEN),
                    dict(num="路", t="学习路径 · 连续天数", d="一个课时一个节点，完成加经验值，旧版全书复习课保留", bg=L.AMBER_C, color=(150, 90, 0))],
             min_dur=8.0),
        dict(key="m5", kind="cards", brand="狗屁数学",
             voice="做题库和考试时禁止截图录屏；检测到手机已解锁，或者处于调试、注入环境，应用会强制拦截，无法继续使用。题库使用高级加密，并做了深度混淆和原生门禁。",
             title="安全加固", sub="Root 强制禁止 · 做题禁止截图 · 深度混淆",
             items=[dict(icon="截", t="做题禁止截图", d="题库 / 考试 / 视频互动题启用安全窗口", bg=L.P_CONTAINER, color=L.PRIMARY),
                    dict(icon="锁", t="Root 强制禁止", d="Root 设备整机不可用；调试 / 注入环境拦截", bg=L.GREEN_C, color=L.GREEN),
                    dict(icon="密", t="加密 + 深度混淆", d="AES-256-GCM · R8 混淆 · 原生门禁", bg=L.AMBER_C, color=(150, 90, 0))],
             cols=3, card_h=320, min_dur=8.0),
        dict(key="m6", kind="cards", brand="狗屁数学",
             voice="七到九年级六册电子课本，三十四章知识清单，五百五十一页习题原文，一百四十三节教师答案。目前七上十九个课时和全书复习课已经上线，其余册分批更新。",
             title="课程与资源，全都配齐", sub="电子课本 · 知识清单 · 习题与答案",
             items=[dict(icon="课", t="6 册电子课本", d="新版北师大版 7–9 年级"),
                    dict(icon="视", t="7 上 19 课时", d="每节一个视频 + PPT；其余册更新中"),
                    dict(icon="知", t="34 章知识清单", d="章节知识点 + 课后练习"),
                    dict(icon="答", t="551 + 143", d="习题原文页 + 教师答案")],
             cols=2, card_h=240, min_dur=7.5),
        dict(key="m7", kind="cta", brand="狗屁数学", icon=ICON,
             voice="狗屁数学，学数学不狗屁。官网下载安装包，或直接打开网页版。",
             title="狗屁数学", sub="学数学，不狗屁", url="tmpgpbxb.github.io/math/apk/gpbxb-math.apk",
             url2="网页版：tmpgpbxb.github.io/math/web", footer="7–9 年级 · 北师大版 · 免费", min_dur=6.5),
    ]
}

if __name__ == "__main__":
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    L.build(SPEC, OUT, WORK)
