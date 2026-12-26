# dexstr.py file.dex word...: the methods that use a text containing one of the words
import sys, struct
d=open(sys.argv[1],'rb').read(); words=[w.encode() for w in sys.argv[2:]]
u32=lambda o: struct.unpack_from('<I',d,o)[0]; u16=lambda o: struct.unpack_from('<H',d,o)[0]
def leb(o):
    r=s=0
    while True:
        b=d[o]; o+=1; r|=(b&127)<<s; s+=7
        if b<128: return r,o
ns,so,nt,to,_,_,nf,fo,nm,mo,nc,co=struct.unpack_from('<12I',d,0x38)
def st(i):
    _,o=leb(u32(so+4*i)); return d[o:d.index(b'\0',o)]
ty=lambda i: st(u32(to+4*i)).decode()
want={i:st(i) for i in range(ns) if any(w in st(i) for w in words)}
for c in range(nc):
    at=u32(co+32*c+24)
    if not at: continue
    sf,at=leb(at); inf,at=leb(at); dm,at=leb(at); vm,at=leb(at)
    for _ in range(sf+inf): _,at=leb(at); _,at=leb(at)
    for n in (dm,vm):
        m=0
        for _ in range(n):
            a,at=leb(at); m+=a; _,at=leb(at); code,at=leb(at)
            if not code: continue
            size=u32(code+12); ins=struct.unpack_from('<%dH'%size,d,code+16)
            for k,w in enumerate(ins[:-1]):
                op=w&255
                i=ins[k+1] if op==0x1a else ins[k+1]|ins[k+2]<<16 if op==0x1b and k+2<size else -1
                if i in want: print(ty(u32(co+32*c)),st(u32(mo+8*m+4)).decode(),repr(want[i].decode('utf8','replace'))[:110])
