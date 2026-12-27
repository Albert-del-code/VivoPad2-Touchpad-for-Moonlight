"""Make a private parallel test install; preserve code and resource IDs."""
import sys,zipfile,zlib,hashlib,struct,copy
old='com.limelight.touchpadedition'
new='com.limelight.vivopad2edition'
label_old=b'Moonlight (Touchpad Edition)'
label_new=b'Moonlight (VivoPad2 v2.6 RC)'
assert len(old)==len(new) and len(label_old)==len(label_new)
with zipfile.ZipFile(sys.argv[1]) as src,zipfile.ZipFile(sys.argv[2],'w') as dst:
    for info in src.infolist():
        data=src.read(info.filename)
        if info.filename=='AndroidManifest.xml':
            assert data.count(old.encode('utf-16le'))==2
            data=data.replace(old.encode('utf-16le'),new.encode('utf-16le'))
        elif info.filename=='resources.arsc':
            assert data.count(old.encode('utf-16le'))==1 and data.count(label_old)==1
            data=data.replace(old.encode('utf-16le'),new.encode('utf-16le')).replace(label_old,label_new)
        elif info.filename=='classes.dex':
            assert data.count(old.encode())==1
            d=bytearray(data.replace(old.encode(),new.encode()))
            d[12:32]=hashlib.sha1(d[32:]).digest()
            d[8:12]=struct.pack('<I',zlib.adler32(d[12:]) & 0xffffffff)
            data=bytes(d)
        dst.writestr(copy.copy(info),data)
