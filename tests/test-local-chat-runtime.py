from pathlib import Path
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
java=root/'app/src/main/java/com/gt30pro/launcher'
runtime=(java/'LocalChatRuntime.java').read_text();activity=(java/'LocalChatActivity.java').read_text()
service=(java/'VoiceService.java').read_text();download=(java/'ModelDownload.java').read_text()
native=(root/'tools/local-ai/runtime/chat.cpp').read_text();build=(root/'tools/build_local.sh').read_text()
assert 'System.loadLibrary("gt30_local_chat")' in runtime
assert 'ModelIntegrity.matches(m.bytes,size,m.sha,digest.digest())' in runtime
assert 'if(cancelled)return' in runtime and 'nativeCancel()' in runtime and 'current==this' in runtime
assert 'm.bytes+384_000_000L' in runtime and 'messages.size()>7' in runtime
assert 'llama_log_set(silent,nullptr);ggml_log_set(silent,nullptr)' in native
assert 'mp.n_gpu_layers=0' in native and 'cp.abort_callback=stop_decode' in native
assert 'add_tokens(v,text,false,tokens)' in native and ' /no_think' in native
assert 'LocalChatRuntime.isBusy()' in download
assert 'LocalChatRuntime.start(this,index,turns' in activity and 'onStop()' in activity and 'history.clear()' in activity
assert 'VoiceController.openLocalChat(this,content)' in service and 'review.approvedText()' in service
manifest=ET.parse(root/'app/src/main/AndroidManifest.xml').getroot();ns='{http://schemas.android.com/apk/res/android}'
chat=manifest.find("application/activity[@%sname='.LocalChatActivity']" % ns)
assert chat is not None and chat.get(ns+'exported')=='false'
assert 'lib/arm64-v8a/libgt30_local_chat.so' in build
assert (root/'app/src/main/jniLibs/arm64-v8a/libgt30_local_chat.so').is_file()
assert 'MIT License' in (root/'app/src/main/assets/licenses/llama-cpp-MIT.txt').read_text()
print('Local CPU runtime packaging, verified-model gate, bounded history, cancellation and voice approval wiring OK (Android execution not tested)')
