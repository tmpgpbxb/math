# 狗屁数学 · 开源说明

狗屁数学是一个面向初中数学的学习工具：几何画板、同步题库、TTS 教学视频、新版北师大版电子课本、知识清单、AI 视觉重录的课本习题原文与教师用书参考答案，以及一个 Android 客户端和网页版。

- 官网 / 资源页：<https://tmpgpbxb.github.io/math/>
- 网页版：<https://tmpgpbxb.github.io/math/web/>
- 官方 APK：<https://tmpgpbxb.github.io/math/apk/gpbxb-math.apk>
- 狗屁补习班官网：<https://tmpgpbxb.github.io/gpbxb/>
- 招生站：<https://tmpgpbxb.github.io/zhaosheng/>
- 合作伙伴：<https://tmpgpbxb.github.io/lvhuadai/>

## 开源范围

**除签名与解密密钥外，全部开源**：

| 内容 | 位置 | 说明 |
| --- | --- | --- |
| Android 客户端源码 | `source/android/` | Java 源码、资源、Manifest、打包脚本 |
| 内容生产脚本 | `source/content/` | 课本 PDF 渲染、AI 视觉转录任务生成、习题/答案/章节重建、TTS 视频生成等 |
| 宣传片生成器 | `source/tools/promo/` | 纯代码逐帧渲染（PIL + ffmpeg + TTS + 原创 BGM），不使用 PPT |
| 加密工具 | `source/tools/secure/` | AES-256-GCM 加解密工具（`SecureTool.java`） |
| 网页版源码 | `web/` | `index.html` / `app.js` / `style.css` |
| 加密后的试题资源 | `data/secure/*.enc` | 题库 / 习题原文 / 教师答案（密文） |
| 其他公开数据 | `data/`、`videos/`、`pdfs/` | 课本、视频、知识清单、课本逐页文字等 |

**不公开 / 不进入仓库**：

- `signing/gpbxb-math.keystore`（Android 发布签名密钥库）及口令
- `signing/secure.key`（试题资源加密密钥）
- 明文试题数据（`problems.json` / `exercises.json` / `answers.json`）
- 私人图片与旧 PPT（已移至维护者 E 盘私有目录：`E:\gpbxb-private\`）

## 试题资源加密设计

题库（277 题）、课本习题原文（551 页）、教师用书参考答案（143 节）使用 **AES-256-GCM** 加密：

1. 加密后的文件位于 `data/secure/{problems,exercises,answers}.enc`，并打包进官方 APK 的 `assets/secure/`。
2. 解密密钥 `secure.key`（32 字节随机值）与发布签名材料一起由维护者离线保存；**不在仓库中**。
3. 官方发布版构建时，`build_apk.ps1` 从 `signing/secure.key` 读取密钥并注入生成的 `SecureKey.java`（仓库只包含 `SecureKey.java.tmpl` 模板）。
4. 运行时 `SecureData` 还会校验 APK 签名证书指纹是否等于官方发布证书（SHA-256 `32c31a24…fb66b852`）。debug 构建、自签名构建或 fork 即使拿到密钥，也会因证书不匹配被拒绝。
5. 网页版不包含密钥，因此不再提供题库/习题/答案明文（页面显示“已加密，仅官方 App 可解密”）。

因此：**只有带官方发布签名、且内置官方密钥的 release APK 才能解密试题资源**。源码仓库、网页版、自编译版本均无法解密。

## 构建官方 release

需要维护者私下保存的以下材料（不在仓库）：

```
signing/
  gpbxb-math.keystore       # 发布签名密钥库（alias: gpbxb）
  signing.env               # KS_PASS / KEY_PASS / KS_ALIAS / CERT_SHA256
  secure.key                # 32 字节加密密钥（64 位十六进制；用于生成 native 密钥）
