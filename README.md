# 狗屁数学（gpbxb-math）

初中数学学习工具：几何画板、**10000+ 题库**（简单/中等/进阶，支持跳题）、**186 套考试模拟卷**（31 省 × 3 难度 × 2 套，只给题目、按答案关键词给分、支持语音作答）、TTS 教学视频、新版北师大版电子课本、知识清单、AI 视觉逐页重录的课本习题原文与教师用书参考答案。

- 官网 / 下载：<https://tmpgpbxb.github.io/math/>
- 网页版：<https://tmpgpbxb.github.io/math/web/>
- 官方 APK：<https://tmpgpbxb.github.io/math/apk/gpbxb-math.apk>
- GitHub Release（v1.0 正式版 · 加固版）：<https://github.com/tmpgpbxb/math/releases/latest>
- 狗屁补习班：<https://tmpgpbxb.github.io/gpbxb/>
- 招生站：<https://tmpgpbxb.github.io/zhaosheng/>

## 开源与加密

本项目**除签名与解密密钥外全部开源**：Android 源码、内容生产脚本、加密工具、宣传片生成器、网页版源码均在 `source/`（详见 [source/README.md](source/README.md)）。

## 1.0 更新日志（2026-12 · 正式版）

**版本：1.0 加固版（versionCode 20，APK 详情里可见「1.0 加固版」）**。历史 1.x–3.x 版本与 Release 已全部归档删除，更新日志重写如下。

- **课时视频**：按教材每一节一个课时一个视频（知识讲解 → 例题精讲 → 互动答题 → 课后练习 → 小结），配套 PPT 可下载。
  - 已上线：**7 上 19 个课时**；加上 6 个精选课时、6 节全书复习课、4 个旧版短视频，共 35 个视频。
  - 7 下 20 个课时、8 上 24、8 下 21、9 上 21、9 下 20 于后续批次更新（教材共 125 节）。
  - 视频/PPT 的吉祥物统一为**透明通道 G 图标**；旧版猫头鹰与旧缓存视频已全部替换，升级 1.0 首次启动会清空旧视频缓存。
- **题库与考试**：10000+ 题库（简单/中等/进阶，按知识点筛选、跳题）；186 套考试模拟卷（31 省 × 3 难度 × 2 套）；开考可选保存/不保存进度，保存后可续做；交卷后才显示答案、关键词与解析。
- **界面**：Material 3 设计（绿色种子调色板、圆角卡片、药丸按钮+水波纹、24dp Material 矢量图标、M3 底部导航、首页学习路径、连续天数与 XP）；G 图标替换 emoji。
- **安全与加固**：
  - 做题禁止截图：题库、考试整页、视频互动题弹层启用 `FLAG_SECURE`，禁止截图/录屏/最近任务预览。
  - Root 强制禁止：检测 su 路径、Magisk/SuperSU/KingRoot、root 管理包、test-keys 等；Root 设备整机不可用（不可取消拦截页，仅「退出应用」），且拒绝解密题库。
  - 调试/注入环境禁止：native 检测 `TracerPid` 与 frida/gadget/gdb/xposed 等映射；命中即拦截。
  - R8 深度混淆：Activity 仅保留类名+构造，其余方法与字段混淆/裁剪；`-repackageclasses` 压平包名；自定义混淆字典（已清理非法标识符）；去除内部类/泛型/行号元数据。
  - native 门禁：密钥拆成两个随机数组，运行时经 volatile 读取再异或还原（`libgpbxbnative.so` 中**不再存放明文/连续 32 字节密钥**）；`getKey(certSha)` 仅在官方签名证书哈希匹配且未检测到调试/注入时返回密钥；`NativeGuard.isHooked()` 供 Java 层拦截。
  - 关闭 `allowBackup`、`usesCleartextTraffic`；全部接口 HTTPS。
  - **边界**：以上属于「自建加强」，不是商业加壳。字符串/文件名/URL 仍可能在 dex 中可见；native 仍可被逆向（两个随机数组异或即可还原密钥）；Root/Frida 检测可被 DenyList、隐藏、改包绕过。**离线层面不能保证密钥绝对不可提取**；真正防扒需服务端判分（答案不下发）或商业加固。
