scholar.edu.cn — Android-side TLS interception (evidence package)
===============================================================

## Report

**The report is [`report.md`](./report.md)** — read this first. It is adapted
from the gist and re-verified against the evidence in this repository; its
section 11 is the full evidence index.

This repository is the evidence companion to that report, on the Android-app
TLS-manipulation system of the scholar.edu.cn "International Academic Resource
Access Channel" (国际学术资源访问专用通道).

Scope: the `/va` client API, the `com.multi2.app` / `com.testmulti2.app2`
VirtualApp client, the injector `.so` libraries, the Android TEE keybox, and
the object-store path that distributes those libraries. Other items exposed
in the [2026-12-23 tweet](https://x.com/GFWfrog/status/2135759123941671011) are out of scope.

The instances were shut down after the [2026-12-23 tweet](https://x.com/GFWfrog/status/2135759123941671011); see
[`evidence/shutdown/`](./evidence/shutdown/) for the 2026-12-27 reachability
evidence. Everything in this repo was collected while the endpoints were live
(2026-12-21..22).

Top-level files
---------------

- [`report.md`](./report.md) — **the report** (adapted from the gist and
  re-verified against the evidence below). Section 11 is the full evidence
  index.
- [`swagger_7081_v2_api_docs.json`](./swagger_7081_v2_api_docs.json) —
  `GET http://42.247.111.130:7081/v2/api-docs` (Swagger 2.0, title
  "XXXX APP用户端接口文档", 24 paths, 41 definitions).
- [`injector_list_test_7081.json`](./injector_list_test_7081.json) —
  `POST /va/app/injector/v1/getAllInjectorList` on 7081 (8 entries).
- [`injector_list_prod_18081.json`](./injector_list_prod_18081.json) —
  same call on 18081 (7 entries; production instance).
- [`injector_hashes.csv`](./injector_hashes.csv) — env, appId,
  originalFilename, packageName, md5, size, objectKey, uploadTime, ossId.
- [`admin_endpoints_7080.json`](./admin_endpoints_7080.json) — endpoint paths
  extracted from the JS bundles of the 7080 admin SPA
  (http://42.247.111.130:7080/).

evidence/
---------

- [`evidence/va_sign.py`](./evidence/va_sign.py) — `/va` signature
  reproduction (hard-coded SECRET).
- [`evidence/va_responses/`](./evidence/va_responses/) — `/va` data:
  injector list, version list, hot apps, cert, dns (test + prod), plus
  [`test_7080_admin_abnormallog_list.txt`](./evidence/va_responses/test_7080_admin_abnormallog_list.txt)
  (contact field as returned, unmasked).
- [`evidence/apk/`](./evidence/apk/) — dex metadata, keybox, injector
  SHA-256/ETags, libv++,
  [`manifest_exported_audit.txt`](./evidence/apk/manifest_exported_audit.txt),
  [manifest-only APK](./evidence/apk/multi2_manifest_only.apk),
  `test_apk/` (test APK head 63,259,189 B, 5 dex, 7 arm64-v8a `.so`),
  `prod_apk/` (`classes3.dex`, `classes5.dex`), `injectors_prod/` (7
  production injector `.so`), `injectors_test/` (2 test injector `.so`).
- [`evidence/client/`](./evidence/client/) — decompiled
  [`FileDownloadTools.java`](./evidence/client/FileDownloadTools.java) /
  [`InjectFileTools.java`](./evidence/client/InjectFileTools.java).
- [`evidence/poison_e2e/`](./evidence/poison_e2e/) — end-to-end
  overwrite/restore on the test object store.
- [`evidence/xss/`](./evidence/xss/) — `/files/` Content-Type passthrough
  (stored XSS probe).
- [`evidence/shutdown/`](./evidence/shutdown/) — 2026-12-27 reachability
  checks.

Binary files (`.apk`, `.dex`, `.so`, `.head`) are stored with Git LFS; see
[`.gitattributes`](./.gitattributes). Run `git lfs install && git lfs pull`
after cloning.

Security note
-------------
The only "secrets" in this repository are (a) the API signing secret
hard-coded in the distributed APK (7d8870ec-1876-457b-96da-1f15a7e87cc4)
and (b) the Android TEE keybox served publicly by the test `/va` API.
No scholar.edu.cn account credentials are included.

Verification status
-------------------
- All `.so` hashes match the `/va` `getAllInjectorList` md5
  ([`injector_hashes.csv`](./injector_hashes.csv)).
- The APK keybox (`assets/raw/keybox.json`) is byte-identical to the
  `/va/cert/v1/queryCert` response on the test instance
  ([`evidence/apk/keybox_identity_check.txt`](./evidence/apk/keybox_identity_check.txt)).
- The test overwrite was reverted and verified
  ([`evidence/poison_e2e/trace_outputs.txt`](./evidence/poison_e2e/trace_outputs.txt)).
- No production object was modified; production was only checked for object
  existence (`If-None-Match: *` -> 412) and an own probe key overwrite.
- The binary evidence (APK head, dex, native libs, injector `.so`) is attached
  and hashed in [`evidence/apk/`](./evidence/apk/)
  ([`dex_metadata.txt`](./evidence/apk/dex_metadata.txt),
  [`prod_injector_sha256.csv`](./evidence/apk/prod_injector_sha256.csv)).
  The test APK is represented by its first 63,259,189 bytes (the full
  577,386,425-byte body was streamed and not retained).