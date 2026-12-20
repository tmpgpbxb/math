# tools 目录（1.2）

| 目录/文件 | 作用 |
|---|---|
| `variants/gen_variants.py` | 生成 40 个题型模板与 120 个校验样本（10,500 精选 + 4,989,500 模板生成 = 5,000,000）；1.2 去掉了交换律重复的填充题型，改用 `a×b+a`、`a×b−a`、`a×(b+1)`、`a×b+a×c` 等非交换形式 |
| `variants/variant_samples.json` | Java `VariantBank` 与 Python 生成器的 120 个一致性样本 |
| `keyserver/worker.mjs` | 1.2 密钥服务器（Cloudflare Worker）：证书/APK 哈希/HMAC/时间窗/nonce 校验，下发加密封装的主密钥 |
| `keyserver/README.md` | 密钥服务器协议、Secrets、KV 与 Netlify 国内转发部署说明 |
| `secure/SecureTool2.java` | GPBXSEC2 信封加密工具（每文件随机 DEK + 主密钥包裹，AAD 绑定包名） |
| `lessons/` | 教材 125 节课时视频 + PPT 流水线（`auto_lessons.py`、`curriculum.py`、`make_lessons.py`、`auto_storyboards.json`） |
| `promo/` | 60fps 高码率宣传片与配音生成（`build_math.py`、`build_gpbxb.py`、`promo_lib.py`、`tts_promo_clear.ps1`） |
| `mirror_assets.js` | 页面资源镜像回退（jsDelivr → Fastly → Gcore → raw → origin） |

## 1.2 关键流程

1. `gen_variants.py` 生成 `templates.json`（40 题型、4,989,500 变体）；App 启动时 `VariantBank` 读取 `templates.enc` 并按参数范围本地出题（同类型题 · 500 万），解析展示关键词。
2. `SecureTool2` 用服务器主密钥 `MASTER_KEY` 加密 `problems/exams/exercises/answers/templates`（gzip + GPBXSEC2），写入 APK 的 `assets/secure/` 与站点 `data/secure/`。
3. `keyserver/worker.mjs` 部署到 Cloudflare Worker，Secrets 保存 `AUTH_SECRET`、`MASTER_KEY`、`CERT_SHA256`、`APK_SHA256S`；Netlify 站点用 `_redirects` 把 `/k/*` 反代到 Worker，作为大陆可达入口（`https://gpbxb-keys.netlify.app`）。
4. App `KeyProtocol` 计算 `proof = HMAC-SHA256(AUTH_SECRET, "gpbxb-key-v1|nonce|ts|cert|apk")`，带 APK 文件 SHA-256 请求 `/k/...`；`KeyClient` 解出主密钥并用 Android Keystore 缓存 30 天。
5. 换 APK 后必须把新 APK SHA-256 加入 Worker `APK_SHA256S`（或逗号分隔白名单），否则返回 403。