```

另外需要：
- Android NDK r26d（用于编译 `libgpbxbnative.so`）——默认路径 `E:\goupibxb\tools\android-ndk-r26d`，或设置 `GPBXB_NDK`。
- Android SDK build-tools 37.0.0（内含 R8，位于 `lib/d8.jar`）。

```powershell
# 生成/更新加密资源（明文数据由维护者本地保管）
java -cp tools\secure SecureTool encrypt <secure.key> problems.json data\secure\problems.enc
# 构建 APK（生成 native 密钥 → R8 混淆 → 打包 assets/secure/*.enc 与 lib/*/libgpbxbnative.so）
powershell -File source\android\build_apk.ps1 -ProjectRoot <repo>\source\android -SigningDir <signing>
```

没有上述密钥材料时，`build_apk.ps1` 仍可构建 APK，但 `SecureKey.HEX` 为占位符，题库/习题/答案会提示“仅官方发布版可解密”。

## 1.1：500 万题库 · 1116 套卷 · GPBXSEC2 加密 · 全站镜像 · 宣传片 60fps 高码率

**版本 1.1 加固版（versionCode 21，紧急更新）**。

### 500 万题库（10,500 精选 + 4,989,500 同类型生成）
- `tools/variants/gen_variants.py`：40 个模板题型（7–9 年级：有理数运算/整式/方程/不等式/根式/勾股/坐标/一次函数/二元一次方程组/统计/因式分解/反比例/二次函数/圆/相似…），参数以 range/list/step/nz 定义；模板数 = 各参数取值数之积；合计 **4,989,500**（含 3 个三位数运算大题型各 100 万 + 混合运算等填充题型）+ 精选 10,500 = **5,000,000**。
- 表达式求值：Python `fractions.Fraction` 与 Android `VariantBank.java`（`Rat` 有理数 + 递归下降解析 `+ - * / ^ ( )`）同一语法；`variant_samples.json` 120 个样本 Python/Java 逐字对拍通过。
- App：`VariantActivity`（「同类型题 · 500 万」入口在题库页顶部与首页 500万题库卡片）：题型列表 → 按变体序号解码参数 → 本地生成题干/答案/解析；支持换一题、对答案、看答案与解析；FLAG_SECURE + Root/调试拦截。
- 数据：`templates.json` 仅 16KB（加密后 3.8KB），不存 500 万条文本；`variant id = 模板id#序号`。
- **诚实说明**：4,989,500 是「模板 + 参数组合」生成的同类型题（同一题型不同数字/条件），不是 500 万条独立人工录入题；App 内可按题型逐题生成；精选 10,500 题仍是主要人工题库。

### 考试卷 1116 套
- `tools/variants/gen_exams.py`：31 省 × 3 难度 × 12 套 = 1116 套；每套 10 选择（3 分）+ 10 填空/简答（7 分）；qid 全部来自 10,500 精选库，ExamActivity 选卷/交卷/回查无需改动；已校验 1116 套 × 20 题无重复、qid 全存在。

### GPBXSEC2 信封加密（v2）
- `tools/secure/SecureTool2.java`：每文件随机 DEK（32B）+ AES-256-GCM 负载；DEK 用主密钥 AES-256-GCM 包裹（48B）；格式 `GPBXSEC2 + payloadNonce(12) + wrapNonce(12) + wrappedDEK(48) + payloadCT`；AAD：`gpbxb:v2:data:<name>` / `gpbxb:v2:key:<name>`。
- 主密钥已轮换（`signing/secure.key`，旧 key 备份 `signing/secure.v1.key`）；`secure_pack2.py` 重新加密 problems/exams/exercises/answers/templates 并做「加密-解密-解压」回环；`SecureData.java` 支持 v2（保留 v1 兼容分支），v2 解密需包名匹配 AAD；native 门禁（拆分随机数组 + volatile + 运行时 XOR + 证书哈希 + TracerPid/Frida 检测）不变。
- 旧 1.0 APK 不能解 1.1 资源；1.1 的 `emergency.json` 会强制旧版升级。
- 仍需诚实：纯客户端密钥可被逆向/运行时提取；信封加密提升门槛，不改变「需服务端判分才彻底」的结论。

### 全站媒体镜像
- `tools/mirror_assets.js` 注入 math（index + web）、gpbxb、zhaosheng、lvhuadai 页面：img / video source / poster / CSS 背景图依次尝试 `cdn.jsdelivr → fastly.jsdelivr → gcore.jsdelivr → raw.githubusercontent → 原始地址`；超时或 error 才换下一个；APK 下载继续用原有 mirror 选择逻辑。

### 宣传片（60fps · High 码率重做）
- `promo_lib.py`：FPS 24→60；`-profile:v 100 -b:v 7M`（实际约 4.5Mbps High，旧 3Mbps Constrained Baseline）；TTS 用 `tts_promo_clear.ps1`（Rate=2、不再截断、BGM 0.26）；新场景：500 万题库、1116 套卷、7 上 19 课时、Root/截图/加固；去掉猫头鹰/荣哥/马/门店；统一 G 图标；`君兰中学`→`珺烂中学`。
- 产物：`site/promo/math-promo-2026.mp4`（95.5s，53.7MB）、`gpbxb/assets/promo-2026.mp4`（79.5s，43.9MB）；页面 `?v=11` 清缓存。
- 仍无法在无设备/无扬声器环境试听；已做时长/音量/静音检测与抽帧。

