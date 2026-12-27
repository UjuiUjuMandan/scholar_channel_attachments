import base64, struct, zlib, time, requests, hashlib
requests.packages.urllib3.disable_warnings()
P=None  # set to a {'http':..., 'https':...} proxy dict only if required
s=requests.Session(); s.trust_env=False
B='http://42.247.111.130:7080'
KEY='2026/12/08/6b17acace4b03965ade0050e.so'
QS=('X-Amz-Algorithm=AWS4-HMAC-SHA256'
    '&X-Amz-Credential=admin%2F20261222%2Fus-east-1%2Fs3%2Faws4_request'
    '&X-Amz-Date=20261222T160000Z&X-Amz-Expires=300&X-Amz-SignedHeaders=host'
    '&X-Amz-Signature='+'c'*64)
def crc32b64(d): return base64.b64encode(struct.pack('>I', zlib.crc32(d)&0xffffffff)).decode()
data=open('backup_test_wiki_libmaplibred.so','rb').read()
print('backup len', len(data), 'md5', hashlib.md5(data).hexdigest())
wire=(('%x'%len(data)).encode()+b'\r\n'+data+b'\r\n0\r\nx-amz-checksum-crc32:'+crc32b64(data).encode()+b'\r\n\r\n')
H={'X-Amz-Content-Sha256':'STREAMING-UNSIGNED-PAYLOAD-TRAILER','Content-Encoding':'aws-chunked',
   'X-Amz-Decoded-Content-Length':str(len(data)),'X-Amz-Trailer':'x-amz-checksum-crc32','Content-Type':'application/octet-stream'}
r=s.put(B+'/files/'+KEY+'?'+QS, data=wire, headers=H, proxies=P, timeout=300)
print('RESTORE PUT ->', r.status_code, r.headers.get('ETag'), r.text[:200].replace('\n',' '))
