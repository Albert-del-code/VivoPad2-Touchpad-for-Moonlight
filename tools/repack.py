# Copy all upstream APK data entries except old signing files and primary dex,
# insert patched dex and separately built adapter dex.
import zipfile,sys
from copy import copy
base,patched,adapter,output=sys.argv[1:]
with zipfile.ZipFile(base) as a,zipfile.ZipFile(patched) as b,zipfile.ZipFile(output,'w') as o:
 assert 'classes2.dex' not in a.namelist()
 for i in a.infolist():
  name=i.filename
  if name.startswith('META-INF/') and (name.upper().endswith(('.RSA','.DSA','.EC','.SF')) or name.upper()=='META-INF/MANIFEST.MF'):continue
  o.writestr(copy(i),b.read(name) if name=='classes.dex' else a.read(name))
 o.write(adapter,'classes2.dex',compress_type=zipfile.ZIP_STORED)