### 其他
- **教材 125 节全部上线**（自动 125 + 6 精选 + 6 全书复习 + 4 旧版 = 141 个视频、131 个课时条目）。
- 全站「君兰中学」→「珺烂中学」。
- 源码构建：`source` 增加 variants 工具、SecureTool2、模板样本；source sample 用 v2 加密（277 题小样，官方 APK 10500 题）。

## 1.0 更新日志（重写）与审计修正

**版本：1.0 加固版（versionCode 20）**。APK 详情可见 `versionName = 1.0 加固版`、`application-description` 与 manifest `meta-data gpbxb.hardened`；历史 1.x–3.x Release 全部删除归档。

### 1.0 主要更新
- 课时视频按教材每节一个课时；1.0 时 **7 上 19 + 7 下 20 个课时已上线**（另有 6 精选、6 全书复习、4 旧版，共 55 个视频）；1.1 已追加 8 上 24 + 8 下 21 + 9 上 21 + 9 下 20，教材 125 节全部上线（共 141 个视频）。
- 修复：`auto_lessons.py --merge` 改用全局节 ID（此前按章内 `index` 生成，导致 7 上 s07–s19 未正确挂载且 ID 重复；现已 55 个 ID 唯一、资源全部存在）。
- 视频/PPT 吉祥物统一为透明通道 G 图标；升级 1.0 首次启动清空旧视频缓存（`cache_ver`），旧猫头鹰视频不再出现。
- 做题禁止截图（题库/考试/视频互动题 `FLAG_SECURE`）；Root 强制禁止 + 调试/注入环境拦截；`allowBackup=false`、明文流量关闭。
- R8 深度混淆、`-repackageclasses 'x'`、自定义混淆字典（已清理非法标识符）、去除元数据。
- native 密钥改为**两个随机数组 + volatile 读取 + 运行时异或**，`.so` 中不再有明文/连续 32 字节密钥；`getKey(certSha)` 校验官方证书哈希并检测 TracerPid/Frida；`NativeGuard.isHooked()`。
- 宣传片重做为 60fps，修复 TTS 语速/截断抽风；去掉旧版猫头鹰与荣哥/旧素材，统一 G 图标。
- 仓库补全 mipmap 启动图标与 logo，修复公开仓库无法直接构建的问题。

### 对 1.0 之前 README 说法的修正（审计反馈）
1. **构建失败（缺 mipmap）**：已补 `source/android/res/mipmap-*/ic_launcher.png`、`drawable/logo.png`、`g_logo.png`；按 `build_apk.ps1` 可构建（无密钥时用占位密钥，只能解开公开小样 277 题）。
2. **“只有官方 APK 才能解密”**：仅在运行时的证书门禁 + native 门禁这一层成立；**离线静态提取是可能的**（native 可逆向；两个随机数组可被异或还原），因此 1.0 不再作绝对承诺。新增的 volatile 拆分数组只保证 `.so` 里不出现明文连续密钥（v3.3 的 XOR 被编译器常量折叠成明文密钥的问题已修复）。
3. **混淆统计**：MainActivity 同名成员 79 个、改名 403 个（此前“621→75”是旧口径，含方法与字段的混算）；`RootGuard→l`、`SecureData→I`、`Updater→x.w`，类全部压平进 `x.`；类总数 213→90。
4. **R8 警告**：已移除被忽略的 `-optimizationpasses`，删除字典中非法标识符 `1lI`；R8 日志无警告，字典实测生效（字段名 `I/II/Il/I1` 等）。
5. **题库差异**：`source/android/assets/secure/problems.enc` 是公开小样（277 题），官方 APK 内置完整 10500 题；两者均用同一密钥方案，但密钥不同/证书门禁不同，自编译包解不开官方密文。
6. **旧视频残留**：旧版猫头鹰只存在于 v3.0 时代生成的视频与 App 本地缓存；1.0 已全量替换视频并清空旧缓存。
7. **课时挂载 bug**：合并脚本曾用章内序号生成 ID，导致重复 ID、7 上后半课时未上线；1.0 已改用 `curriculum.json` 的全局节 ID 并重新合并（55 个 ID 唯一）。

## v3.3：自建加强（收紧 R8 反反编译 + native 门禁）

