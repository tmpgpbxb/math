# 狗屁数学（gpbxb-math）

初中数学学习工具：几何画板、同步题库、TTS 教学视频、新版北师大版电子课本、知识清单、AI 视觉逐页重录的课本习题原文与教师用书参考答案。

- 官网 / 下载：<https://tmpgpbxb.github.io/math/>
- 网页版：<https://tmpgpbxb.github.io/math/web/>
- 官方 APK：<https://tmpgpbxb.github.io/math/apk/gpbxb-math.apk>
- 狗屁补习班：<https://tmpgpbxb.github.io/gpbxb/>
- 招生站：<https://tmpgpbxb.github.io/zhaosheng/>

## 开源与加密

本项目**除签名与解密密钥外全部开源**：Android 源码、内容生产脚本、加密工具、宣传片生成器、网页版源码均在 `source/`（详见 [source/README.md](source/README.md)）。

**试题资源加密**：题库（277 题）、课本习题原文（551 页）、教师用书参考答案（143 节）使用 AES-256-GCM 加密，密文位于 `data/secure/*.enc` 并内置进官方 APK。解密密钥 `secure.key` 与 Android 发布签名密钥库不在仓库中；官方 release 构建时注入，运行时还会校验 APK 签名证书指纹。因此**只有官方发布版 APK 能解密**；网页版、源码仓库、自编译版本均无法解密。

- 密文目录：`data/secure/`
- 加密工具：`source/tools/secure/SecureTool.java`
- 客户端解密与证书校验：`source/android/src/com/gpbxbxh/math/SecureData.java`
- 官方发布证书指纹（SHA-256）：`32c31a2467c85d3ff48ca0f38e3d492089e6640b98d5ea8eef15e3d9fb66b852`

## 强制更新

客户端启动时检查 `data/version.json`；当 `versionCode` 更高且 `mandatory: true`（或 `minVersionCode` 高于已装版本）时，弹出不可取消的「必须更新才能继续使用」窗口，只提供「应用内更新 / 浏览器更新」，不更新无法使用。v1.5（versionCode 6）起支持；v1.4 及更早仅支持可取消的普通更新。详见 [source/README.md](source/README.md)。

## 目录

```
index.html, web/, data/, videos/, pdfs/, apk/, promo/   部署到 GitHub Pages 的站点与资源
source/android/      Android 客户端源码（Java）
source/content/      课本渲染 / AI 视觉转录 / 数据重建 / TTS 视频脚本
source/tools/        加密工具、宣传片生成器
```

## 许可

代码以 MIT 许可开源（见 [LICENSE](LICENSE)）。课本、教师用书内容版权归原出版方所有，仅用于学习交流；试题明文不随仓库分发。
