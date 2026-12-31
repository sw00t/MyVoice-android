"""Narrow regression checks. This is not a review of native library internals."""
from pathlib import Path
import subprocess, zipfile, re
root=Path(__file__).resolve().parents[1]
apk=root/'MyVoice-0.2-alpha2.apk'
subprocess.run(['apksigner','verify',str(apk)],check=True)
perms=subprocess.check_output(['aapt','dump','permissions',str(apk)],text=True)
assert [x for x in perms.splitlines() if 'permission' in x]==["uses-permission: name='android.permission.RECORD_AUDIO'"]
with zipfile.ZipFile(apk) as z:
    assert {p for p in z.namelist() if p.endswith('.so')}=={
        'lib/arm64-v8a/libonnxruntime.so','lib/arm64-v8a/libonnxruntime4j_jni.so'}
    assert not any(p.endswith(('.onnx','.wav','.pcm','.p12')) for p in z.namelist())
for f in (root/'app').rglob('*.kt'):
    assert not re.search(r'android.util.Log|ClipboardManager|Settings.Secure|Build.SERIAL|java.net\.|AdvertisingId|MediaStore|WebView|Firebase|TelephonyManager',f.read_text()),f
print('PASS signature, permission allowlist, native library names, basic source checks')