### R8 收紧（反反编译）
- 之前 `-keep class X { *; }` 保留了 Activity 全部成员；现在只保留 Manifest 组件**类名 + `<init>()`**（生命周期/回调 override 由 R8 自动保留），其余方法/字段全部混淆、裁剪。
  - 实测 `MainActivity`：同名方法从 621 个降到 75 个（仅生命周期/回调与少量入口），395 个被改名；`RootGuard→l`、`SecureData→a`、`Updater→i1` 等。
- 启用 `-repackageclasses 'x'`（未保留类全部压进单包 `x`）、`-allowaccessmodification`、`-optimizationpasses 5`、自定义混淆字典 `proguard-dict.txt`（`-obfuscationdictionary` / `-classobfuscationdictionary`，使用 l/I/O/Il/l1 等易混淆名）。
- 去掉 `InnerClasses/EnclosingMethod/Signature` 属性（反编译看不到内部类/泛型信息与行号）；`DownloadService`、`NativeKey`、`NativeGuard`、`R` 保留（JNI/Manifest/资源需要）。
- classes.dex 从 180KB 降到约 161KB（裁剪更狠）。

### Native 门禁（`libgpbxbnative.so`，约 5.5KB）
- `NativeKey.getKey(String certSha256)`：只有传入的签名证书 SHA-256 与 native 内期望值（构建时由 `signing.env` 的 `CERT_SHA256` 注入 `__CERT_SHA256__`）一致、且未检测到调试/注入时才返回 32 字节密钥；否则返回 NULL → 解密失败。
  - 即：只 patch Java 的证书校验不够，还要同时 patch `.so`；重打包/非官方签名直接拿不到密钥。
- `NativeGuard.isHooked()`：读取 `/proc/self/status` 的 `TracerPid`，并扫描 `/proc/self/maps` 中的 `frida/gadget/gdb/lldb/xposed/substrate/magisk/sandhook/...`；命中即判为调试/注入环境。
- `RootGuard` 同时检查 Root 与 native `isHooked()`：Root → 「检测到已 Root 设备」，调试/注入 → 「检测到调试/注入环境」；都替换为不可取消拦截页（仅「退出应用」），`SecureData.load` 也会拒绝解密。
- `SecureData` 把真实证书哈希传给 native 门禁；`NativeKey`/`NativeGuard` 保留类名（JNI 符号需匹配）。

### 仍然存在的边界（诚实说明）
- 这仍是「自建加强」，不是商业加壳：字符串/文件名/URL 仍可能在 dex 中可见（`emergency_pending.json`、`fake-update.json`、`NativeKey` 等），native 只有 5.5KB、可被逆向/替换，Root/调试检测可被 Magisk DenyList、Frida 隐藏、改包等绕过；真正的答案保护仍需「服务端判分（答案不下发）」或商业加固（360/乐固/梆梆等）。
- 未在真机验证 tightened R8 的运行时行为；已检查 mapping：Activity 类名保留、生命周期/回调同名保留、`NativeKey/NativeGuard/DownloadService/R` 保留、JNI 符号导出。

## v3.2：Root 强制禁止 · 做题禁止截图 · 安全设置

- **Root 检测与强制禁止**（`RootGuard.java`）：
  - 检测：常见 su 路径（/system/bin/su、/system/xbin/su、/sbin/su、/data/adb/magisk、/data/adb/modules、/sbin/.magisk、SuperSU/Kinguser 等）、Root 管理包（Magisk、SuperSU、KingRoot、RootCloak 等）、`Build.TAGS` 含 `test-keys`、`which su`；结果缓存 4 秒，`onResume` 会复查。
  - 一旦判定 Root：所有 Activity 在 `onCreate/onResume` 调 `RootGuard.enforce()`，直接换成**不可取消的拦截页**（「检测到已 Root 设备」+ 仅「退出应用」按钮；返回键无效）；`SecureData.load()` 也会在 Root 设备抛异常拒绝解密；拦截页另加 FLAG_SECURE。
  - 说明：这是客户端检测，Magisk Hide/DenyList、改包等高级手段可能绕过；要与「服务端判分」配合才彻底。
- **做题禁止截图**：`BankActivity`、`ExamActivity` 全页面启用 `FLAG_SECURE`（禁止截图/录屏/最近任务预览）；`VideoActivity` 在互动题弹层显示期间启用、关闭后清除。
- **其他安全**：`android:allowBackup="false"`（关闭 adb backup/云备份）、`android:usesCleartextTraffic="false"`（仅 HTTPS；全部 URL 均为 https）。
- 说明：当前仍是「R8 混淆 + 密钥 native 化」的轻量方案；R8 keep 仍保留 Activity 成员、native 密钥可被逆向，不等于商业加壳；彻底防扒需服务端判分（答案不下发）或商业加固（见加固评估）。

