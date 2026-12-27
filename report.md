# scholar.edu.cn — Android-side TLS interception for social apps (verified evidence package)

**Status:** evidence report, verified and consolidated 2026-12-27 (UTC+8).
**Scope of this repository:** the Android-app TLS-manipulation system only (`/va` client API,
`com.multi2.app` / `com.testmulti2.app2` client, injector `.so` libraries, keybox, and the object-store
path that serves those libraries). Other items exposed in the 2026-12-23 tweet are out of scope here.

Source of the narrative: gist [`UjuiUjuMandan/5a8e7b34c7583a06d30d35b3e016a5f3`](https://gist.github.com/UjuiUjuMandan/5a8e7b34c7583a06d30d35b3e016a5f3), adapted and re-verified
against the evidence captured in this repository. The test/production instances were shut down after the
[2026-12-23 tweet](https://x.com/GFWfrog/status/2135759123941671011) (see §9); everything below was collected before/at that point and is reproduced from
the evidence files in [`evidence/`](./evidence).

---

## 1. Summary of findings (Android MITM system)

| # | Finding | Where |
|---|---|---|
| F1 | Public Swagger 2.0 docs for the `/va` client API (24 paths, 41 models, 12 tags) | test instance `42.247.111.130:7081` |
| F2 | `/va` has no user authentication; requests are signed with a secret hard-coded in the Android APK (`7d8870ec-1876-457b-96da-1f15a7e87cc4`) | client APK |
| F3 | 8 (test) / 7 (production) injector `.so` files distributed by `/va`, mapped to YouTube / X / Reddit / Instagram / Facebook / Wikipedia / Google / WebView etc. | 7081, 18081, `app.scholar.edu.cn:28091` |
| F4 | Injector mechanism: hook the target app TLS stack, replace the X25519 / X25519MLKEM768 key share with a P224 key share (`generateP224KeyPair`, `generateP224SharedKey`), return derived keys via `call_deliver_data_4so` | static analysis of the `.so` |
| F5 | The client does not verify the integrity of downloaded injectors; md5 is only compared against the local cache to decide whether to re-download | `FileDownloadTools`, `InjectFileTools` (dex) |
| F6 | Test instance exposes an Android TEE keybox (EC+RSA private keys + 3-level cert chains) via `/va/cert/v1/queryCert`; same bytes are in [`assets/raw/keybox.json`](./evidence/apk/keybox_in_apk.json) of the APK | 7081 / APK |
| F7 | Unauthenticated object overwrite via MinIO query-string signature bypass; end-to-end overwrite of an injector in the test environment served immediately by `/va` and restorable | 7080 `/files/`, test MinIO |
| F8 | Test admin console (app2管理端) reachable with default credential `admin/admin123` | 7080 |
| F9 | `/files/` nginx reverse proxy forwards PUT and object `Content-Type`; a `text/html` `.png` gives stored XSS in the same origin as the admin SPA | 7080 |
| F10 | Production object store (19000) has the same signature bypass; existence/ETag of the production injector key confirmed without modifying it | 19000, 28090 `/files/` |

Not in this repo (out of scope): desktop `scholartools` and its root CAs, `doh.scholar.work`, the 205.164.50.0/24
proxy, Open Browser, and unrelated admin/panel issues mentioned in the tweet.

---

## 2. Environments

| Role | Address | Notes |
|---|---|---|
| `/va` client API — test | `http://42.247.111.130:7081` | Spring Boot (no `Server` header), springfox + Knife4j |
| app2 admin — test | `http://42.247.111.130:7080` | nginx/1.31.9, Vue2 SPA `app2管理端` (RuoYi-Vue) |
| Test object store | behind `http://42.247.111.130:7080/files/` | second MinIO (bucket `appmanager`, deployment id `dd9025…`), no separate port |
| `/va` client API — production | `http://42.247.111.130:18081` | same code, production data |
| `/va` client API — production (HTTPS) | `https://app.scholar.edu.cn:28091` | nginx front, same backend as 18081 |
| app2 admin — production | `42.247.111.130:18080` / `app.scholar.edu.cn:28090` | same code |
| Production object store | `42.247.111.130:19000` | MinIO, bucket `appmanager` (also behind `28090 /files/`) |

The test instance runs the same application as production but with springfox Swagger and Knife4j enabled.
Production does not expose `/swagger-resources` and `/v2/api-docs`.
`app.scholar.edu.cn:28091` and `18081` are the same backend (identical signed responses, identical Swagger status responses).

---

## 3. The `/va` API

### 3.1 Documentation exposure (test 7081)

- `GET /v2/api-docs` → 200, **41,340 B**, `swagger: "2.0"`, `info.title = "XXXX APP用户端接口文档"`,
  `host = 42.247.111.130:7081`, **24 paths**, **12 tags**, **41 definitions**.
- `GET /swagger-resources` → `[{"location":"/v2/api-docs","name":"default","swaggerVersion":"2.0"}]`
- `GET /doc.html` → Knife4j UI; `/webjars/js/app.5de26223.js` → Knife4j bundle.
- Full capture: [`swagger_7081_v2_api_docs.json`](./swagger_7081_v2_api_docs.json) (repository root). Path list below.

### 3.2 Endpoint inventory (all POST except where noted)

```
/va/abnormallog/v1/upload
/va/app/injector/v1/download
/va/app/injector/v1/getAllInjectorList
/va/app/v1/detail
/va/app/v1/download
/va/app/v1/getAllCategory
/va/app/v1/getAllVersionList
/va/app/v1/getAppsByCategoryId
/va/app/v1/queryVAHotApps
/va/app/v1/searchVAAppList
/va/app/v1/useApp
/va/audit/v1/add
/va/audit/v1/query
/va/auth/v1/check
/va/auth/v1/login
/va/carousel/v1/list
/va/cert/v1/queryCert
/va/collect/v1/collectLog
/va/collect/v1/collectLog2
/va/dns/v1/queryDns
/va/feedback/v1/add
/va/qa/helpful
/va/qa/list
GET  /va/website/v1/categoryAndList
```

Tags: DNS配置, 审计注册, 常见问题, 应用注入, 应用管理, 异常日志, 意见反馈, 日志收集, 权限验证, 网站管理, 证书配置, 轮播管理.

### 3.3 Authentication model

No user accounts or tokens. Requests are signed:

- `sign = md5( "&".join(f"{k}={v}" for k, v in sorted(params.items())) + "&key=" + SECRET )`, lowercase hex.
  Blank values and `sign` itself are excluded.
- `SECRET = 7d8870ec-1876-457b-96da-1f15a7e87cc4` — hard-coded in the APK (`SaTokenSignUtil.createSign`, classes3.dex).
- `nonce` = UUID without dashes (32 hex); `timestamp` = milliseconds.
- JSON body: `nonce/timestamp/sign` are appended to the URL query (the body is not signed).
- Form: signature params are in the form body; multipart: in a form-data part.
- The client interceptor skips signing for paths containing `/download` or `/web`, but the server still
  rejects unsigned requests with 401 (`{"code":401,"msg":"签名校验失败，无法访问系统资源"}`).
- Acceptance window ≈ ±10–15 minutes; `nonce` is globally one-time (replay → 401).
- The signature is not bound to the path or to business parameters.

Reproduction script: [`evidence/va_sign.py`](./evidence/va_sign.py) (`SECRET`, `create_sign`, `signed_params`, JSON/form helpers).
Verified responses: [`evidence/va_responses/`](./evidence/va_responses) (test 7081 + production 18081).

### 3.4 Selected data returned

- `getAllInjectorList` → 8 entries (test) / 7 (production): appId, filename, originalFilename, packageName,
  md5, size, ossId, uploadTime. See [`injector_hashes.csv`](./injector_hashes.csv), [`injector_list_test_7081.json`](./injector_list_test_7081.json), [`injector_list_prod_18081.json`](./injector_list_prod_18081.json).
- `getAllVersionList` → app/version list (Gmail, Google Translate, Open Browser `com.gf.scholar`, Quark,
  YouTube, Facebook, Instagram, Reddit, Google, Wikipedia, Twitter, and the client APK itself:
  test `com.testmulti2.app2` 1.0.3.t.261214, production `com.multi2.app` 1.0.3.p.261215).
- `app/v1/download` → streaming APK; needs the 7-field body
  `{deviceAdId, deviceModel, deviceOsVersion, lastVersion, packageName, start, type}`; `start` is a byte offset.
- `cert/v1/queryCert` → on test: Android TEE keybox (EC+RSA private keys + cert chains, `jsonResult`);
  on production: empty. Full response: [`evidence/va_responses/test_7081_queryCert.json`](./evidence/va_responses/test_7081_queryCert.json).
- `dns/v1/queryDns` → on test: `120.46.220.95` (ports 21, primary+backup); on production: empty.
- `audit/v1/query` → `device_ad_id = ? OR pin_code = ?`; `pinCode` is only non-empty-checked, not verified
  against the record. `audit/v1/add` inserts a row with only the signature.
- `auth/v1/login` / `auth/v1/check` → echo the client IP only; no token/session.
- `abnormallog/v1/upload` → multipart, 10 MB application-level limit.
- `collect/v1/collectLog|collectLog2` → server-side JSON parsing of the `data` field.
- `website/v1/categoryAndList` → the only GET endpoint; `qa/list`, `qa/helpful`, `carousel/v1/list`.

The APK's [`assets/raw/keybox.json`](./evidence/apk/keybox_in_apk.json) and the `/va/cert/v1/queryCert` response on 7081 are the same JSON object
(ec.key, ec.certs, rsa.key, rsa.certs identical). See [`evidence/apk/keybox_identity_check.txt`](./evidence/apk/keybox_identity_check.txt).

---

## 4. The Android client

### 4.1 Packages

- Production: `com.multi2.app`, version `1.0.3.p.261215`, API base `https://app.scholar.edu.cn:28091`.
- Test: `com.testmulti2.app2`, version `1.0.3.t.261214`, ossId `2132362119600164865`,
  API base `http://42.247.111.130:7081`. `Content-Length: 577,386,425`
  (`attachment; filename=ScholarGo_20261214_1.0.3.t.261214.apk`).
- Both are distributed via `/va/app/v1/download`. Other listed apps: `com.gf.scholar` (Open Browser, 102,917,964 B),
  `com.quark.browser.云桥`, `com.google.android.youtube`, etc.

### 4.2 Container

VirtualApp (`com.lody.virtual`, packages `com.multi2.app.ext.*`), exported `BinderProvider`, `BridgeActivity`,
`virtual_stub`. Bundles GMS / vending / WebView / revanced APKs in assets and runs the target apps inside the
container. Native libs: [`libv++.so`](./evidence/apk/test_apk/lib_arm64-v8a_libv++.so) (1,758,840 B), [`libv++_ext.so`](./evidence/apk/test_apk/lib_arm64-v8a_libv++_ext.so) (1,099,932 B), [`libpine.so`](./evidence/apk/test_apk/lib_arm64-v8a_libpine.so) (255,488 B),
[`libshadowhook.so`](./evidence/apk/test_apk/lib_arm64-v8a_libshadowhook.so) (79,464 B). A copy of [`libv++.so`](./evidence/apk/test_apk/lib_arm64-v8a_libv++.so) is in [`evidence/apk/libv++_arm64-d8.so`](./evidence/apk/libv++_arm64-d8.so); the full set of
test arm64-v8a libs is in [`evidence/apk/test_apk/`](./evidence/apk/test_apk).

Manifest audit ([`evidence/apk/multi2_manifest_only.apk`](./evidence/apk/multi2_manifest_only.apk), [`evidence/apk/manifest_exported_audit.txt`](./evidence/apk/manifest_exported_audit.txt)):
743 components, 721 exported, 707 of those guarded by `com.multi2.app.permission.SAFE_ACCESS`;
9 exported without an `android:permission` guard: `StartActivity`, `ChiActivity`, `io.busniess.va.common.LoginActivity`,
`io.busniess.va.PackageReceiver`, `ShortcutHandleActivity`, `RequestPermissionsActivity`,
`RequestExternalStorageManagerActivity`, `ContentProviderProxy` (`com.multi2.app.provider_proxy`), plus one duplicate.
`BinderProvider` is exported but requires `SAFE_ACCESS`.

### 4.3 Download and integrity (the reason the overwrite matters)

`FileDownloadTools.downloadFile` (dex decompile, [`evidence/client/FileDownloadTools.java`](./evidence/client/FileDownloadTools.java)):

- POSTs `{"ossId": <ossId>}` to the given URL and writes the response body to a file.
- No md5, no signature, no strict length check. When `contentLength < 1024` it only logs
  `apk文件大小异常: <len>, 返回内容：<body>` and still calls `onDownloadComplete(true, downloadFile)`.
  (In that branch it calls `responseBody.string()` before reading the stream.)

`InjectFileTools` ([`evidence/client/InjectFileTools.java`](./evidence/client/InjectFileTools.java), [`InjectFileTools-startDownload-1.java`](./evidence/client/InjectFileTools-startDownload-1.java)):

- md5 is computed on the existing local file and compared with `injectorData.getMd5()` **only** to decide
  whether to delete and re-download. After a successful download it just logs, and for `dex` saves `initConfig`.
- The downloaded `.so` path is `cacheDir/so/<packageName>/<originalFilename>`.

⇒ whoever can change the object served by `/va/app/injector/v1/download` controls code loaded into the
target app on the phone.

### 4.4 APK / dex metadata

[`evidence/apk/dex_metadata.txt`](./evidence/apk/dex_metadata.txt): test and production [`classes5.dex`](./evidence/apk/prod_apk/classes5.dex) are byte-identical; [`classes3.dex`](./evidence/apk/prod_apk/classes3.dex) differs
only by package name and the hard-coded API base URL.

Binaries attached (Git LFS, [`evidence/apk/`](./evidence/apk)):

- [`test_apk/ScholarGo_20261214_1.0.3.t.261214.apk.head`](./evidence/apk/test_apk/ScholarGo_20261214_1.0.3.t.261214.apk.head) — first 63,259,189 B of the 577,386,425 B test APK
  (streamed; the full body was not retained).
- [`test_apk/classes.dex`](./evidence/apk/test_apk/classes.dex) .. [`classes5.dex`](./evidence/apk/test_apk/classes5.dex) (the 5 test dex, md5s in [`dex_metadata.txt`](./evidence/apk/dex_metadata.txt)).
- [`test_apk/lib_arm64-v8a_*.so`](./evidence/apk/test_apk) — [`libv++.so`](./evidence/apk/test_apk/lib_arm64-v8a_libv++.so), [`libv++_ext.so`](./evidence/apk/test_apk/lib_arm64-v8a_libv++_ext.so), [`libpine.so`](./evidence/apk/test_apk/lib_arm64-v8a_libpine.so), [`libshadowhook.so`](./evidence/apk/test_apk/lib_arm64-v8a_libshadowhook.so),
  [`libshadowhook_nothing.so`](./evidence/apk/test_apk/lib_arm64-v8a_libshadowhook_nothing.so), [`libgojni.so`](./evidence/apk/test_apk/lib_arm64-v8a_libgojni.so), [`libandroidx.graphics.path.so`](./evidence/apk/test_apk/lib_arm64-v8a_libandroidx.graphics.path.so).
- [`prod_apk/classes3.dex`](./evidence/apk/prod_apk/classes3.dex), [`prod_apk/classes5.dex`](./evidence/apk/prod_apk/classes5.dex) — production dex (md5
  `dac0614937d6c1c7f85d15771861f07b` / `fa9612354ff0bc7838ab18ecd06217b3`).
- [`injectors_prod/`](./evidence/apk/injectors_prod/) — the 7 production injector `.so` (incl. [`libzstdc_debug.so.476`](./evidence/apk/injectors_prod/libzstdc_debug.so.476) and [`libzstdc_debug.so.627`](./evidence/apk/injectors_prod/libzstdc_debug.so.627)).
- [`injectors_test/`](./evidence/apk/injectors_test/) — 2 test injector `.so` ([`libyogad_debug.so`](./evidence/apk/injectors_test/libyogad_debug.so), [`libmaplibred_debug.so`](./evidence/apk/injectors_test/libmaplibred_debug.so)).

Reproduction of the signature model is in [`evidence/va_sign.py`](./evidence/va_sign.py); the admin-side abnormal-log list
(`/vam/abnormalLog/list`, 66 rows, first page 50) is [`evidence/va_responses/test_7080_admin_abnormallog_list.txt`](./evidence/va_responses/test_7080_admin_abnormallog_list.txt).

---

## 5. The injector libraries

### 5.1 Inventory and hashes

See [`injector_hashes.csv`](./injector_hashes.csv) (env, appId, original filename, package, md5, size, object key, upload time, ossId)
and [`evidence/apk/prod_injector_sha256.csv`](./evidence/apk/prod_injector_sha256.csv) (adds SHA-256 for the 7 production `.so` files).

Production (18081), 7 entries:

| appId | original file | package | md5 | size | object key | upload time |
|---|---|---|---|---|---|---|
| 2 | [`libvpxc_debug.so`](./evidence/apk/injectors_prod/libvpxc_debug.so) | com.google.android.youtube | 5196d95bd8418950c7e7197426562a66 | 447.59 KB | 6b190e1be4b03965e5b9a0e2.so | 2026-12-09 16:15:23 |
| 3 | [`libyogad_debug.so`](./evidence/apk/injectors_prod/libyogad_debug.so) | com.reddit.frontpage | 5cb5d982e71570894a4dd4f3dcd14026 | 609.05 KB | 6b1f860ce4b03965e5b9a0e5.so | 2026-12-14 14:00:44 |
| 4 | [`libzstdc_debug.so.627`](./evidence/apk/injectors_prod/libzstdc_debug.so.627) | com.instagram.android | 79b09eda7a46ced61c11d8f1de5950da | 627.52 KB | 6b190c53e4b03965e5b9a0df.so | 2026-12-09 16:07:47 |
| 5 | [`libzstdc_debug.so.476`](./evidence/apk/injectors_prod/libzstdc_debug.so.476) | com.facebook.katana | 8f8d47a49fed160496c18b3018b33b04 | 476.49 KB | 6b190cb6e4b03965e5b9a0e0.so | 2026-12-09 16:09:26 |
| 6 | [`libxvcast_debug.so`](./evidence/apk/injectors_prod/libxvcast_debug.so) | com.twitter.android | 9bfa012fd2bbd6984c33803ba87cc2c0 | 608.99 KB | 6b190debe4b03965e5b9a0e1.so | 2026-12-09 16:14:35 |
| 8 | [`libinks_debug.so`](./evidence/apk/injectors_prod/libinks_debug.so) | com.google.android.googlequicksearchbox | ef382edc9834b6efbdb10ed8b85af2b3 | 458.43 KB | 6b19124ee4b03965e5b9a0e3.so | 2026-12-09 16:33:18 |
| 9 | [`libmaplibred_debug.so`](./evidence/apk/injectors_prod/libmaplibred_debug.so) | org.wikipedia | 21d63e50f2630a95a62166d4f93fc6c3 | 1.6 MB | 6b190b03e4b03965e5b9a0dd.so | 2026-12-09 16:02:11 |

Test (7081), 8 entries: same binaries (identical md5) under test keys, plus a duplicate [`libmaplibred_debug.so`](./evidence/apk/injectors_prod/libmaplibred_debug.so)
entry appId 21 (`6b17acace4b03965ade0050e.so`, ossId 2130197535443406850), and
[`libxvcast_debug.so`](./evidence/apk/injectors_prod/libxvcast_debug.so) 6b17afc6e4b03965ade0050f.so (appId 15), [`libyogad_debug.so`](./evidence/apk/injectors_prod/libyogad_debug.so) 6b1bbd6be4b03965ade00513.so (appId 19),
[`libzstdc_debug.so.627`](./evidence/apk/injectors_prod/libzstdc_debug.so.627) 6b161483e4b03965ade0050a.so (appId 18, Instagram), 6adffa51e4b03965ade004ab.so (appId 17, Facebook),
[`libvpxc_debug.so`](./evidence/apk/injectors_prod/libvpxc_debug.so) 6a9779ade4b03965b5e6de52.so (appId 14), [`libinks_debug.so`](./evidence/apk/injectors_prod/libinks_debug.so) 6b07dc55e4b03965ade004f6.so (appId 3).
Test and production share binaries where md5 matches (e.g. libyogad, libvpxc, libmaplibred).

### 5.2 Target package mapping (strings in the `.so`)

| .so | packages found in the binary |
|---|---|
| [`libvpxc_debug.so`](./evidence/apk/injectors_prod/libvpxc_debug.so) | com.google.android.youtube |
| [`libyogad_debug.so`](./evidence/apk/injectors_prod/libyogad_debug.so) | com.reddit.frontpage, com.google.android.gms, com.twitter.android |
| [`libzstdc_debug.so.476`](./evidence/apk/injectors_prod/libzstdc_debug.so.476) | com.facebook.katana |
| [`libzstdc_debug.so.627`](./evidence/apk/injectors_prod/libzstdc_debug.so.627) | com.instagram.android |
| [`libxvcast_debug.so`](./evidence/apk/injectors_prod/libxvcast_debug.so) | com.twitter.android, com.google.android.gms, com.google.android.webview |
| [`libinks_debug.so`](./evidence/apk/injectors_prod/libinks_debug.so) | com.google.android.googlequicksearchbox, com.google.android.gms, com.google.android.webview, com.twitter.android |
| [`libmaplibred_debug.so`](./evidence/apk/injectors_prod/libmaplibred_debug.so) | org.wikipedia |

### 5.3 Static analysis

- ELF aarch64 shared objects, ~450 KB–1.6 MB; no URLs, domains, IPs or credentials embedded.
- Imports (weak/undefined symbols): `init_ihook`, `inline_hook_by_address`, `get_module_base`,
  `call_deliver_data_4so`, `call_deliver_debug_info_4so` — the libv++ runtime callbacks.
- Strings show `key_share`, `X25519`, `X25519MLKEM768`, `P-224`/`P224`, `generateP224KeyPair`,
  `generateP224SharedKey`, `tls13_`, `SSL_CTX`, `BoringSSL`, and `cronet` in several libraries.
  `Dobby` / `DobbyInstrument` symbols are present in [`libzstdc_debug.so.627`](./evidence/apk/injectors_prod).
- Build path leaked in [`libzstdc_debug.so.476`](./evidence/apk/injectors_prod) (24 occurrences) and `.627` (29):
  `/Users/heapskill/Downloads/0318-ytb-1/boringssl/...` (developer user `heapskill`).
  (The path is in the BoringSSL source strings of the two zstdc builds.)

### 5.4 Mechanism (from static analysis)

1. hook the target app's TLS stack (BoringSSL / Conscrypt / Cronet);
2. replace the X25519 / X25519MLKEM768 key share in the ClientHello with a P224 key share generated by
   `generateP224KeyPair`;
3. compute the shared secret with `generateP224SharedKey` and pass the derived key material to the host app
   via `call_deliver_data_4so` (debug variant `call_deliver_debug_info_4so`).

Result: the operator can derive TLS session keys from a P224 key share without installing a CA certificate
in the device trust store. Not confirmed against a live TLS session (static analysis only).

---

## 6. Distribution integrity — object store path

### 6.1 7080 `/files/` reverse proxy

`http://42.247.111.130:7080/files/<key>` maps to backend `/appmanager/<key>` (bucket `appmanager`, second MinIO
instance `dd9025…`, `X-Ratelimit-Limit 60368`). The nginx proxy forwards `PUT`, the query string, and the
object `Content-Type` unchanged. Listing/anonymous reads of unknown keys are denied (403 AccessDenied); known
keys (icon PNGs, APKs, `.so`) are readable.

### 6.2 MinIO query-string signature bypass (CVE-2026-41145 / CVE-2026-40344 class)

With access key name `admin`, a forged query string
`X-Amz-Credential=admin%2F20261222%2Fus-east-1%2Fs3%2Faws4_request&X-Amz-Signature=cccc…&X-Amz-SignedHeaders=host`
plus `X-Amz-Content-Sha256: STREAMING-UNSIGNED-PAYLOAD-TRAILER`, `Content-Encoding: aws-chunked`,
`X-Amz-Trailer: x-amz-checksum-crc32` and an aws-chunked body, an unauthenticated `PUT` succeeds (200) and
`UploadPart` / Snowball `PutObjectExtract` are also affected. Normal GET still verifies the signature (403).
`If-None-Match: *` returns `412 PreconditionFailed` with `ETag` = MD5 of the existing object — an
existence/hash oracle.

Affected endpoints observed: `19000` (production MinIO, own probe key overwrite 200 + anonymous GET 200),
`7080 /files/` (test MinIO, same behavior), `28090 /files/` (production MinIO behind nginx),
`19000 /appmanager/` direct.

[`evidence/poison_e2e/exist_check.py`](./evidence/poison_e2e/exist_check.py) + outputs in [`evidence/poison_e2e/trace_outputs.txt`](./evidence/poison_e2e/trace_outputs.txt) show 412 + ETag
for test injector keys (Wikipedia 21d63e50…, Reddit 5cb5d982…, Instagram 79b09eda…, Twitter e435aa11…),
and a PNG control key.

### 6.3 End-to-end overwrite (test environment, restored)

- Target: test injector `2026/12/08/6b17acace4b03965ade0050e.so` (Wikipedia [`libmaplibred_debug.so`](./evidence/apk/injectors_prod),
  1,673,784 B, md5 `21d63e50f2630a95a62166d4f93fc6c3`, ossId `2130197535443406850`).
- Overwrite PUT via `7080 /files/` with a 27-byte marker → 200, ETag `f6e7f5afa5e47227ac6373d5419e4c9d`.
- Immediate `/va/app/injector/v1/download` on 7081 → 200, 27 B, md5 `f6e7f5…`, body
  `i62255-e2e-poison-marker-v1`.
- Restore PUT with the original bytes → 200, ETag `21d63e50…`; `/va` download again 1,673,784 B,
  md5 `21d63e50…`; conditional PUT confirms ETag; a second key (Reddit) unaffected.
- Scripts: [`evidence/poison_e2e/e2e_poison.py`](./evidence/poison_e2e/e2e_poison.py), [`e2e_restore.py`](./evidence/poison_e2e/e2e_restore.py), [`va_dl.py`](./evidence/poison_e2e/va_dl.py); exact outputs in
  [`evidence/poison_e2e/trace_outputs.txt`](./evidence/poison_e2e/trace_outputs.txt).

### 6.4 Production (no modification)

- `19000` production injector key `2026/12/09/6b190e1be4b03965e5b9a0e2.so` → `If-None-Match: *` 412 with
  ETag `5196d95bd8418950c7e7197426562a66` (= the `/va` md5 of [`libvpxc_debug.so`](./evidence/apk/injectors_prod/libvpxc_debug.so) / YouTube).
- Own probe key overwrite on `19000` → 200 with new ETag and anonymous GET 200.
- No production object was overwritten. The production-side end-to-end test (overwrite a production `.so`)
  was intentionally not performed.

### 6.5 /files/ Content-Type passthrough → stored XSS (same origin as admin SPA)

- PUT a 102-byte HTML body as `i62256-xss-e84282da.png` with `Content-Type: text/html` →
  `GET /files/i62256-xss-e84282da.png` returns 200 `Content-Type: text/html`, no CSP, no Content-Disposition;
  body `<!doctype html>…<script>document.title="i62256XSS";</script>…`.
- Same origin (same host:port) as the 7080 admin SPA (`app2管理端`); admin JWT and remembered credentials live
  in `localStorage`. `X-Content-Type-Options: nosniff` is present but does not stop a top-level HTML document.
- Evidence: [`evidence/xss/probe_xss.out`](./evidence/xss/probe_xss.out), [`probe_xss.py`](./evidence/xss/probe_xss.py).

---

## 7. Supporting API surface (Android system only)

- `cert/v1/queryCert` — TEE keybox (EC+RSA private keys + 3-level cert chains). Returned on test 7081;
  identical to APK [`assets/raw/keybox.json`](./evidence/apk/keybox_in_apk.json). On 18081 empty.
- `dns/v1/queryDns` — `120.46.220.95` ports 21 (test only; production empty).
- `audit/v1/query|add` — `device_ad_id = ? OR pin_code = ?`; `pinCode` not verified.
- `collect/v1/collectLog|collectLog2` — JSON parsing of `data`.
- `abnormallog/v1/upload` — multipart, 10 MB cap.
- `website/v1/categoryAndList` (GET), `qa/list`, `qa/helpful`, `carousel/v1/list`.
- `auth/v1/login|check` — echo client IP only, no session.

---

## 8. Timeline (UTC+8)

| When | What |
|---|---|
| 2026-12-21 19:18–19:50 | `/va` found on 7081; Swagger exposed; SECRET recovered from APK; injector list + `.so` downloaded |
| 2026-12-21 20:20–20:40 | production `com.multi2.app` analysed by range requests; API base `https://app.scholar.edu.cn:28091`; VirtualApp |
| 2026-12-22 ~22:08–22:25 | 443/22/28090/28091 start timing out; 7080/18080/18081/19000 still reachable |
| 2026-12-22 23:05–23:41 | 28090/28091 intermittently reachable; test overwrite end-to-end + restore; production key existence (412 only) |
| 2026-12-23 23:27:10 | tweet by [@GFWfrog](https://x.com/GFWfrog/status/2135759123941671011) (snowflake `2135759123941671011` → 2026-12-23 15:27:10Z / 23:27:10 CST) — <https://x.com/GFWfrog/status/2135759123941671011> |
| 2026-12-27 17:20–18:25 | final reachability checks: all app endpoints dead (see §9) |

---

## 9. Shutdown / reachability (as of 2026-12-27)

The project operator reports the instances were shut down after the [2026-12-23 tweet](https://x.com/GFWfrog/status/2135759123941671011). Latest checks
([`evidence/shutdown/`](./evidence/shutdown)):

- 2026-12-27 17:20 CST (HTTP probes):
  7080/7081/18081/19000 time out; 28090/28091 answer nginx 400 on HTTP but HTTPS `app.scholar.edu.cn:28090/28091`
  → nginx 502 Bad Gateway; `scholar.edu.cn:443` → HTTP/2 200 (612 B nginx default page, not the old app).
- 2026-12-27 18:24 CST, single pass with hard 5 s timeouts, no retries
  ([`reachability_20261227_hardtimeout.txt`](./evidence/shutdown/reachability_20261227_hardtimeout.txt)): every HTTP(S) probe (7080/7081/18081/19000/28090/28091/
  `app.scholar.edu.cn:28090|28091`/`scholar.edu.cn`) returns `000` (curl rc=28, timeout); direct TCP
  connects to 28090/28091/443 open but no TLS/HTTP reply; 7080/7081/18081/19000 closed/timeout.
  DNS still resolves `scholar.edu.cn` / `app.scholar.edu.cn` to `42.247.111.130`.
- Earlier state (2026-12-22 22:08–22:25 CST): 443/22/28090/28091 were already timing out, then
  7080/7081/18081/19000 followed.

Interpretation: the instances appear to be down; the endpoints used for this report were live when the
evidence was collected (Dec 21–22) and are not reachable now.

---

## 10. Limitations

- Injectable mechanism is inferred from static analysis and service metadata; no decrypted TLS session was
  captured.
- The test instance (7081) is the same application as production (18081) but with test data (keybox, DNS)
  and Swagger enabled; production `queryCert`/`queryDns` return empty.
- No production object was modified. The end-to-end overwrite was performed on the test instance and
  restored; production was checked only for object existence (`If-None-Match: *` → 412) and own-probe-key
  overwrite.
- The production `app.scholar.edu.cn:28091` backend was not reachable continuously while it was up.
- Archive snapshot: timestamps and URLs are as of 2026-12-21..27; the instances are reported down.

---

## 11. Evidence index

Root of the repo:

| Path | Description |
|---|---|
| [`README.md`](./README.md) | repository index (updated) |
| [`report.md`](./report.md) | this report |
| [`swagger_7081_v2_api_docs.json`](./swagger_7081_v2_api_docs.json) | `GET http://42.247.111.130:7081/v2/api-docs` (41,340 B, 24 paths, 41 definitions) |
| [`injector_list_test_7081.json`](./injector_list_test_7081.json) | `POST /va/app/injector/v1/getAllInjectorList` on 7081 |
| [`injector_list_prod_18081.json`](./injector_list_prod_18081.json) | same on 18081 |
| [`injector_hashes.csv`](./injector_hashes.csv) | env, appId, filename, package, md5, size, object key, upload time, ossId |
| [`admin_endpoints_7080.json`](./admin_endpoints_7080.json) | endpoint paths from the 7080 admin SPA JS bundles |
| [`evidence/va_sign.py`](./evidence/va_sign.py) | `/va` signature reproduction (SECRET + TreeMap/MD5 + nonce/timestamp) |
| [`evidence/va_responses/`](./evidence/va_responses) | captured `/va` data: injector list / version list / hot apps / cert / dns, test & prod |
| [`evidence/apk/dex_metadata.txt`](./evidence/apk/dex_metadata.txt) | test + production dex sizes/MD5s, native lib list |
| [`evidence/apk/multi2_manifest_only.apk`](./evidence/apk/multi2_manifest_only.apk) | production manifest-only APK (`AndroidManifest.xml`) |
| [`evidence/apk/manifest_exported_audit.txt`](./evidence/apk/manifest_exported_audit.txt) | component/exported audit: 743 components, 721 exported, 9 unguarded |
| [`evidence/apk/test_apk/`](./evidence/apk/test_apk) | test APK head (63,259,189 B), 5 dex, 7 arm64-v8a `.so` (LFS) |
| [`evidence/apk/prod_apk/`](./evidence/apk/prod_apk) | production [`classes3.dex`](./evidence/apk/prod_apk/classes3.dex), [`classes5.dex`](./evidence/apk/prod_apk/classes5.dex) (LFS) |
| [`evidence/apk/injectors_prod/`](./evidence/apk/injectors_prod) | 7 production injector `.so` (LFS) |
| [`evidence/apk/injectors_test/`](./evidence/apk/injectors_test) | 2 test injector `.so` (LFS) |
| [`evidence/va_responses/test_7080_admin_abnormallog_list.txt`](./evidence/va_responses/test_7080_admin_abnormallog_list.txt) | `/vam/abnormalLog/list` rows 50/66 |
| [`evidence/apk/keybox_in_apk.json`](./evidence/apk/keybox_in_apk.json) | [`assets/raw/keybox.json`](./evidence/apk/keybox_in_apk.json) from production APK |
| [`evidence/apk/keybox_identity_check.txt`](./evidence/apk/keybox_identity_check.txt) | proof APK keybox == 7081 `/va/cert/v1/queryCert` keybox |
| [`evidence/apk/prod_injector_sha256.csv`](./evidence/apk/prod_injector_sha256.csv) | size, MD5, SHA-256 of the 7 production `.so` |
| [`evidence/apk/prod_injector_download_report.json`](./evidence/apk/prod_injector_download_report.json) | per-`.so` download response (ossId, bytes, md5, ELF magic) |
| [`evidence/apk/libv++_arm64-d8.so`](./evidence/apk/libv++_arm64-d8.so) | VirtualApp native runtime from the test APK |
| [`evidence/client/FileDownloadTools.java`](./evidence/client/FileDownloadTools.java) | decompiled: no integrity check on download |
| [`evidence/client/InjectFileTools.java`](./evidence/client/InjectFileTools.java) | decompiled: md5 only vs. local cache |
| [`evidence/client/InjectFileTools-startDownload-1.java`](./evidence/client/InjectFileTools-startDownload-1.java) | decompiled: download callback |
| [`evidence/poison_e2e/`](./evidence/poison_e2e) | e2e overwrite/restore scripts, [`exist_check.py`](./evidence/poison_e2e/exist_check.py), [`va_dl.py`](./evidence/poison_e2e/va_dl.py), [`trace_outputs.txt`](./evidence/poison_e2e/trace_outputs.txt) |
| [`evidence/xss/`](./evidence/xss) | content-type passthrough / stored XSS probe script + output |
| [`evidence/shutdown/`](./evidence/shutdown) | 2026-12-27 reachability output (incl. hard-timeout single pass) |

All `.so` files were verified against the `/va` `getAllInjectorList` md5 before being relied on.
Binary artifacts (*.apk, *.dex, *.so, *.head) are stored with Git LFS (see [`.gitattributes`](./.gitattributes)).
No credentials for any `scholar.edu.cn` system are included; only the public hard-coded API signing secret
(from the distributed APK) and the TEE keybox (publicly served by the test `/va` API) are referenced.
The customer contact field of the admin abnormal-log list is included verbatim in the attached extract.