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
  secure.key                # 32 字节加密密钥（64 位十六进制）
```

```powershell
# 生成/更新加密资源（明文数据由维护者本地保管）
java -cp tools\secure SecureTool encrypt <secure.key> problems.json data\secure\problems.enc
# 构建 APK（自动注入 SecureKey.java 并打包含 assets/secure/*.enc）
powershell -File source\android\build_apk.ps1 -ProjectRoot <repo>\source\android -SigningDir <signing>
```

没有上述密钥材料时，`build_apk.ps1` 仍可构建 APK，但 `SecureKey.HEX` 为占位符，题库/习题/答案会提示“仅官方发布版可解密”。

## 更新机制（强制更新）

`data/version.json` 是客户端更新的唯一数据源：

```json
{
  "versionCode": 6,
  "versionName": "1.5",
  "apk": "apk/gpbxb-math.apk",
  "url": "https://tmpgpbxb.github.io/math/apk/gpbxb-math.apk",
  "size": 1246187,
  "mandatory": true,
  "minVersionCode": 6,
  "notes": "..."
}
```

- 客户端启动时立即检查，并每 60 秒复查一次 `version.json`。
- 当 `versionCode > 已安装版本` 时：
  - 若 `mandatory: true`（或 `force: true`），或已安装版本 `< minVersionCode` → **强制更新**：弹出不可取消、不可返回的「必须更新才能继续使用」窗口，只提供「应用内更新」和「浏览器更新」；更新完成前主界面被弹窗阻塞；取消安装、返回应用或重启应用都会再次弹出。
  - 否则 → 可取消的普通更新提示。
- **v1.5（versionCode 6）是第一个带强制更新逻辑的版本**。它自身的 `mandatory: true` 在服务器版本仍为 6 时不会触发；以后发布新版本时，只要把 `versionCode` 提高（并保持 `mandatory: true` 或把 `minVersionCode` 提高到新版本号），v1.5+ 用户就必须更新后才能使用。
- 旧版 v1.4 及更早版本只有可取消的更新提示，服务端无法强制它们更新；需用户至少升级到 v1.5 一次。
- 离线时无法获取 `version.json`：若之前已知道强制更新则继续阻塞；否则允许使用已缓存内容。

## 许可

代码以 MIT 许可证开源（见 `LICENSE`）。课本、教师用书等内容的版权归原出版方所有，本项目仅用于学习与交流；题库/习题/答案的明文不随仓库分发。