## v3.1：Material 3 界面 · 透明 G 图标 · 7 上课时批量上线

### Material 3
- `Ui.java` 改为绿色种子 M3 色调：`primary #386A20`、`primaryContainer #B8F397`、`secondaryContainer #D9E7CB`、`tertiaryContainer #BBEBEC`、`surface #F9FAF5`、`surfaceContainer #EDEEE9`、`outlineVariant #C3C8BB`、`onSurface #1A1C18` 等；卡片 16dp 圆角 + 1dp outlineVariant，按钮为 M3 药丸（20dp 圆角、ripple），移除 3D 厚底与圆角字体。
- 图标全部换成 Material 矢量图标（`res/drawable/ic_*.xml`：home/board/quiz/video/book/settings/fire/bolt/school/trophy/grid/back/download/fullscreen/play/pause/check/star/help/slideshow/refresh/…），`Ui.icon/iconButton` 提供 24dp 图标 + 48dp 触控区，替代 emoji，统一对齐；底部导航为 M3 NavigationBar（选中项胶囊指示器 + 图标着色）。
- 首页重做：tonal hero（G 图标 + 今日目标 LinearProgressIndicator）、学习路径（单元 tonal 卡片 + 交替节点；已完成=primary+check，未完成=surfaceContainerHigh+play）、2×3 功能卡片（tonal 圆底图标）。
- 视频页/播放器/考试/题库/设置等随 `Ui` 令牌统一更新；播放器控制改为矢量图标（播放/暂停/返回/全屏），完成页用 G 图标。

### 透明 G 图标（视频/PPT/UI）
- `tools/lessons/make_g_icon.py`：从 `res/drawable/logo.png` 抠出透明通道（color-to-alpha，边缘去底色），输出 `tools/lessons/g_icon.png`（512px RGBA）与 `res/drawable/g_logo.png`（256px RGBA）。
- 视频渲染器 `draw_owl` 改为贴 G 图标（透明 PNG），片头/知识要点/小结/PPT 封面/完成页统一使用；PDF 中不再有猫头鹰。
- 可复现：`python tools\lessons\make_g_icon.py`。

### 7 上 19 个课时批量上线
- `tools/lessons/curriculum.py`：解析 6 册教材目录（125 个“节”= 课时）并按页码切出每节 OCR 文本；`tools/lessons/auto_lessons.py`：自动生成每节课的分镜（知识要点 ← 教材正文 + knowledge.json；例题 ← 教材例/解 或题库；互动题/课后练习 ← 题库按章节与关键词匹配；小结），再调用同一套 TTS + PIL + ffmpeg + python-pptx 管线。
- v3.1 首批上线 **7 上 19 个课时**（`7a-s01..s19`）；1.0 追加 7 下 20 个课时（`7b-s01..s20`），连同 6 个精选课时、6 节全书复习课、4 个旧版短视频，共 **55 个视频**。其余册按 8上→9下 分批生成。
- 自动课时结构：标题 → 知识要点 → 例题 1 → 互动题 → 例题 2（可选）→ 课后练习 → 小结；每课含 PPT、海报、互动题时间点、章节；APP 内交互与精选课时一致。
- 已知：自动课时的例题/练习来自教材与题库自动匹配，质量不如手写的 6 个精选课时；后续可逐节人工润色。

## v3.0：多邻国风格 · 考试进度 · 课时视频与 PPT

### 多邻国风格
- `Ui.java`：品牌绿 `#58CC02`、天蓝/暖黄/橙/紫点缀，圆角字体（sans-serif-rounded）、3D 厚底按钮（`Ui.button` 用 LayerDrawable 做底部暗色“厚度”）、白底描边卡片。
- 首页（`MainActivity.buildHome`）：吉祥物 + “继续学习吧！” + 今日目标 3 课时进度条 + **学习路径**（单元 → 交替左右节点：已完成 ✓ 绿色 / 可学 ▶ 蓝/单元色；节点显示时长、+XP、完成状态）；顶部 🔥 连续天数、⚡ XP；下方 6 个 Duolingo 风格快捷卡片（题库 / 考试 / 画板 / 课本 / 知识 / 课后习题）。
- 进度保存在 `gpbxb_prefs`：`done_lessons`（Set）、`xp`、`streak`/`last_day`、`today_done`/`today_day`；看完视频 +XP，答对互动题 +5 XP。
- 视频页（`MainActivity.buildVideo`）按单元/年级筛选，显示“例题 N · 练习 M · 互动 K”、时长、PPT 可下载、完成标记。

