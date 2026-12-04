#!/usr/bin/env bash
# Exercise the actual Android eye control against deterministic view/animator stubs.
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
'java/lang/invoke/LambdaMetafactory.java':'''package java.lang.invoke; public final class LambdaMetafactory {public static CallSite metafactory(MethodHandles.Lookup c,String n,MethodType t,MethodType s,MethodHandle h,MethodType i) throws LambdaConversionException {throw new UnsupportedOperationException();}}''',
'android/content/Context.java':'''package android.content; public class Context {}''',
'android/graphics/Canvas.java':'''package android.graphics;public class Canvas {public float sx,sy;public int save(){return 1;}public void scale(float x,float y,float px,float py){sx=x;sy=y;}public void rotate(float a,float x,float y){}public void restoreToCount(int s){}}''',
'android/view/animation/LinearInterpolator.java':'''package android.view.animation;public class LinearInterpolator {}''',
'android/view/View.java':'''package android.view; public class View {public static final int VISIBLE=0;public Runnable task;public long delay; public boolean attached=true,shown=true;public int visibility=VISIBLE;public void postDelayed(Runnable r,long d){task=r;delay=d;} public void removeCallbacks(Runnable r){if(task==r)task=null;}public boolean isAttachedToWindow(){return attached;}public boolean isShown(){return shown;}public int getWindowVisibility(){return visibility;}public void invalidate(){}public int getWidth(){return 60;}public int getHeight(){return 60;}protected void onAttachedToWindow(){}protected void onDetachedFromWindow(){}public void onVisibilityAggregated(boolean v){}protected void onWindowVisibilityChanged(int v){}protected void onDraw(android.graphics.Canvas c){} }''',
'android/widget/ImageButton.java':'''package android.widget;public class ImageButton extends android.view.View {public ImageButton(android.content.Context c){}public int image;public void setImageResource(int id){image=id;} }''',
'android/animation/Animator.java':'''package android.animation;public class Animator {}''',
'android/animation/AnimatorListenerAdapter.java':'''package android.animation;public class AnimatorListenerAdapter {public void onAnimationCancel(Animator a){}public void onAnimationEnd(Animator a){} }''',
'android/animation/ValueAnimator.java':'''package android.animation;import java.util.*;public class ValueAnimator extends Animator {public interface AnimatorUpdateListener{void onAnimationUpdate(ValueAnimator a);}public static boolean enabled=true;public static ValueAnimator last;public float[] values;public long duration;public boolean cancelled;private List<AnimatorListenerAdapter> listeners=new ArrayList<>();public static boolean areAnimatorsEnabled(){return enabled;}public static ValueAnimator ofFloat(float... v){ValueAnimator a=new ValueAnimator();a.values=v;last=a;return a;}public void setDuration(long v){duration=v;}public void setInterpolator(Object i){}public void addUpdateListener(AnimatorUpdateListener l){}public void addListener(AnimatorListenerAdapter l){listeners.add(l);}public Object getAnimatedValue(){return 1f;}public void start(){}public void cancel(){cancelled=true;for(AnimatorListenerAdapter l:listeners)l.onAnimationCancel(this);finish();}public void finish(){for(AnimatorListenerAdapter l:listeners)l.onAnimationEnd(this);} }''',
'com/gt30pro/launcher/R.java':'''package com.gt30pro.launcher;public final class R {public static class drawable {public static int ic_voice_eye_happy=1,ic_voice_eye_sad=2,ic_voice_eye_surprised=3,ic_voice_eye_love=4,ic_voice_eye_angry=5,ic_voice_review_eye=6,ic_voice_eye_confused=7,ic_voice_eye_wonder=8,ic_voice_eye_fear=9,ic_voice_eye_laugh=10,ic_voice_eye_guilt=11;}}''',
'com/gt30pro/launcher/VoiceEyeYawnTest.java':'''package com.gt30pro.launcher;import android.animation.ValueAnimator;import android.content.Context;
public class VoiceEyeYawnTest {static void ok(boolean c,String m){if(!c)throw new AssertionError(m);}public static void main(String[] x){
 VoiceReviewEyeButton eye=new VoiceReviewEyeButton(new Context());eye.setIdleBlinkEnabled(true);ok(eye.task!=null && eye.delay==4000,"normal blink scheduling");
 Runnable normal=eye.task;eye.task=null;normal.run();ValueAnimator old=ValueAnimator.last;eye.pauseForYawn();ok(old.cancelled && eye.task==null,"yawn suspends normal blinking");
 eye.blinkAfterYawn();ValueAnimator a=ValueAnimator.last;ok(a.duration==720 && a.values.length==7,"three blink duration/keyframes");for(int i=0;i<7;i++)ok(a.values[i]==(i%2==0?1f:.12f),"blink "+i);a.finish();ok(eye.task!=null && eye.delay==4000,"normal blink resumes");
 eye.pauseForYawn();eye.blinkAfterYawn();ValueAnimator cancelled=ValueAnimator.last;eye.cancelYawnBlink();ok(cancelled.cancelled && eye.task!=null,"interaction cancels triple");
 eye.pauseForYawn();eye.blinkAfterYawn();ValueAnimator hidden=ValueAnimator.last;eye.setIdleBlinkEnabled(false);ok(hidden.cancelled && eye.task==null,"closing cancels blinking");
 eye.setIdleBlinkEnabled(true);
 eye.setExpression(VoiceExpression.Kind.CONFUSED,false);ok(eye.image==R.drawable.ic_voice_eye_confused,"spiral artwork");
 eye.setExpression(VoiceExpression.Kind.LAUGH,true);ok(eye.image==R.drawable.ic_voice_eye_laugh,"laugh artwork");android.graphics.Canvas canvas=new android.graphics.Canvas();eye.onDraw(canvas);ok(canvas.sx<0,"laughing right eye mirrors left");
 eye.setExpression(VoiceExpression.Kind.GUILT,false);ok(eye.image==R.drawable.ic_voice_eye_guilt,"guilt artwork");eye.onDraw(canvas);ok(canvas.sx>0,"guilt eye not mirrored");
 for(VoiceExpression.Kind kind:new VoiceExpression.Kind[]{VoiceExpression.Kind.CONFUSED,VoiceExpression.Kind.WONDER,VoiceExpression.Kind.FEAR}){
  eye.setExpression(kind,false);ValueAnimator motion=ValueAnimator.last;ok(motion.duration==1200 && motion.values.length==5,"expression animation "+kind);
  eye.setExpression(VoiceExpression.Kind.NEUTRAL,false);ok(motion.cancelled,"expression cancelled on change");
 }
 eye.setExpression(VoiceExpression.Kind.FEAR,false);ValueAnimator motion=ValueAnimator.last;eye.setIdleBlinkEnabled(false);ok(motion.cancelled,"expression cancelled on close");
 ValueAnimator.enabled=false;eye.setIdleBlinkEnabled(true);ValueAnimator before=ValueAnimator.last;eye.setExpression(VoiceExpression.Kind.WONDER,false);ok(ValueAnimator.last==before,"reduced motion expression");eye.pauseForYawn();eye.blinkAfterYawn();ok(eye.task==null,"reduced motion");
 System.out.println("Android eye: normal blink suspension, three synchronized shapes, cancellation and reduced motion OK");}}'''
}
for name,content in files.items():
 p=root/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(content)
PY
mkdir -p "$DIR/stub" "$DIR/classes"
JAVAC=("$JAVA" -Dsun.boot.class.path="$DIR/stub:$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$DIR/stub:$ANDROID")
"${JAVAC[@]}" -d "$DIR/stub" "$DIR/src/java/lang/invoke/LambdaMetafactory.java"
"${JAVAC[@]}" -d "$DIR/classes" $(find "$DIR/src" -name '*.java' ! -path '*/java/lang/invoke/*') app/src/main/java/com/gt30pro/launcher/VoiceExpression.java app/src/main/java/com/gt30pro/launcher/VoiceReviewEyeButton.java
"$JAVA" -cp "$DIR/classes" com.gt30pro.launcher.VoiceEyeYawnTest
