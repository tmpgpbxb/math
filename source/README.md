# 狗屁数学 · 开源说明（1.2）

狗屁数学是一个面向初中数学的学习工具：几何画板、同步题库、TTS 教学视频、新版北师大版电子课本、知识清单、AI 视觉重录的课本习题原文与教师用书参考答案，以及一个 Android 客户端和网页版。

- 官网 / 资源页：<https://tmpgpbxb.github.io/math/>
- 网页版：<https://tmpgpbxb.github.io/math/web/>
- 官方 APK：<https://tmpgpbxb.github.io/math/apk/gpbxb-math.apk>
- GitHub Release（只保留最新 1.2）：<https://github.com/tmpgpbxb/math/releases/latest>
- 狗屁补习班官网：<https://tmpgpbxb.github.io/gpbxb/>
- 招生站：<https://tmpgpbxb.github.io/zhaosheng/>
- 合作伙伴：<https://tmpgpbxb.github.io/lvhuadai/>

## 开源范围

| 内容 | 位置 | 说明 |
|---|---|---|
| Android 客户端 | `source/android/` | Java + 原生 C（NDK），R8 混淆；不含签名与密钥 |
| 变体题库生成 | `source/tools/variants/` | 40 个模板题型；10,500 精选 + 4,989,500 模板生成 = 5,000,000 |
| 密钥服务器 | `source/tools/keyserver/` | Cloudflare Worker（证书/APK 哈希/HMAC/时间窗/nonce 校验 + 主密钥下发），附 Netlify 国内转发说明 |
| 课时视频/PPT 流水线 | `source/tools/lessons/` | 125 节课时，一个课时一个视频 + 对应 PPT |
| 加密工具 | `source/tools/secure/` | GPBXSEC2 信封加密（`SecureTool2`） |
| 宣传片生成 | `source/tools/promo/` | 60fps 高码率宣传片与配音 |
| 镜像脚本 | `source/tools/mirror_assets.js` | 页面资源 jsDelivr/Fastly/Gcore/raw 回退 |
| 加密资源 | `source/android/assets/secure/*.enc` | `problems.enc` 为 277 题小样；`answers/exercises.enc` 为密文；主密钥与完整明文不在仓库 |

**不公开**：签名 keystore、`AUTH_SECRET`、`MASTER_KEY`、完整题库/考试/习题/答案明文、官方 141 个视频的源文件（成品在站点）。

## 1.3：UI 折叠 + 全屏播放器 + 16KB 对齐（2026-12）

- `MainActivity.java`：新增内部类 `UnitAccordion`，首页学习路径与视频页共用；按 `lessons.json` 的 `units` 生成单元折叠标签（完成度 `done/total`、chevron 旋转、单开、记忆 `open_home_unit` / `open_video_unit`）；展开时按需构建紧凑课时行；移除了首页 141 节点长路径与视频页横向分类 chips 长列表。
- `VideoActivity.java`：全屏状态机 `setFullscreen/applyImmersive`；横屏隐藏系统栏与普通 UI，`stage` 满屏、`VideoView` 按 16:9 居中适配；新增 `fsPanel` 底部控制条、`fsSeek/fsPlay/fsTime/fsSpeed`；返回键先退全屏；`showQuiz` 等自动退全屏；进入全屏前隐藏顶部重复标题/章节胶囊。
- `build_apk.ps1`：clang 增加 `-Wl,-z,max-page-size=16384`，native `.so` 支持 16KB page。
- 测试：Android 37 x86_64（16KB）模拟器实测折叠/全屏/退出/16KB 无兼容提示；真机未测。
- 1.3 未新增防护；1.2 的 `AUTH_SECRET` 可被逆向并在线取主密钥的边界不变。

## 1.2 服务器密钥与客户端签名认证

```
App                              Netlify (国内入口)        Cloudflare Worker + KV
 |  GET /k/{cert}/{apk}/{nonce}/{ts}/{proof}  ->  proxy  ->  校验 cert/apk/ts/nonce/HMAC
 |                                                           -> HKDF + AES-GCM 包裹主密钥
 |  <- {wrap}   <-----------------------------------------  <- 主密钥仅在 Worker Secret
 |  HKDF(AUTH_SECRET, nonce) -> AES-GCM 解出主密钥 -> Android Keystore 缓存 30 天
```