### 考试（`ExamActivity`）
- 开考弹窗选择「保存进度 / 不保存 / 取消」；选保存则每次作答、跳题、切后台自动写入 `filesDir/exam_progress.json`，选卷页出现「继续上次考试」卡片（继续作答 / 放弃进度）；选不保存退出即作废。
- **交卷前不显示答案/对错/解析**：选择只记录选项、填空只记录文本（“已记录，交卷后统一判分”），可改选/改答、可跳过、可随时点右上角「交卷」；交卷后统一给分并在「逐题回顾」显示你的答案、参考答案、关键词与解析。
- 退出时：开启保存 → 保存并退出 / 不保存退出 / 继续答题；未开启保存 → 退出即作废。

### 课时视频 + PPT（`tools/lessons/`）
- 分镜数据 `lessons_data.py`：6 个课时（7上 有理数加法、7下 三角形内角和、8上 勾股定理、8下 因式分解、9上 一元二次方程、9下 圆周角与圆心角），每课 9 个镜头：标题 → 知识讲解（演示动画）→ 例题（步骤逐条出现）→ 互动题 → 例题 → 课后练习（答案逐条出现）→ 互动题 → 小结。
- `make_lessons.py`：Windows SAPI（Huihui）逐镜头配音 → 按配音时长生成时间轴；PIL 逐帧渲染 960×540@24fps（元素入场动画 + 推入/淡入切换 + 动画图示：数轴、三角形拼角、勾股正方形、因式分解往复、抛物线交点、圆中角）→ ffmpeg（`h264_mf` + AAC）编码；同时用 python-pptx 生成对应 PPTX（原生文本/色块 + 图示 + **幻灯片切换动画** + 讲解备注），并输出海报图。
- 产物：`site/videos/lesson-*.mp4`、`site/pptx/lesson-*.pptx`、`site/videos/lesson-*.jpg`、`site/data/lessons.json`（units + lessons；含 sections 章节、quizzes 互动题时间点/答案/解析、ppt、poster、duration、xp）。
- 运行：`python tools\lessons\make_lessons.py`（全部）或 `... 9b-circle`（指定课时）。需要 `ffmpeg`（当前为剪映自带，使用 `h264_mf` 编码）、`python-pptx`、`Pillow`、Windows 中文 TTS 语音 `Microsoft Huihui Desktop`。

### 播放器（`VideoActivity`）
- 默认**边下边播**（已缓存则本地播放），无需等整段下载；首帧后隐藏加载层；可选「缓存」后台下载离线版。
- 控制：播放/暂停、进度条、-10s/+10s、倍速（1.0/1.25/1.5/2.0）、全屏横屏、章节 chips（跳转并高亮当前章节）、互动题 chips、PPT 下载（系统 DownloadManager 保存到「下载」）、缓存按钮。
- **互动答题**：视频播到互动题时间点自动暂停并弹出全屏互动题（选项 → 立即判定 → 解析 → 答对 +5 XP → 继续观看；可跳过）；答对/跳过记录在 `quiz_<lessonId>`；已答对的题不会重复暂停；可点互动题 chip 重做。
- 进度记忆：每 3 秒与 `onPause` 保存 `vpos_<lessonId>`，再次进入自动从上次位置续播；看完标记完成（+XP、今日目标 +1）并显示完成页（重播 / 返回学习路径）。

## 更新通知 · 进度缓存 · 假更新调试（v2.3）

