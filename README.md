# 狗屁数学（gpbxb-math）

初中数学学习工具：几何画板、**10000+ 题库**（简单/中等/进阶，支持跳题）、**186 套考试模拟卷**（31 省 × 3 难度 × 2 套，只给题目、按答案关键词给分、支持语音作答）、TTS 教学视频、新版北师大版电子课本、知识清单、AI 视觉逐页重录的课本习题原文与教师用书参考答案。

- 官网 / 下载：<https://tmpgpbxb.github.io/math/>
- 网页版：<https://tmpgpbxb.github.io/math/web/>
- 官方 APK：<https://tmpgpbxb.github.io/math/apk/gpbxb-math.apk>
- GitHub Release（v1.7 紧急更新）：<https://github.com/tmpgpbxb/math/releases/latest>
- 狗屁补习班：<https://tmpgpbxb.github.io/gpbxb/>
- 招生站：<https://tmpgpbxb.github.io/zhaosheng/>

## 开源与加密

本项目**除签名与解密密钥外全部开源**：Android 源码、内容生产脚本、加密工具、宣传片生成器、网页版源码均在 `source/`（详见 [source/README.md](source/README.md)）。

**v3.3 自建加强**：R8 收紧（Activity 仅保留类名+构造，方法同名 621→75；repackage + 自定义混淆字典 + 去元数据）、native 门禁（官方证书哈希 + 反调试/反 Frida 才返回密钥）、Root/调试环境强制拦截。

**v3.2 Root 强制禁止 + 做题禁止截图**：Root 设备整机不可用（拦截页仅可退出、拒绝解密）、题库/考试/视频互动题启用 FLAG_SECURE 禁止截图；关闭 allowBackup 与明文流量。

**v3.1 Material 3 + 7 上课时**：界面按 M3 规范重做（M3 配色/药丸按钮/矢量图标/底部导航/学习路径），视频与 PPT 的吉祥物换成透明通道 G 图标；按教材每节批量生成课时视频，7 上 19 个课时已上线（另有 6 精选 + 6 全书复习 + 4 旧版）。

**v3.0 多邻国风格 + 课时视频**：学习路径 / 🔥连续天数 / ⚡XP、一个课时一个视频（例题+课后练习+互动答题，含演示与切换动画）、视频内互动答题、PPT 下载、考试进度可选保存/续做、交卷后才显示答案。详见 [source/README.md](source/README.md)。

**APK 加固**：v2.1 起官方 APK 使用 **R8 混淆/裁剪** + **密钥 native 化**（`NativeKey` 从 `libgpbxbnative.so` 取密钥；Java 层不再含密钥）；NDK/生成源码/mapping 均不进入仓库。详见 [source/README.md](source/README.md)。

**试题资源加密**：题库（10500 题）、考试模拟卷（186 套）、课本习题原文（551 页）、教师用书参考答案（143 节）使用 AES-256-GCM 加密，密文位于 `data/secure/*.enc` 并内置进官方 APK。解密密钥 `secure.key` 与 Android 发布签名密钥库不在仓库中；官方 release 构建时注入，运行时还会校验 APK 签名证书指纹。因此**只有官方发布版 APK 能解密**；网页版、源码仓库、自编译版本均无法解密。

- 密文目录：`data/secure/`
- 加密工具：`source/tools/secure/SecureTool.java`
- 客户端解密与证书校验：`source/android/src/com/gpbxbxh/math/SecureData.java`
- 官方发布证书指纹（SHA-256）：`32c31a2467c85d3ff48ca0f38e3d492089e6640b98d5ea8eef15e3d9fb66b852`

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
