#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
TC="${TOOLCHAIN:-$HOME/toolchain}"
JAVA="${JAVA_HOME:-$TC/venv/lib/python3.11/site-packages/jdk4py/java-runtime}/bin/java"
ANDROID="${ANDROID_JAR:-$TC/android-platforms/android-35/android.jar}"
TOOLS="${TOOLSJAR:-$TC/npm/dataslope-tools-jar-1.0.0/tools.jar}"
DIR="$(mktemp -d)"; trap 'rm -rf "$DIR"' EXIT
python3 - "$DIR" <<'PY'
from pathlib import Path
import sys
root=Path(sys.argv[1])/'src'
files={
'java/lang/invoke/LambdaMetafactory.java':'''package java.lang.invoke; public final class LambdaMetafactory { public static CallSite metafactory(MethodHandles.Lookup c,String n,MethodType t,MethodType s,MethodHandle h,MethodType i) throws LambdaConversionException {throw new UnsupportedOperationException();} public static CallSite altMetafactory(MethodHandles.Lookup c,String n,MethodType t,Object... a) throws LambdaConversionException {throw new UnsupportedOperationException();} }''',
'android/content/Context.java':'''package android.content; public class Context { public static final String NOTIFICATION_SERVICE="notification"; public static final int MODE_PRIVATE=0; public Object getSystemService(String n){return new android.app.NotificationManager();} public SharedPreferences getSharedPreferences(String n,int m){return new SharedPreferences();} }''',
'android/content/SharedPreferences.java':'''package android.content; public class SharedPreferences { public String getString(String k,String d){return d;} }''',
'android/content/Intent.java':'''package android.content; public class Intent { String action; int mode; public Intent(){} public Intent(String a){action=a;} public Intent(Context c,Class<?> k){} public Intent setAction(String a){action=a;return this;} public String getAction(){return action;} public Intent putExtra(String k,int v){mode=v;return this;} public Intent putExtra(String k,boolean v){return this;} public Intent putExtra(String k,String v){return this;} public int getIntExtra(String k,int d){return mode;} }''',
'android/app/Service.java':'''package android.app; public class Service extends android.content.Context { public static final int START_NOT_STICKY=2; public int stops; public void onCreate(){} public int onStartCommand(android.content.Intent i,int f,int id){return 0;} public void onDestroy(){} public android.os.IBinder onBind(android.content.Intent i){return null;} public void stopSelf(){stops++;} public void startForeground(int id,Notification n){} public void startForeground(int id,Notification n,int t){} }''',
'android/app/Notification.java':'''package android.app; public class Notification { public static class Builder { public Builder(android.content.Context c,String s){} public Builder setSmallIcon(int v){return this;} public Builder setContentTitle(CharSequence v){return this;} public Builder setContentText(CharSequence v){return this;} public Builder setContentIntent(PendingIntent v){return this;} public Builder setOngoing(boolean v){return this;} public Builder setOnlyAlertOnce(boolean v){return this;} public Builder setAutoCancel(boolean v){return this;} public Builder addAction(Action a){return this;} public Notification build(){return new Notification();} } public static class Action { public static class Builder { public Builder(Object icon,CharSequence text,PendingIntent p){} public Action build(){return new Action();} } } }''',
'android/app/NotificationChannel.java':'''package android.app; public class NotificationChannel { public NotificationChannel(String s,CharSequence n,int i){} }''',
'android/app/NotificationManager.java':'''package android.app; public class NotificationManager { public static final int IMPORTANCE_LOW=2, IMPORTANCE_DEFAULT=3; public void createNotificationChannel(NotificationChannel c){} public void notify(int id,Notification n){} public void cancel(int id){} }''',
'android/app/PendingIntent.java':'''package android.app; public class PendingIntent { public static final int FLAG_UPDATE_CURRENT=1,FLAG_IMMUTABLE=2; public static PendingIntent getService(android.content.Context c,int id,android.content.Intent i,int f){return new PendingIntent();} public static PendingIntent getActivity(android.content.Context c,int id,android.content.Intent i,int f){return new PendingIntent();} }''',
'android/content/pm/ServiceInfo.java':'''package android.content.pm; public class ServiceInfo { public static final int FOREGROUND_SERVICE_TYPE_MICROPHONE=128; }''',
'android/os/Build.java':'''package android.os; public class Build { public static class VERSION { public static int SDK_INT=35; } }''',
'android/os/IBinder.java':'''package android.os; public interface IBinder {}''',
'android/os/Looper.java':'''package android.os; public class Looper { public static Looper getMainLooper(){return new Looper();} }''',
'android/os/SystemClock.java':'''package android.os; public class SystemClock { public static long elapsedRealtime(){return 1000;} }''',
'android/os/Handler.java':'''package android.os; import java.util.*; public class Handler { static class Item {Runnable r; long d; Item(Runnable r,long d){this.r=r;this.d=d;}} public static List<Item> tasks=new ArrayList<>(); public Handler(Looper l){} public boolean postDelayed(Runnable r,long d){tasks.add(new Item(r,d));return true;} public void removeCallbacks(Runnable r){for(int i=tasks.size()-1;i>=0;i--)if(tasks.get(i).r==r)tasks.remove(i);} public void removeCallbacksAndMessages(Object x){tasks.clear();} public static void runDelay(long d){for(int i=0;i<tasks.size();i++)if(tasks.get(i).d==d){Runnable r=tasks.remove(i).r;r.run();return;}throw new AssertionError("missing timer "+d);} }''',
'android/os/Bundle.java':'''package android.os; import java.util.*; public class Bundle { ArrayList<String> a; public Bundle(String s){a=new ArrayList<>();a.add(s);} public ArrayList<String> getStringArrayList(String k){return a;} }''',
'android/speech/RecognitionListener.java':'''package android.speech; public interface RecognitionListener { void onReadyForSpeech(android.os.Bundle b); void onBeginningOfSpeech(); void onRmsChanged(float r); void onBufferReceived(byte[] b); void onEndOfSpeech(); void onPartialResults(android.os.Bundle b); void onEvent(int e,android.os.Bundle b); void onError(int e); void onResults(android.os.Bundle b); }''',
'android/speech/RecognizerIntent.java':'''package android.speech; public class RecognizerIntent { public static final String ACTION_RECOGNIZE_SPEECH="recognize", EXTRA_LANGUAGE_MODEL="model", LANGUAGE_MODEL_FREE_FORM="free", EXTRA_LANGUAGE="lang", EXTRA_PARTIAL_RESULTS="partial", EXTRA_MAX_RESULTS="max"; }''',
'android/speech/SpeechRecognizer.java':'''package android.speech; public class SpeechRecognizer { public static final String RESULTS_RECOGNITION="results"; public static final int ERROR_INSUFFICIENT_PERMISSIONS=9,ERROR_LANGUAGE_NOT_SUPPORTED=12,ERROR_LANGUAGE_UNAVAILABLE=13,ERROR_CLIENT=5,ERROR_NO_MATCH=7,ERROR_SPEECH_TIMEOUT=6; public static RecognitionListener listener; public static int stops; public static boolean isRecognitionAvailable(android.content.Context c){return true;} public static SpeechRecognizer createSpeechRecognizer(android.content.Context c){return new SpeechRecognizer();} public void setRecognitionListener(RecognitionListener l){listener=l;} public void startListening(android.content.Intent i){} public void stopListening(){stops++;} public void cancel(){} public void destroy(){} }''',
'android/widget/Toast.java':'''package android.widget; public class Toast { public static final int LENGTH_LONG=1; public static Toast makeText(android.content.Context c,CharSequence s,int d){return new Toast();} public void show(){} }''',
'org/json/JSONArray.java':'''package org.json; public class JSONArray { public JSONArray(String s){} }''',
'com/gt30pro/launcher/MainActivity.java':'''package com.gt30pro.launcher; public class MainActivity {}''',
'com/gt30pro/launcher/R.java':'''package com.gt30pro.launcher; public final class R { public static class drawable { public static final int ic_voice_mic=1; } }''',
'com/gt30pro/launcher/VoiceController.java':'''package com.gt30pro.launcher; import android.content.*; public class VoiceController { public static int delivered; public static String phrase,display; public static boolean valid=true; public static void refreshButtons(){} public static void resetWave(){} public static void voiceLevel(float r){} public static void showTranscript(String v){display=v;} public static void clearTranscript(){display="";} public static void showFinalTranscript(){} public static boolean foregroundUnlocked(Context c){return valid;} public static boolean reviewValid(Context c){return valid;} public static boolean deliver(int m,String s){delivered++;phrase=s;return true;} public static Intent destination(Context c,String s){return new Intent();} }''',
'com/gt30pro/launcher/CalendarVoiceSummary.java':'''package com.gt30pro.launcher; public class CalendarVoiceSummary { public static String summarize(org.json.JSONArray a,java.time.LocalDate d){return "ringkasan";} }''',
'com/gt30pro/launcher/VoiceReplies.java':'''package com.gt30pro.launcher; public class VoiceReplies { public VoiceReplies(android.content.Context c,android.os.Handler h){} public void cancel(){} public void close(){} public boolean isBusy(){return false;} public void speak(String s,Runnable done){done.run();} }''',
'com/gt30pro/launcher/VoiceReviewServiceTest.java':'''package com.gt30pro.launcher;
import android.content.Intent; import android.os.Bundle; import android.os.Handler; import android.speech.SpeechRecognizer;
public class VoiceReviewServiceTest {
 static void ok(boolean c,String message){if(!c)throw new AssertionError(message);}
 static Intent action(String a){return new Intent().setAction(a);}
 static VoiceService start(int mode){ VoiceController.delivered=0; VoiceController.valid=true; VoiceService s=new VoiceService(); s.onCreate(); s.onStartCommand(action(VoiceService.ACTION_START).putExtra("mode",mode),0,1); return s; }
 static void result(String text){SpeechRecognizer.listener.onResults(new Bundle(text));}
 static void partial(String text){SpeechRecognizer.listener.onPartialResults(new Bundle(text));}
 static void close(VoiceService s){s.onDestroy();}
 public static void main(String[] args){
  VoiceService s=start(VoiceCommands.COMBINED); partial("yo hari"); ok(VoiceController.delivered==0,"partial executed"); result("yo hari ini"); ok(VoiceController.delivered==0,"final executed before approval"); s.onStartCommand(action(VoiceService.ACTION_APPROVE),0,2); ok(VoiceController.delivered==1 && VoiceController.phrase.equals("yo hari ini"),"approval failed"); s.onStartCommand(action(VoiceService.ACTION_APPROVE),0,3); ok(VoiceController.delivered==1,"duplicate execution");close(s);
  s=start(VoiceCommands.COMBINED); partial("ketik rapat");s.onStartCommand(action(VoiceService.ACTION_APPROVE),0,2);ok(VoiceController.delivered==0,"executed before final");result("ketik rapat kelas");ok(VoiceController.delivered==1 && VoiceController.phrase.equals("ketik rapat kelas"),"final after approval");close(s);
  s=start(VoiceCommands.COMBINED);s.onStartCommand(action(VoiceService.ACTION_FINISH),0,2);result("input rapat");ok(VoiceController.delivered==0,"hold release executed");s.onStartCommand(action(VoiceService.ACTION_APPROVE),0,3);ok(VoiceController.delivered==1,"hold approval failed");close(s);
  s=start(VoiceCommands.COMBINED);int count=SpeechRecognizer.stops;s.onStartCommand(action(VoiceService.ACTION_FINISH),0,2);s.onStartCommand(action(VoiceService.ACTION_APPROVE),0,3);ok(SpeechRecognizer.stops==count+1,"stopListening repeated");result("masukkan tugas");ok(VoiceController.delivered==1,"approve during hold finalization");close(s);
  s=start(VoiceCommands.COMBINED);partial("ketik rahasia");s.onStartCommand(action(VoiceService.ACTION_STOP),0,2);close(s);result("ketik rahasia");ok(VoiceController.delivered==0,"cancel executed or stale result handled");
  s=start(VoiceCommands.COMBINED);partial("ketik rapat");s.onStartCommand(action(VoiceService.ACTION_APPROVE),0,2);SpeechRecognizer.listener.onError(SpeechRecognizer.ERROR_NO_MATCH);ok(VoiceController.delivered==0,"incomplete result executed");close(s);
  s=start(VoiceCommands.COMBINED);result("yo hari ini");VoiceController.valid=false;s.onStartCommand(action(VoiceService.ACTION_APPROVE),0,2);ok(VoiceController.delivered==0,"background executed");close(s);
  s=start(VoiceCommands.COMBINED);partial("ketik rapat");s.onStartCommand(action(VoiceService.ACTION_APPROVE),0,2);Handler.runDelay(3000);result("ketik rapat");ok(VoiceController.delivered==0,"timed-out callback executed");close(s);
  s=start(VoiceCommands.COMMAND);result("yo hari ini");ok(VoiceController.delivered==1,"legacy mode changed");close(s);
  System.out.println("Voice service: staged results, approval, hold release, cancel, focus and stale timeouts OK");
 }
}'''
}
for name,content in files.items():
 p=root/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(content)
PY
mkdir -p "$DIR/stub" "$DIR/classes"
JAVAC=("$JAVA" -Dsun.boot.class.path="$DIR/stub:$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$DIR/stub:$ANDROID")
"${JAVAC[@]}" -d "$DIR/stub" "$DIR/src/java/lang/invoke/LambdaMetafactory.java"
"${JAVAC[@]}" -d "$DIR/classes" $(find "$DIR/src" -name '*.java' ! -path '*/java/lang/invoke/*') app/src/main/java/com/gt30pro/launcher/VoiceService.java app/src/main/java/com/gt30pro/launcher/VoiceCommands.java app/src/main/java/com/gt30pro/launcher/VoiceReviewBuffer.java
"$JAVA" -cp "$DIR/classes" com.gt30pro.launcher.VoiceReviewServiceTest
