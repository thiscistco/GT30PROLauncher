#!/usr/bin/env bash
# Records drawing calls, not a substitute for Android device rendering.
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
r=Path(sys.argv[1])/'src'
files={
'android/graphics/Rect.java':'''package android.graphics; public class Rect {public int left,top,right,bottom;public Rect(int l,int t,int r,int b){left=l;top=t;right=r;bottom=b;}public int width(){return right-left;}public int height(){return bottom-top;}}''',
'android/graphics/RectF.java':'''package android.graphics; public class RectF {public RectF(Rect r){}}''',
'android/graphics/ColorFilter.java':'''package android.graphics; public class ColorFilter {}''',
'android/graphics/PixelFormat.java':'''package android.graphics; public class PixelFormat {public static final int TRANSLUCENT=-3;}''',
'android/graphics/Paint.java':'''package android.graphics; public class Paint {public static final int ANTI_ALIAS_FLAG=1; public float blur,dx,dy; public int shadow,color;public Paint(int f){} public void setColor(int c){color=c;}public void setColorFilter(ColorFilter f){}public void setShadowLayer(float b,float x,float y,int c){blur=b;dx=x;dy=y;shadow=c;}public void clearShadowLayer(){blur=dx=dy=0;}}''',
'android/graphics/Canvas.java':'''package android.graphics; import java.util.*; public class Canvas {public static class Draw {public float x,y,r,blur,dx,dy;public int color,shadow;Draw(float a,float b,float c,Paint p){x=a;y=b;r=c;blur=p.blur;dx=p.dx;dy=p.dy;color=p.color;shadow=p.shadow;}} public List<Draw> draws=new ArrayList<>();public int layerAlpha=-1;public int save(){return 1;}public int saveLayerAlpha(RectF r,int a){layerAlpha=a;return 1;}public void restoreToCount(int i){}public void drawCircle(float x,float y,float r,Paint p){draws.add(new Draw(x,y,r,p));}}''',
'android/graphics/drawable/Drawable.java':'''package android.graphics.drawable; import android.graphics.*; public abstract class Drawable {private Rect bounds=new Rect(0,0,0,0);public Rect getBounds(){return bounds;}public void setBounds(int l,int t,int r,int b){bounds=new Rect(l,t,r,b);}public void invalidateSelf(){}public abstract void draw(Canvas c);public abstract void setAlpha(int a);public abstract void setColorFilter(ColorFilter f);public abstract int getOpacity();}''',
'com/gt30pro/launcher/VoiceRaisedDrawableTest.java':'''package com.gt30pro.launcher;import android.graphics.*;public final class VoiceRaisedDrawableTest {public static void main(String[] args) {for(float d:new float[]{.75f,1f,2f,3f})for(float s:new float[]{.8f,1f,1.1f})for(boolean dark:new boolean[]{false,true}) {int size=Math.round(76*d*s);VoiceRaisedDrawable v=new VoiceRaisedDrawable(d,0xffe5e5e5,dark);v.setBounds(0,0,size,size);Canvas c=new Canvas();v.draw(c);if(c.draws.size()!=3)throw new AssertionError("three passes");Canvas.Draw light=c.draws.get(0),shade=c.draws.get(1),plate=c.draws.get(2);if(light.dx>=0 || shade.dx<=0 || light.blur<3*d || shade.blur<3*d || plate.blur!=0)throw new AssertionError("raised shadows");if(Math.abs(plate.x-size/2f)>.01 || Math.abs(plate.y-size/2f)>.01 || plate.r>=size/2f || plate.r<=0)throw new AssertionError("circle inside bounds");if((shade.shadow>>>24)<160 || (light.shadow>>>24)<160)throw new AssertionError("contrast");v.setAlpha(80);Canvas a=new Canvas();v.draw(a);if(a.layerAlpha!=80)throw new AssertionError("alpha");}System.out.println("Bounded raised voice plate: centered, shadow contrast, scale, themes, alpha OK");}}'''
}
for name,content in files.items():
 p=r/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(content)
PY
mkdir -p "$DIR/classes"
"$JAVA" -Dsun.boot.class.path="$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$ANDROID" -d "$DIR/classes" $(find "$DIR/src" -name '*.java') app/src/main/java/com/gt30pro/launcher/VoiceRaisedDrawable.java
"$JAVA" -cp "$DIR/classes" com.gt30pro.launcher.VoiceRaisedDrawableTest