- **通知**（`Notify.java`）：发现新版本/紧急更新（id 7001）、下载进度（id 7002，带百分比与 MB）、下载完成（id 7003，点击回到应用安装）；Android 13+ 首次启动/开始更新时请求 `POST_NOTIFICATIONS`（拒绝也不会影响更新，只少了通知）。通道 `update`（IMPORTANCE_DEFAULT）。
- **进度缓存/断点续传**：下载写入 `filesDir/update/gpbxb-math.apk.part`，同时节流写入 `update_progress.json`（sha256/code/name/url/done/total）。`Store.downloadSync` 用 `Range: bytes=<已缓存>-` 续传；`Net.downloadFast` 失败时保留 `.part` 以便换镜像/下次继续，只有 SHA-256 不符（旧缓存/坏包）才删除重下。完成后按 sha256 校验并重命名为 `gpbxb-math.apk`、清进度；离线窗口会显示“已缓存 X%，联网后继续下载”；设置页「清缓存」可清空。
- **假更新调试**：`data/fake-update.json` 指向 `apk/gpbxb-math-debug.apk`（versionCode 15，versionName “2.3 调试假更新”，与正式 v2.3 同功能、仅版本号更高）。设置 → 「假更新调试」会拉取该配置并走**真实紧急更新流程**（但 `fakeMode` 不落盘、不改正式紧急状态）；「关假更新」退出调试；「清缓存」清 APK/进度。安装成功后即为 code 15，假目标（15）不再触发；重装 v2.3 可再次测试。

## 做题格式提示（v2.1）

打开「题库」时自动弹出「做题格式 & 给分说明」：10 类作答格式（选择题、整数/小数/百分数、分数、根式、方程/根、坐标/点、代数式/不等式、多解与分类讨论、文字/关键词/开放题、判断题）+ 给分规则 + **5 张示例图**（`android/assets/help/fmt_1..5_*.jpg`，由 `source/tools/make_help_images.py` 生成）。
弹窗可点「开始做题」或「不再自动提示」（保存到 SharedPreferences）；题库顶部始终保留提示条，考试模拟选卷页也有「查看做题格式」入口，可随时重新打开。核心类：`FormatHelp.java`。

## APK 加固（R8 混淆 + 密钥 native 化）

从 v2.1 起，官方 APK 增加了两层轻量加固：

1. **R8 混淆/压缩**：`build_apk.ps1` 用 Android SDK 自带的 R8（`build-tools/37.0.0/lib/d8.jar` 内的 `com.android.tools.r8.R8`）替代 d8；规则见 `source/android/proguard-rules.pro`。只保留 Manifest 组件（各 Activity、DownloadService）、`NativeKey`、`R` 与 native 方法；其余类与方法被重命名/裁剪（`classes.dex` 里业务类变成 `a0`、`a1`…），并输出 `build/mapping.txt` 供崩溃回溯。
2. **密钥 native 化**：删除 `SecureKey.java`，新增 `NativeKey.java`（`System.loadLibrary("gpbxbnative")` + `static native byte[] getKey()`）。构建时由 `signing/secure.key` 生成 XOR 混淆数组，写入临时 `android/native/gpbxbnative.c`，用 NDK 编译出 `libgpbxbnative.so`（arm64-v8a / armeabi-v7a / x86_64）并打进 APK 的 `lib/`；Java 层不再包含密钥。
   - 生成的 `gpbxbnative.c`、`.so`、`mapping.txt` 仅保留在维护者本地（`E:\goupibxb\tools\android-ndk-r26d` 为 NDK，`build/` 为产物），**不进公开仓库**；仓库只含 `native/gpbxbnative.c.tmpl` 与编译脚本。
   - 运行时 `SecureData` 先校验 APK 签名证书指纹，再调用 `NativeKey.getKey()` 取 32 字节密钥，AES-256-GCM 解密 + gzip 解压。
   - NDK 路径可用环境变量 `GPBXB_NDK` 指定，默认 `E:\goupibxb\tools\android-ndk-r26d`。

**安全边界**：加固显著提高逆向/提取密钥的成本（无 Java 密钥常量、类名方法名混淆、密钥仅以混淆数组存在于 native），但**不是绝对安全**：官方 APK 仍可被动态调试/内存 dump、native 也可被逆向；任何纯客户端方案都只能提高门槛。若要更强，应把题库/判分放到服务端 + 商业加固（360/腾讯乐固/梆梆等）。


## 题库与考试模拟

