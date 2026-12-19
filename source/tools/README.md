# 工具与素材归档（E 盘）

本目录保存本次任务实际使用到的工具、脚本、字体与生成产物，全部位于 E 盘（`E:\goupibxb\tools\`）。

## 宣传片（不用 PPT，纯代码逐帧渲染）

- 生成器：`promo/promo_lib.py`（PIL 逐帧绘制 → ffmpeg rawvideo 管道；M3 场景：hero / bullets / cards / cta；原创 BGM 合成 + TTS 混音 + 硬字幕）
- 脚本：`promo/build_gpbxb.py`（狗屁补习班，8 个场景，约 74 秒）、`promo/build_math.py`（狗屁数学 App，8 个场景，约 74 秒）
- 配音：Windows SAPI 中文语音 `Microsoft Huihui Desktop`；脚本 `promo/tts_promo.ps1`（Rate=3）
- 产物：
  - `E:\goupibxb\gpbxb\assets\promo-2026.mp4`（1080p，H.264 + AAC，29.3 MB；poster：`promo-poster.jpg`）
  - `E:\goupibxb\mathapp\site\promo\math-promo-2026.mp4`（28.7 MB；poster：`promo-poster.jpg`）
  - 副本：`E:\goupibxb\mathapp\site\promo\gpbxb-promo-2026.mp4`
- 中间产物：`promo/work-gpbxb/`、`promo/work-math/`（TTS 分句 wav、bgm.wav、混音 audio.wav）
- 用到的外部工具：
  - ffmpeg：`tools/ffmpeg/ffmpeg.exe`（连同依赖 DLL，从剪映自带版本完整复制；可独立运行）
  - 字体：`tools/fonts/msyh.ttc`、`msyhbd.ttc`（微软雅黑 / 粗体）
  - Python 3.12（DSH 运行时）+ Pillow + numpy

## 加密工具

- `secure/SecureTool.java`：AES-256-GCM 加解密（`GPBXSEC1` + 12 字节 nonce + 密文/tag）
- 发布密钥：`E:\goupibxb\signing\secure.key`（**私有，不进仓库**）
- 公钥证书：`E:\goupibxb\signing\gpbxb-release-cert.der`（公开）
- 密文：`mathapp\site\data\secure\{problems,exercises,answers}.enc`，同时打包进 APK `assets/secure/`
- 明文备份（私有）：`mathapp\content\secure_plain\`、`E:\gpbxb-private\plain-data\`

## GitHub / 发布脚本

- `gh_tools.py`：GitHub API 封装（blob/tree/commit/contents）
- `rebuild_repo.py`：开源根提交发布（含密文、源码、宣传片；不包含任何密钥）
- `make_source_tree.py`：生成 `source/` 开源目录
- `set_favicon.py`：由 App 图标生成各站 favicon / apple-touch-icon

## Android 构建

- JDK 11：`C:\Program Files\Java\jdk-11.0.32`
- Android SDK：`D:\Android\sdk`（build-tools 37.0.0，platform android-34）
- 脚本：`mathapp\build_apk.ps1`（读取 `signing\signing.env` 与 `signing\secure.key`；生成 `SecureKey.java`；打包含 `assets/secure/*.enc`；v1.4：versionCode 5）

## 私人素材归档（不在公开仓库）

- `E:\gpbxb-private\rongge\`：`rongge*.jpg/png`（荣哥相关图片，8 张中的 5 张 + 截图）
- `E:\gpbxb-private\ppt\ppt\deck.pptx`：旧宣传片 PPT
- `E:\gpbxb-private\old-promo\`：旧版宣传片（含荣哥画面/PPT 素材）、旧生成脚本、旧截图
- `E:\gpbxb-private\screenshots\old-gpbxb\`：旧官网/截图（含荣哥画面）
- `E:\gpbxb-private\screenshots\`：旧截图（含荣哥相关）、`park.jpg`（地理园人物照）与 `store.jpg`（重复门店照）
- `E:\gpbxb-private\plain-data\`：题库/习题/答案明文备份

## 备注

- 旧宣传片、旧 PPT、荣哥相关图片已从工作区与公开仓库移除，仅保存在 `E:\gpbxb-private\`。
- 新宣传片未使用任何荣哥图片，也未使用 PPT；全部画面由代码绘制。
