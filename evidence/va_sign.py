#!/usr/bin/env python3
"""VAM /va/* client API signer, reverse-engineered from com.testmulti2.app2 classes3.dex
(SaTokenSignUtil / SaTokenSignInterceptor).

createSign: TreeMap over params (exclude blank keys, exclude "sign"),
join k=v with '&', append '&key=' + SECRET, MD5 hex lowercase (UTF-8).
nonce = UUID(no dashes), timestamp = System.currentTimeMillis().
JSON-body requests: nonce/timestamp/sign go in URL query; body is NOT signed.
FormBody requests: signed params (incl. nonce/timestamp/sign) go in form body, query cleared.
"""
import hashlib, json, time, uuid, urllib.parse
import requests

SECRET = "7d8870ec-1876-457b-96da-1f15a7e87cc4"

def create_sign(params: dict) -> str:
    items = sorted((k, v) for k, v in params.items() if k and k != "sign")
    s = "&".join(f"{k}={v}" for k, v in items) + "&key=" + SECRET
    return hashlib.md5(s.encode("utf-8")).hexdigest()

def signed_params(params: dict) -> dict:
    p = {k: ("" if v is None else str(v)) for k, v in params.items() if k and str(k).strip()}
    p["nonce"] = uuid.uuid4().hex
    p["timestamp"] = str(int(time.time() * 1000))
    p["sign"] = create_sign(p)
    return p
S = requests.Session()
S.trust_env = False

def post_json(base, path, body=None, extra_query=None, token=None, timeout=20):
    q = dict(extra_query or {})
    sp = signed_params(q)
    url = base + path + "?" + urllib.parse.urlencode(sp)
    headers = {"Content-Type": "application/json; charset=utf-8"}
    if token:
        headers["satoken"] = token
    data = json.dumps(body if body is not None else {}).encode()
    r = S.post(url, data=data, headers=headers, timeout=timeout)
    return r

def post_form(base, path, form=None, extra_query=None, timeout=20):
    p = dict(extra_query or {}); p.update(form or {})
    sp = signed_params(p)
    url = base + path
    r = S.post(url, data=sp, timeout=timeout)  # application/x-www-form-urlencoded
    return r

def get_query(base, path, params=None, timeout=20):
    sp = signed_params(params or {})
    url = base + path + "?" + urllib.parse.urlencode(sp)
    return S.get(url, timeout=timeout)

if __name__ == "__main__":
    import sys
    base = sys.argv[1] if len(sys.argv) > 1 else "http://42.247.111.130:7081"
    r = post_json(base, "/va/app/v1/getAllVersionList")
    print(r.status_code, r.text[:1000])
