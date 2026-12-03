#!/usr/bin/env bash
# Host integration only: runs real JNI + random synthetic model, never trained Qwen or Android.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
: "${ANDROID_NDK_HOME:?Set Android NDK path}"
: "${LLAMA_SOURCE_DIR:?Set pinned llama.cpp source}"
: "${HOST_LLAMA_BIN:?Set host llama.cpp bin directory}"
: "${SYNTHETIC_GGUF:?Set synthetic GGUF}"
[[ $(git -C "$LLAMA_SOURCE_DIR" rev-parse HEAD) == a7a98e0fffed794396b3fbad4dcdbbc184963645 ]]
dir=$(mktemp -d);trap 'rm -rf "$dir"' EXIT
mkdir -p "$dir/stub-src/java/lang/invoke" "$dir/stub" "$dir/src/android/app" "$dir/src/android/content" "$dir/src/android/os" "$dir/src/com/gt30pro/launcher" "$dir/classes" "$dir/include"
cp "$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/include/jni.h" "$dir/include/"
g++ -shared -fPIC -O2 -I"$dir/include" -I"$LLAMA_SOURCE_DIR/include" -I"$LLAMA_SOURCE_DIR/ggml/include" "$root/tools/local-ai/runtime/chat.cpp" -L"$HOST_LLAMA_BIN" -Wl,-rpath,"$HOST_LLAMA_BIN" -lllama -lggml-base -o "$dir/libgt30_local_chat.so"
cat >"$dir/src/android/content/Context.java" <<'JAVA'
package android.content; public class Context {public static final String ACTIVITY_SERVICE="activity";public Context getApplicationContext(){return this;}public Object getSystemService(String name){return new android.app.ActivityManager();}}
JAVA
cat >"$dir/src/android/app/ActivityManager.java" <<'JAVA'
package android.app; public class ActivityManager {public static class MemoryInfo {public boolean lowMemory;public long availMem=Long.MAX_VALUE;}public void getMemoryInfo(MemoryInfo i){}}
JAVA
cat >"$dir/src/android/os/Looper.java" <<'JAVA'
package android.os; public class Looper {public static Looper getMainLooper(){return new Looper();}}
JAVA
cat >"$dir/src/android/os/Handler.java" <<'JAVA'
package android.os; public class Handler {public Handler(Looper l){} public boolean post(Runnable r){r.run();return true;}}
JAVA
cat >"$dir/src/android/os/SystemClock.java" <<'JAVA'
package android.os; public class SystemClock {public static long uptimeMillis(){return java.lang.System.currentTimeMillis();}}
JAVA
cat >"$dir/src/com/gt30pro/launcher/ModelDownload.java" <<'JAVA'
package com.gt30pro.launcher; import java.io.File;import android.content.Context;
class ModelDownload {static class Model {long bytes;String sha;Model(long b,String s){bytes=b;sha=s;}}static Model[] MODELS;static File path;static File model(Context c,int i){return path;}}
JAVA
cat >"$dir/src/com/gt30pro/launcher/LocalChatHostTest.java" <<'JAVA'
package com.gt30pro.launcher;
import java.io.File;import java.util.*;import java.util.concurrent.*;
public class LocalChatHostTest {
 static class L implements LocalChatRuntime.Listener {CountDownLatch latch=new CountDownLatch(1);String result,error;volatile int updates;CountDownLatch update=new CountDownLatch(1);public void onUpdate(String s){updates++;update.countDown();}public void onComplete(String s){result=s;latch.countDown();}public void onError(String s){error=s;latch.countDown();}}
 public static void main(String[] a)throws Exception {
  ModelDownload.path=new File(a[0]);ModelDownload.MODELS=new ModelDownload.Model[]{new ModelDownload.Model(ModelDownload.path.length(),a[1])};
  android.content.Context c=new android.content.Context();L first=new L();
  LocalChatRuntime.Job job=LocalChatRuntime.start(c,0,Arrays.asList("HOST_PRIVATE_SENTINEL"),first);if(job==null || !first.latch.await(90,TimeUnit.SECONDS) || first.error!=null || first.result==null || first.updates==0)throw new AssertionError("synthetic generation failed: "+first.error);
  ModelDownload.MODELS[0].sha="0000000000000000000000000000000000000000000000000000000000000000";L bad=new L();
  job=LocalChatRuntime.start(c,0,Arrays.asList("HOST_PRIVATE_SENTINEL"),bad);if(job==null || !bad.latch.await(20,TimeUnit.SECONDS) || bad.error==null || !bad.error.contains("Verifikasi"))throw new AssertionError("digest not enforced");
  ModelDownload.MODELS[0].sha=a[1];L cancelled=new L();job=LocalChatRuntime.start(c,0,Arrays.asList("HOST_PRIVATE_SENTINEL"),cancelled);if(job==null)throw new AssertionError("busy");if(!cancelled.update.await(30,TimeUnit.SECONDS))throw new AssertionError("no streaming update");job.cancel();
  for(int i=0;i<200 && LocalChatRuntime.isBusy();i++)Thread.sleep(50);
  if(LocalChatRuntime.isBusy() || cancelled.latch.getCount()==0)throw new AssertionError("cancel leaked callback");
  System.out.println("PASS: host JNI synthetic generation, digest rejection, cancellation and no callback after cancel");
 }
}
JAVA
# Final UTF-8 decoding may replace incomplete final token bytes; partial updates wait for valid UTF-8.
JAVA=${JAVA_HOME:-$HOME/toolchain/venv/lib/python3.11/site-packages/jdk4py/java-runtime}/bin/java
TOOLS=${TOOLSJAR:-$HOME/toolchain/npm/dataslope-tools-jar-1.0.0/tools.jar}
ANDROID=${ANDROID_JAR:-$HOME/toolchain/android-platforms/android-35/android.jar}
cat >"$dir/stub-src/java/lang/invoke/LambdaMetafactory.java" <<'JAVA'
package java.lang.invoke; public final class LambdaMetafactory {public static CallSite metafactory(MethodHandles.Lookup c,String n,MethodType t,MethodType s,MethodHandle h,MethodType i) throws LambdaConversionException {throw new UnsupportedOperationException();} public static CallSite altMetafactory(MethodHandles.Lookup c,String n,MethodType t,Object... a) throws LambdaConversionException {throw new UnsupportedOperationException();}}
JAVA
"$JAVA" -Dsun.boot.class.path="$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$ANDROID" -d "$dir/stub" "$dir/stub-src/java/lang/invoke/LambdaMetafactory.java"
# Keep the runtime unchanged except for a shorter response budget in this slow CPU smoke test.
sed 's/bytes,this,256)/bytes,this,8)/' "$root/app/src/main/java/com/gt30pro/launcher/LocalChatRuntime.java" > "$dir/src/com/gt30pro/launcher/LocalChatRuntime.java"
"$JAVA" -Dsun.boot.class.path="$dir/stub:$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -encoding UTF-8 -bootclasspath "$dir/stub:$ANDROID" -d "$dir/classes" $(find "$dir/src" -name '*.java') "$root/app/src/main/java/com/gt30pro/launcher/ModelIntegrity.java"
hash=$(sha256sum "$SYNTHETIC_GGUF" | cut -d' ' -f1)
"$JAVA" -Djava.library.path="$dir" -cp "$dir/classes" com.gt30pro.launcher.LocalChatHostTest "$SYNTHETIC_GGUF" "$hash" >"$dir/out" 2>"$dir/err"
if grep -q 'HOST_PRIVATE_SENTINEL' "$dir/out" "$dir/err"; then echo 'Private input leaked into logs' >&2;exit 1;fi
cat "$dir/out"
