"""Narrow regression checks. This is not a review of native library internals."""
from pathlib import Path
import subprocess, zipfile, re
root=Path(__file__).resolve().parents[1]
import os
unsigned=os.getenv("UNSIGNED")=="1"
apk=root/("MyVoice-1.0.0-unsigned.apk" if unsigned else "MyVoice-1.0.0.apk")
if not unsigned: subprocess.run(['apksigner','verify',str(apk)],check=True)
perms=subprocess.check_output(['aapt','dump','permissions',str(apk)],text=True)
assert [x for x in perms.splitlines() if 'permission' in x]==["uses-permission: name='android.permission.RECORD_AUDIO'"]
with zipfile.ZipFile(apk) as z:
    assert {p for p in z.namelist() if p.endswith('.so')}=={
        'lib/arm64-v8a/libonnxruntime.so','lib/arm64-v8a/libonnxruntime4j_jni.so'}
    assert not any(p.endswith(('.onnx','.wav','.pcm','.p12')) for p in z.namelist())
for f in (root/'app').rglob('*.kt'):
    assert not re.search(r'android.util.Log|ClipboardManager|Settings.Secure|Build.SERIAL|java.net\.|AdvertisingId|MediaStore|WebView|Firebase|TelephonyManager',f.read_text()),f
print('PASS permission allowlist, native library names, basic source checks')
manifest=subprocess.check_output(['aapt','dump','xmltree',str(apk),'AndroidManifest.xml'],text=True)
assert 'android.permission.BIND_INPUT_METHOD' in manifest and 'android.view.InputMethod' in manifest
method=subprocess.check_output(['aapt','dump','xmltree',str(apk),'res/xml/method.xml'],text=True)
assert 'imeSubtypeMode' in method and '"voice"' in method
source='\n'.join(p.read_text() for p in (root/'app').rglob('*.kt'))
assert source.count('.commitText(')==1
assert not re.search(r'getTextBeforeCursor|getTextAfterCursor|getSelectedText|getSurroundingText|getExtractedText|performEditorAction|sendKeyEvent|setComposingText',source)
print('PASS keyboard registration, single commit site, editor access checks')
pause=subprocess.check_output(['aapt','dump','xmltree',str(apk),'res/drawable/recording_pause.xml'],text=True)
assert '0xfff57410' in pause and '0xffffffff' in pause
assert 'M31,7 H35 V22 H31 Z M39,7 H43 V22 H39 Z' in pause
assert 'setImageResource(PAUSE_ART)' in source
assert 'pauseKey.visibility = if (ui.recording) View.VISIBLE else View.GONE' in source
print('PASS packaged orange vector, two white bars and recording-state binding')
switch_art=subprocess.check_output(['aapt','dump','xmltree',str(apk),'res/drawable/previous_keyboard.xml'],text=True)
assert '0xff71e9c6' in switch_art and '0xffe3ecea' in switch_art
assert 'setImageResource(KEYBOARD_ART)' in source and 'switchToPreviousInputMethod()' in source
assert 'setOnLongClickListener { picker(); true }' in source and 'switcher.isEnabled = ui.canSwitch' in source
print('PASS packaged keyboard and return arrow, switch handlers and enabled-state guard')
badging=subprocess.check_output(['aapt','dump','badging',str(apk)],text=True)
assert "name='app.myvoice.android.preview' versionCode='18' versionName='1.0.0'" in badging
assert "application: label='MyVoice'" in badging and 'MyVoice Preview' not in badging
assert "launchable-activity: name='app.myvoice.android.MainActivity'" in badging
assert 'app.myvoice.android.VoiceKeyboard' in manifest
print('PASS upgrade package, version, components and branding')
if not unsigned:
    cert=subprocess.check_output(['apksigner','verify','--print-certs',str(apk)],text=True)
    assert 'Signer #1 certificate SHA-256 digest: 863baa869f9afd606762c44f02847ad56ea58af750bdb71407c886406f1a80b8' in cert
    assert 'app.myvoice.android.preview' in manifest
    assert 'TYPE_TEXT_VARIATION_PASSWORD' in source and 'IME_FLAG_NO_PERSONALIZED_LEARNING' in source
    print('PASS MyVoice signer, package and local test field declarations')

# Fail closed if the reviewed runtime or the Android component set changes.
import hashlib
reviewed = {
    'lib/arm64-v8a/libonnxruntime.so': '999ecfdb5b5a13e4097487773b6d71ce8a075408a237daab072e8f5e817bd78e',
    'lib/arm64-v8a/libonnxruntime4j_jni.so': '5614bd018cca9031c4dbcfc2a3bece42fae52861a92ff09c4bd2491bd93ac758',
}
with zipfile.ZipFile(apk) as z:
    assert len(z.namelist()) == len(set(z.namelist()))
    assert [n for n in z.namelist() if n.endswith('.dex')] == ['classes.dex']
    for name,digest in reviewed.items():
        assert hashlib.sha256(z.read(name)).hexdigest() == digest, name
    dex = z.read('classes.dex')
    for marker in (b'Landroid/provider/Settings$Secure;', b'Landroid/telephony/',
                   b'AdvertisingIdClient', b'FirebaseAnalytics', b'AppsFlyerLib',
                   b'Landroid/content/ClipboardManager;', b'Landroid/location/LocationManager;'):
        assert marker not in dex, marker
for attribute in ('allowBackup','usesCleartextTraffic'):
    assert any('android:'+attribute+'(' in line and line.rstrip().endswith(')0x0')
               for line in manifest.splitlines()), attribute
assert 'android:debuggable(' not in manifest
assert sorted(re.findall(r'E: (activity|activity-alias|service|receiver|provider) ',manifest)) == ['activity','service']
assert not re.search(r'\.setTelemetry\s*\(|\.putString\s*\(|\.putStringSet\s*\(',source)
for name in ('MainActivity.kt','VoiceKeyboard.kt'):
    ui=(root/'app/src/main/java/app/myvoice/android'/name).read_text()
    for flag in ('FLAG_SECURE','IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS',
                 'IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS','isSaveEnabled = false'):
        assert flag in ui, (name,flag)
subprocess.run(['zipalign','-c','-P','16','4',str(apk)],check=True)
print('PASS reviewed runtime hashes, selected DEX markers, backup flags, UI safeguards and APK alignment')
