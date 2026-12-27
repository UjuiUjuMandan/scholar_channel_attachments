import hashlib, json, time, uuid, urllib.parse, requests, sys
requests.packages.urllib3.disable_warnings()
SECRET="7d8870ec-1876-457b-96da-1f15a7e87cc4"
P=None  # optional proxy dict
S=requests.Session(); S.trust_env=False
if P: S.proxies=P
def sign(p):
    items=sorted((k,v) for k,v in p.items() if k and k!='sign')
    return hashlib.md5(('&'.join(f'{k}={v}' for k,v in items)+'&key='+SECRET).encode()).hexdigest()
def sp(p=None):
    q={k:str(v) for k,v in (p or {}).items() if k and str(k).strip()}
    q['nonce']=uuid.uuid4().hex; q['timestamp']=str(int(time.time()*1000)); q['sign']=sign(q); return q
def dl(base, ossid, out=None, start=0):
    url=base+'/va/app/injector/v1/download?'+urllib.parse.urlencode(sp({}))
    r=S.post(url, data=json.dumps({'ossId':str(ossid),'start':start}), headers={'Content-Type':'application/json','User-Agent':'okhttp/3.14.9'}, timeout=90, stream=True)
    ct=r.headers.get('Content-Type'); cl=r.headers.get('Content-Length'); cd=r.headers.get('Content-Disposition'); df=r.headers.get('download-filename')
    if out:
        n=0; h=hashlib.md5()
        with open(out,'wb') as f:
            for c in r.iter_content(65536): f.write(c); h.update(c); n+=len(c)
        r.close()
        return r.status_code, ct, cl, cd, df, n, h.hexdigest()
    d=r.content; r.close()
    return r.status_code, ct, cl, cd, df, len(d), hashlib.md5(d).hexdigest(), d[:200]
if __name__=='__main__':
    ossid=sys.argv[1] if len(sys.argv)>1 else '2130197535443406850'
    base=sys.argv[2] if len(sys.argv)>2 else 'http://42.247.111.130:7081'
    res=dl(base, ossid)
    print(res[:7]); print('bodyhead', res[7] if len(res)>7 else b'')