- `AUTH_SECRET`：客户端证明密钥，native 中以两个随机数组保存（`A ^ B`，volatile 读取防常量折叠），只在官方证书哈希匹配且未检测到调试/注入时返回；**不是数据主密钥**。
- 请求证明：`proof = hex(HMAC-SHA256(AUTH_SECRET, "gpbxb-key-v1|"+nonce+"|"+ts+"|"+cert+"|"+apk))`；服务器校验官方证书 SHA-256、APK 文件 SHA-256 白名单、`|now-ts| <= 120s`、nonce 未复用（KV TTL 300s），失败返回 403/409。
- 下发：`wrap = base64(iv(12) || AES-256-GCM(masterKey))`，密钥 `HKDF-SHA256(AUTH_SECRET, salt=nonce, info="gpbxb-key-wrap-v1")`，AAD 同证明串；客户端 `KeyProtocol.java` 实现 HMAC/HKDF/AES-GCM。
- `KeyClient.java`：用 `PackageManager` 的 APK 文件算 SHA-256，向 `https://gpbxb-keys.netlify.app` 取主密钥；API 23+ 用 Android Keystore 设备绑定缓存 30 天，API 21/22 降级为应用私有存储；服务器不可达时回退缓存；首次使用需联网。
- `SecureData.java`：证书校验 + Root/调试拦截后取主密钥，只接受 GPBXSEC2（每文件随机 DEK + 主密钥包裹 + AAD 绑定包名）；**1.2 已移除 v1 旧格式兼容**。
- 部署：Worker 源码 `tools/keyserver/worker.mjs`（ES module）；KV 绑定 `REPLAY`；Secrets：`AUTH_SECRET`、`MASTER_KEY`、`CERT_SHA256`、`APK_SHA256S`（当前 APK 哈希白名单，逗号分隔）、`KEY_ID`。`*.workers.dev` 在中国大陆被 DNS 污染/SNI 阻断，故用 Netlify 站点（`_redirects` 将 `/k/*`、`/v1/*` 反向代理到 Worker）；如需自定义域名，把域名接入 Cloudflare 后给 Worker 绑 `keys.<domain>` 即可。
- 变更 APK 后必须把新 APK 的 SHA-256 加入 `APK_SHA256S`，否则 App 会被 403 拒绝（这是设计使然）。

### 边界（如实）
- `AUTH_SECRET` 仍在 APK/native 中，逆向 native 后可模拟客户端**在线**取主密钥；服务器密钥只防「只解包 APK 离线提取主密钥」，不能防「逆向 native 后在线请求」。
- 证书/APK 哈希/HMAC 是可伪造的客户端声明；无 Play Integrity/硬件证明时，客户端认证不是绝对身份。
- Root/Frida 检测可被 DenyList、隐藏、改包绕过；native 可被逆向。
- 彻底防扒需服务端判分（答案不下发）或商业加固。

## 500 万题库与去重

- 5,000,000 = 10,500 精选 + 4,989,500 模板生成（40 个题型）；生成逻辑在 App 本地，模板在 `templates.enc`；不是 500 万条独立录入。
- 1.1 的 `a+b`/`a×b` 等填充题型存在交换律重复；1.2 改为非交换形式：`v101 a×b+a`、`v102 a−b`、`v103 a×b−a`、`v104 a×b+a×c`、`v105 a×(b+1)`、`v106 a+1`，总数不变；120 个样本与 Java/Python 双实现一致。
- App 内「同类型题 · 500 万」支持换题/对答案/看解析，1.2 解析新增「关键词」；`VariantBank` 读取模板 `keywords`。
- 考试卷 1116 套（31 省 × 3 难度 × 12 套，每套 20 题）题目全部来自 10,500 精选库。

## 课时视频与 PPT

- 教材 125 节全部上线（7 上 19 + 7 下 20 + 8 上 24 + 8 下 21 + 9 上 21 + 9 下 20）；自动 125 + 6 精选 + 6 全书复习 + 4 旧版 = 141 个视频。
- 每节 5 类内容：知识讲解 / 例题精讲 / 互动题 / 课后练习 / 小结；对应 PPT 在 `site/pptx/`；互动题与视频内嵌测验联动。

## 构建

需要 JDK 11、Android SDK（build-tools 37.0.0、platform 34）、Android NDK r26d；默认路径见 `build_apk.ps1`，可用 `GPBXB_NDK` 覆盖。签名与密钥目录（**不入库**）：

```
signing/
  gpbxb-math.keystore      # 发布签名
  signing.env              # KS_PASS / KEY_PASS / KS_ALIAS / CERT_SHA256
  auth.key                 # AUTH_SECRET（客户端证明密钥，注入 native）
  server_master.key        # 数据主密钥（仅用于本地加密资源/同步到 Worker Secret）
```

```powershell
# 1) 生成/更新加密资源（GPBXSEC2，gzip 后由 SecureTool2 加密；name 为 problems/exams/exercises/answers/templates）
java -cp tools/secure SecureTool2 encrypt <MASTER_KEY> problems.json.gz problems.enc problems
# 2) 构建 APK（注入 AUTH_SECRET 到 native → R8 → 打包 assets/secure + libgpbxbnative.so → 签名）
powershell -ExecutionPolicy Bypass -File build_apk.ps1 -ProjectRoot <mathapp> -SigningDir <signing>
# 3) 部署密钥服务器：wrangler / Workers API 上传 tools/keyserver/worker.mjs，设置 Secrets，创建 KV 绑定 REPLAY
# 4) Netlify 代理：站点 _redirects 将 /k/* 与 /v1/* 代理到 Worker；国内访问 https://<site>.netlify.app
# 5) 把新 APK 的 SHA-256 写入 Worker 的 APK_SHA256S
```

## 1.2 其他变更

- 历史 Release（含 1.1）全部删除，只保留 v1.2；`emergency.json` 强制升级到 1.2。
- 宣传片 60fps 版随 v1.2 Release 重新上传；因 46–49MB 超过 jsDelivr/仓库 API 限制，宣传片仅 Release 直链，镜像不可用（页面已如实说明）。
- 保留 141 视频、6 精选、6 复习、4 旧版、500 万题库、1116 套卷、Material 3、G 图标、交卷后看答案、进度续做。
