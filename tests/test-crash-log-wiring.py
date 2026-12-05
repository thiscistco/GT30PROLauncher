from pathlib import Path
r=Path(__file__).resolve().parents[1]
manifest=(r/'app/src/main/AndroidManifest.xml').read_text()
app=(r/'app/src/main/java/com/gt30pro/launcher/LauncherApp.java').read_text()
log=(r/'app/src/main/java/com/gt30pro/launcher/CrashLog.java').read_text()
main=(r/'app/src/main/java/com/gt30pro/launcher/BottomSwipeActivity.java').read_text()
assert 'android:name=".LauncherApp"' in manifest, 'Application terdaftar'
assert 'CrashLog.install(this)' in app, 'handler dipasang sejak proses aplikasi dibuat'
assert 'previous.uncaughtException(thread,error)' in log, 'handler sistem sebelumnya tetap dijalankan'
assert 'getFilesDir()' in log and 'CrashLogFile.write' in log, 'log disimpan privat tanpa izin penyimpanan'
assert 'Build.MANUFACTURER' in log and 'Build.VERSION.SDK_INT' in log, 'identitas perangkat/Android ikut tercatat'
assert 'CrashLogFormat.format' in log, 'stack trace diformat'
assert 'CrashLog.showPending(this)' in main, 'laporan ditampilkan pada start launcher berikutnya'
assert 'Intent.ACTION_SEND' in log and 'EXTRA_TEXT' in log, 'laporan dapat dibagikan sebagai teks'
print('Crash diagnostics are installed process-wide, preserve the prior handler and share app-private reports')