- **题库**：`data/secure/problems.enc`，10500 题（旧版 277 道精选 + 新生成 10223 题），字段：`id/grade/book/chapter/topic/difficulty(1简单 2中等 3进阶)/type(choice/fill)/q/options/answer/answerText/keywords/explain`。App 端 `BankActivity`：难度筛选、知识点筛选、上一题/下一题、输入题号跳转、随机跳题；选择题点选判题，填空/简答按关键词判题。
- **考试模拟**：`data/secure/exams.enc`，31 省 × 3 难度（基础/提高/压轴）× 2 套 = 186 套卷；每套 10 道选择（3 分）+ 10 道填空/简答（7 分），满分 100，建议 90/100 分钟。省份难度系数为备考参考（非官方数据）。试卷只保存 `qid + points`，题目来自题库。
- **作答与给分**：考试只给题目；选择题点选；填空/简答输入关键词或用语音（Android `SpeechRecognizer`，需 `RECORD_AUDIO`）说出关键词；按 `keywords` 命中比例给分（全中满分，部分命中按比例，参考答案/关键词/解析在提交后显示）。
- **生成器**：`source/content/make_bank.py`（题库 + 试卷；26 个题型族参数化生成，答案由程序计算）；`source/content/secure_pack.py`（gzip + AES 加密打包）。
- **资源压缩**：`problems/exercises/answers/exams` 均先 gzip 再 AES-256-GCM 加密；客户端 `SecureData` 解密后按 gzip 魔数自动解压，因此 10000+ 题库 + 186 套卷的 APK 反而从约 1.2MB 降到约 0.93MB。

## 更新机制（普通更新 + 服务器紧急更新）

两个独立文件：

| 文件 | 作用 | 行为 |
| --- | --- | --- |
| `data/version.json` | 普通发布 | `versionCode` 大于已装版本时，弹出**可取消**的更新提示（应用内更新 / 浏览器更新）；不强制 |
| `data/emergency.json` | 紧急更新（默认不存在） | 仅当该文件存在且 `active` 为 true、且已装版本 `< max(versionCode, minVersionCode)` 时，弹出**不可取消**的「紧急更新 · 必须更新才能继续使用」窗口，阻塞全部页面；删除该文件或设 `active: false` 即解除 |

- 客户端每次启动、**每 5 秒**、每次回到前台、取消安装/从浏览器返回时，都会**直连 GitHub Pages 拉取**（带时间戳，不走镜像、不用本地缓存）`data/emergency.json`，以便区分 404（已撤销）与网络错误。
- **持久化**：一旦联网确认「紧急更新且当前版本落后」，客户端立刻把目标版本写入 `filesDir/emergency_pending.json`。之后即使杀进程、断网再打开，也会先弹出不可取消的「版本落后 · 请打开网络更新」窗口（按钮：打开网络设置 / 重试更新）；联网后自动切换为「紧急更新」窗口（应用内更新 / 浏览器更新）。只有真正更新到目标版本、或服务器撤销 emergency（404 / active:false）才会清除并恢复使用。
- 紧急更新窗口只提供「应用内更新」和「浏览器更新」；返回键、点外部均无效；主界面被阻塞；v1.8 起取消安装、浏览器返回、重启、断网都会再次拦截。
- 更新窗口只提供「应用内更新」和「浏览器更新」；返回键、点外部均无效；主界面被阻塞；取消安装、浏览器返回、重启应用都会再次弹出。
- **应用内更新加速**：`Net.downloadFast` 按 `gh-proxy → gcore → fastly → jsdelivr → GitHub Pages` 顺序尝试，连接 5s / 读取 12s 超时，每个镜像使用全新 `.part`；下载后用 `version.json` / `emergency.json` 中的 `sha256` 校验文件、再用 `PackageManager` 校验 APK 的 versionCode，过期 CDN 缓存（旧 APK）会被丢弃并自动换下一个源。
- 紧急更新目标以 `emergency.json` 的 `versionCode` / `minVersionCode` 为准；`data/version.json` 仍应同步为同一新版本，正常更新 APK 的地址由 `url` 或 `apk` 指定。

发布紧急更新：

```json
{
  "active": true,
  "versionCode": 8,
  "versionName": "1.7",
  "minVersionCode": 8,
  "reason": "紧急更新：检测到严重问题，请立即更新到 v1.7 后继续使用。",
  "apk": "apk/gpbxb-math.apk"
}
```

1. 先构建并上传新 APK，更新 `data/version.json` 到同一版本；
2. 把上面的内容上传为 `data/emergency.json`（示例见 `data/emergency.example.json`）；
3. 撤销：删除 `data/emergency.json` 或改为 `"active": false`。

版本说明：`v1.5` 曾内置过「有新版本就强制」的旧逻辑；`v1.6` 起改为**只有服务器紧急更新 JSON 才强制**。因此 v1.5 及更早版本不会响应 `emergency.json`（v1.4 及更早连强制窗口都没有），需至少升级到 v1.6 一次。

## 许可

代码以 MIT 许可证开源（见 `LICENSE`）。课本、教师用书等内容的版权归原出版方所有，本项目仅用于学习与交流；题库/习题/答案的明文不随仓库分发。
