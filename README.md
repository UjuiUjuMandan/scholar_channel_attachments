scholar.edu.cn — TLS interception evidence (attachments)
=========================================================

swagger_7081_v2_api_docs.json
    Response of GET http://42.247.111.130:7081/v2/api-docs (Swagger 2.0,
    title "XXXX APP用户端接口文档", 24 paths, 41 definitions).

injector_list_test_7081.json
    Response of POST http://42.247.111.130:7081/va/app/injector/v1/getAllInjectorList
    (8 entries; test instance).

injector_list_prod_18081.json
    Same call on http://42.247.111.130:18081 (7 entries; production instance).

injector_hashes.csv
    Combined table: env, appId, originalFilename, packageName, md5, size,
    objectKey, uploadTime, ossId.

admin_endpoints_7080.json
    Endpoint paths extracted from the JS bundles of the 7080 admin SPA
    (http://42.247.111.130:7080/).

Notes
-----
- All requests were made from a non-whitelisted network without any user
  account. /va requests are signed with a secret hard-coded in the Android
  APK (7d8870ec-1876-457b-96da-1f15a7e87cc4); see the report, section 5.3.
- No production object was modified. The overwrite test was performed on the
  test instance and reverted; production was only checked for object
  existence (If-None-Match: * -> 412).
