# -*- coding: utf-8 -*-
"""Build the 狗屁数学 App promo (code-rendered M3 scenes, no PPT)."""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import promo_lib as L

M = r"E:\goupibxb\mathapp\content"
ICON = r"E:\goupibxb\mathapp\android\res\drawable\logo.png"
OUT = r"E:\goupibxb\mathapp\site\promo\math-promo-2026.mp4"
WORK = r"E:\goupibxb\tools\promo\work-math"

SPEC = {
    "scenes": [
        dict(key="m1", kind="hero", brand="狗屁数学", voice="狗屁数学，初中数学学习工具。七到九年级，北师大版，免费无广告。",
             title="狗屁数学", subs=["初中数学学习工具", "7–9 年级 · 北师大版 · 免费无广告"],
             chips=["几何画板", "同步题库", "TTS 视频", "AI 重录课本"], icon=ICON, image=os.path.join(M, "web_home_new.png"),
             img_box=(1240, 240, 540, 620), chips_y=800, min_dur=5.0),
        dict(key="m2", kind="bullets", brand="狗屁数学", voice="几何画板，随手画，随手量。拖动点、线、圆，图形实时联动；量角、测距、标注，一键完成；函数图象、几何构图，还有绿色主题。",
             title="几何画板", sub="随手画，随手量",
             items=[dict(num="拖", t="图形实时联动", d="拖动点、线、圆，图形跟着变化", bg=L.P_CONTAINER, color=L.PRIMARY),
                    dict(num="量", t="量角 · 测距 · 标注", d="一键测量，自动吸附，作图更省事", bg=L.GREEN_C, color=L.GREEN),
                    dict(num="函", t="函数图象 / 几何构图", d="一次函数、二次函数、圆与多边形", bg=L.AMBER_C, color=(150, 90, 0))],
             image=os.path.join(M, "board_green.png"), img_box=(1250, 250, 520, 650), min_dur=7.0),
        dict(key="m3", kind="bullets", brand="狗屁数学", voice="二百七十七题同步题库，按知识点分类，即时判题；还有十节 TTS 讲解视频，其中六节全书复习课，三十分钟内讲透。",
             title="277 题题库 + 10 节视频", sub="按知识点练，跟着视频学",
             items=[dict(num="练", t="277 题同步题库", d="按知识点分类 · 即时判题 · 解析", bg=L.P_CONTAINER, color=L.PRIMARY),
                    dict(num="看", t="10 节 TTS 讲解视频", d="6 节全书复习课，每节 30 分钟内", bg=L.GREEN_C, color=L.GREEN),
                    dict(num="存", t="后台缓存 · 断点续传", d="退出 App 也继续下载，不杀进程", bg=L.AMBER_C, color=(150, 90, 0))],
             image=os.path.join(M, "cdp_video.png"), img_box=(1250, 250, 520, 650), min_dur=7.0),
        dict(key="m4", kind="cards", brand="狗屁数学", voice="新版北师大版电子课本，七上、七下、八上、八下、九上、九下，六册全覆盖；一千一百一十页逐页文字，还有按章切分的课本原文。",
             title="新版北师大版电子课本", sub="6 册全覆盖 · 逐页文字 · 按章原文",
             items=[dict(icon="册", t="6 册课本", d="7上 / 7下 / 8上 / 8下 / 9上 / 9下", bg=L.P_CONTAINER, color=L.PRIMARY),
                    dict(icon="页", t="1110 页逐页文字", d="AI 视觉逐页重录，不再用老 OCR", bg=L.GREEN_C, color=L.GREEN),
                    dict(icon="章", t="按章原文", d="6 册章节切分，复习更方便", bg=L.AMBER_C, color=(150, 90, 0))],
             cols=3, card_h=320, min_dur=6.5),
        dict(key="m5", kind="cards", brand="狗屁数学", voice="全部由 AI 视觉逐页重录：五百五十一页习题原文，一百四十三节教师用书答案，三十四章知识清单，公式统一使用 Unicode。",
             title="AI 视觉逐页重录", sub="不再用传统 OCR，逐页读图重录",
             items=[dict(icon="题", t="551 页习题原文", d="随堂练习 / 习题 / 复习题", bg=L.P_CONTAINER, color=L.PRIMARY),
                    dict(icon="答", t="143 节教师答案", d="6 册教师用书 · 复习题完整版", bg=L.GREEN_C, color=L.GREEN),
                    dict(icon="知", t="34 章知识清单", d="知识点 + 68 道课后练习", bg=L.AMBER_C, color=(150, 90, 0)),
                    dict(icon="字", t="公式 Unicode 化", d="∠ ⊥ ∥ △ ≌ ∽ √ ² ³ 等", bg=L.P_CONTAINER, color=L.PRIMARY)],
             cols=2, card_h=240, min_dur=7.5),
        dict(key="m6", kind="bullets", brand="狗屁数学", voice="下载更快、更稳：镜像优先，jsDelivr 到 GitHub 自动回退；后台缓存，退出 App 也继续下载；应用内更新，一键检查新版本。",
             title="下载更快、更稳", sub="镜像优先 · 后台缓存 · 应用内更新",
             items=[dict(num="镜", t="镜像优先，自动回退", d="jsDelivr → fastly → gcore → GitHub → Pages", bg=L.P_CONTAINER, color=L.PRIMARY),
                    dict(num="后", t="后台下载 · 断点续传", d="退出 App 也继续缓存视频和课本，通知栏显示进度", bg=L.GREEN_C, color=L.GREEN),
                    dict(num="新", t="应用内更新", d="60 秒检查新版本，支持浏览器更新 / 应用内更新", bg=L.AMBER_C, color=(150, 90, 0))],
             min_dur=7.0),
        dict(key="m7", kind="bullets", brand="狗屁数学", voice="题库、习题原文、教师答案全部加密，只有官方发布版才能解密；源码已经开源，签名和解密密钥除外。",
             title="加密保护 · 开源透明", sub="试题资源只有官方 release 才能解密",
             items=[dict(num="锁", t="AES-256-GCM 加密", d="277 题 + 551 页习题 + 143 节答案内置加密资源", bg=L.P_CONTAINER, color=L.PRIMARY),
                    dict(num="签", t="官方签名校验", d="非官方签名 / 自编译版本拒绝解密", bg=L.GREEN_C, color=L.GREEN),
                    dict(num="源", t="源码开源", d="github.com/tmpgpbxb/math · 签名与密钥不公开", bg=L.AMBER_C, color=(150, 90, 0))],
             min_dur=7.5),
        dict(key="m8", kind="cta", brand="狗屁数学", icon=ICON, voice="狗屁数学，学数学不狗屁。官网下载 APK，或直接打开网页版。",
             title="狗屁数学", sub="学数学，不狗屁", url="tmpgpbxb.github.io/math/apk/gpbxb-math.apk",
             url2="网页版：tmpgpbxb.github.io/math/web", footer="7–9 年级 · 北师大版 · 免费", min_dur=6.5),
    ]
}

if __name__ == "__main__":
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    L.build(SPEC, OUT, WORK)