- **资源与课本**：新版北师大版 6 册电子课本、34 章知识清单、551 页习题原文、143 节教师答案；题库/考试/习题/答案均为 AES-256-GCM 加密资源。
- **更新**：5 秒检查更新；普通更新可取消；`emergency.json` 紧急更新强制拦截；更新下载通知、`.part` 断点续传与进度缓存；假更新调试（`fake-update.json`，需手动开启）。
- **源码构建修复**：仓库补全 `res/mipmap-*/ic_launcher.png` 与 `drawable/logo.png`、`g_logo.png`，按 `build_apk.ps1` 步骤（或 source/README）可构建成功；自编译包使用占位密钥，只能解开公开小样（277 题），官方 APK 内置完整 10500 题。
- **宣传片**：两个宣传片重做为 **60fps**，修正 TTS 语速/截断导致的抽风，去掉旧版猫头鹰与荣哥/马等旧素材，统一使用 G 图标；文案同步 1.0 的数据与功能。
- **保留**：6 节全书复习课、4 个旧版短视频、交卷后看答案、考试进度保存/续做、教师答案、知识清单、几何画板、AI 视觉重录课本。

## 更新机制

- **普通更新**：`data/version.json` 的 `versionCode` 更高时，弹出可取消的更新提示。
- **更新通知与进度缓存**：v2.3 起更新下载有系统通知（发现/进度/完成），APK 支持 `.part` 断点续传与进度缓存，离线窗口显示已缓存百分比；设置页提供「假更新调试」（`data/fake-update.json` → 调试 APK，code 15）用于验证整条更新链路。
- **做题格式提示**：打开题库会弹出做题格式与给分说明（分数、多解/分类讨论、根式、坐标、不等式、关键词、语音等细化分类 + 5 张示例图）；可在弹窗里关闭自动提示，随时从题库顶部/考试页重新查看。
- **强制更新**：只有服务器发布 `data/emergency.json`（`active: true`、`versionCode`/`minVersionCode` 高于已装版本）时，才弹出不可取消的「紧急更新 · 必须更新才能继续使用」窗口，阻塞全部页面和返回键，只提供「应用内更新 / 浏览器更新」；删除文件或 `active: false` 即解除。v1.8 起会把紧急更新目标写入本地文件：断网/重启后再打开会提示「版本落后 · 请打开网络更新」，更新前无法使用。详见 [source/README.md](source/README.md)。
- `v2.3`（versionCode 14）新增更新通知、进度缓存/断点续传与假更新调试；`v2.2`（versionCode 13）把紧急窗改成单窗口原地更新、按 sha256 复用安装包、修复安装权限返回后不安装/卡死；`v2.1`（versionCode 12）修复重复弹窗/重复下载/安装权限后卡断网页，并加入 R8 混淆 + 密钥 native 化 + 做题格式提示；`v2.0` 起更新检查间隔为 5 秒；`v1.6`（versionCode 7）起支持紧急更新；`v1.8`（versionCode 9）起支持紧急更新持久化与离线拦截，并修复应用内更新速度；`v1.5` 的旧强制逻辑已废弃，`v1.4` 及更早只有普通更新。

## 目录

```
index.html, web/, data/, videos/, pdfs/, apk/, promo/   部署到 GitHub Pages 的站点与资源
source/android/      Android 客户端源码（Java）
source/content/      课本渲染 / AI 视觉转录 / 数据重建 / TTS 视频脚本
source/tools/        加密工具、宣传片生成器
```

## 许可

代码以 MIT 许可开源（见 [LICENSE](LICENSE)）。课本、教师用书内容版权归原出版方所有，仅用于学习交流；试题明文不随仓库分发。
