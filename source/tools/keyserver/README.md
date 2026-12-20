# 密钥服务器（Cloudflare Worker + Netlify 国内转发）

`worker.mjs` 是 GPBX 1.2 的密钥服务器（ES module）：

- `GET /v1/health`：健康检查。
- `GET|POST /v1/key`：JSON/查询参数取密钥（`cert, apk, nonce, ts, proof`）。
- `GET /k/<cert>/<apk>/<nonce>/<ts>/<proof>`：路径式取密钥（给会丢弃 query 的代理用，当前 App 使用此形式）。

校验：官方证书 SHA-256、APK 文件 SHA-256 白名单、`|now-ts| <= 120s`、nonce 未复用（KV `REPLAY`，TTL 300s）、`HMAC-SHA256(AUTH_SECRET, "gpbxb-key-v1|nonce|ts|cert|apk")`。
下发：`wrap = base64(iv(12) || AES-GCM(masterKey))`，wrap key = `HKDF-SHA256(AUTH_SECRET, salt=nonce, info="gpbxb-key-wrap-v1")`，AAD 为证明串。
Secrets：`AUTH_SECRET`、`MASTER_KEY`、`CERT_SHA256`、`APK_SHA256S`（逗号分隔白名单）、`KEY_ID`；KV 绑定名 `REPLAY`。

## 部署

```bash
# 使用 Cloudflare API 或 wrangler 上传 worker.mjs，创建 KV 并绑定 REPLAY，然后设置以上 Secrets
# 注意：*.workers.dev 在中国大陆被 DNS 污染 / SNI 阻断，App 不能直连
```

国内入口用 Netlify 站点做反向代理（`_redirects`）：

```
/k/*   https://<worker>.workers.dev/k/:splat   200
/v1/*  https://<worker>.workers.dev/v1/:splat  200
/*     /index.html                             200
```

当前线上代理：`https://gpbxb-keys.netlify.app`（`KEY_SERVER` 常量在 `KeyProtocol.java`）。如使用自定义域名，把域名接入 Cloudflare 后给 Worker 绑定 `keys.<domain>` 即可，并同步改 `KEY_SERVER` 重新构建。

**注意**：Worker Secret 与 `signing/auth.key`、`signing/server_master.key` 均不在仓库；换 APK 后必须把新 APK SHA-256 加入 `APK_SHA256S`。
