#!/usr/bin/env bash
# Geometry/state smoke test with Canvas stubs; device rendering still required.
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
'android/graphics/Rect.java':'''package android.graphics; public class Rect {public int left,top,right,bottom;public Rect(int l,int t,int r,int b){left=l;top=t;right=r;bottom=b;}}''',
'android/graphics/RectF.java':'''package android.graphics; public class RectF {public float left,top,right,bottom;public RectF(float l,float t,float r,float b){left=l;top=t;right=r;bottom=b;}public RectF(Rect r){this(r.left,r.top,r.right,r.bottom);}public RectF(RectF r){this(r.left,r.top,r.right,r.bottom);}public float width(){return right-left;}public float height(){return bottom-top;}public float centerX(){return (left+right)/2;}public float centerY(){return (top+bottom)/2;}public void inset(float x,float y){left+=x;right-=x;top+=y;bottom-=y;}}''',
'android/graphics/Color.java':'''package android.graphics;public class Color {public static final int BLACK=0xff000000,WHITE=0xffffffff;public static int red(int c){return c>>16&255;}public static int green(int c){return c>>8&255;}public static int blue(int c){return c&255;}public static int rgb(int r,int g,int b){return 0xff000000|r<<16|g<<8|b;}}''',
'android/graphics/ColorFilter.java':'''package android.graphics; public class ColorFilter {}''',
'android/graphics/PixelFormat.java':'''package android.graphics; public class PixelFormat {public static final int TRANSLUCENT=-3;}''',
'android/graphics/Shader.java':'''package android.graphics;public class Shader {public enum TileMode {CLAMP}}''',
'android/graphics/LinearGradient.java':'''package android.graphics;public class LinearGradient extends Shader {public LinearGradient(float x,float y,float x2,float y2,int a,int b,Shader.TileMode t){}}''',
'android/graphics/Path.java':'''package android.graphics;public class Path {public enum Direction{CW}public enum FillType{EVEN_ODD}public void setFillType(FillType f){}public RectF bounds;public void addRoundRect(RectF r,float x,float y,Direction d){bounds=new RectF(r);}public void addRoundRect(RectF r,float[] radii,Direction d){bounds=new RectF(r);}public void moveTo(float x,float y){}public void lineTo(float x,float y){}public void cubicTo(float a,float b,float c,float d,float e,float f){}public void close(){}public void addRect(RectF r,Direction d){}}''',
'android/graphics/Paint.java':'''package android.graphics; public class Paint {public static final int ANTI_ALIAS_FLAG=1;public enum Style{STROKE}public void setStyle(Style s){}public void setStrokeWidth(float w){}public Paint(int f){}public void setColor(int c){}public void setColorFilter(ColorFilter f){}public void setShader(Shader s){}public void setShadowLayer(float b,float x,float y,int c){}public void clearShadowLayer(){}}''',
'android/graphics/Canvas.java':'''package android.graphics; public class Canvas {public RectF track;public float x,y,r;public int circles,clips,layerAlpha=-1;public int save(){return 1;}public int saveLayerAlpha(RectF r,int a){layerAlpha=a;return 1;}public void restoreToCount(int i){}public void clipPath(Path p){clips++;}public void drawPath(Path path,Paint p){if(path.bounds!=null&&track==null)track=new RectF(path.bounds);}public void drawRoundRect(RectF r,float x,float y,Paint p){track=new RectF(r);}public void drawCircle(float x,float y,float r,Paint p){this.x=x;this.y=y;this.r=r;circles++;}}''',
'android/graphics/drawable/Drawable.java':'''package android.graphics.drawable;import android.graphics.*;public abstract class Drawable {private Rect b=new Rect(0,0,0,0);public Rect getBounds(){return b;}public void setBounds(int l,int t,int r,int b){this.b=new Rect(l,t,r,b);}public void invalidateSelf(){}public abstract void draw(Canvas c);public abstract void setAlpha(int a);public abstract void setColorFilter(ColorFilter f);public abstract int getOpacity();}''',
'com/gt30pro/launcher/VoiceToggleDrawableTest.java':'''package com.gt30pro.launcher;import android.graphics.*;public final class VoiceToggleDrawableTest {public static void main(String[] args){for(float d:new float[]{.75f,1,2,3})for(float scale:new float[]{56f/76f,.8f,1,1.1f})for(boolean dark:new boolean[]{false,true})for(boolean pressed:new boolean[]{false,true}){int side=Math.round(76*d*scale);VoiceToggleDrawable v=new VoiceToggleDrawable(d,0xffe5e5e5,dark,pressed);v.setBounds(0,0,side,side);Canvas c=new Canvas();v.draw(c);if(c.track==null || Math.abs(c.track.width()-c.track.height())>.01 || c.track.left<0 || c.track.right>side || c.track.top<0 || c.track.bottom>side || c.clips!=1)throw new AssertionError("round frame bounds");if(c.circles!=3 || Math.abs(c.x-side/2f)>.01 || Math.abs(c.y-side/2f)>.01 || c.r>=c.track.height()/2 || c.track.height()/2-c.r>5*d)throw new AssertionError("centered knob");v.setAlpha(80);Canvas a=new Canvas();v.draw(a);if(a.layerAlpha!=80)throw new AssertionError("alpha");}System.out.println("Round frame/knob bounds, centered geometry, themes, press and alpha OK");}}'''
}
for name,content in files.items():
 p=root/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(content)
PY
mkdir -p "$DIR/classes"
"$JAVA" -Dsun.boot.class.path="$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$ANDROID" -d "$DIR/classes" $(find "$DIR/src" -name '*.java') app/src/main/java/com/gt30pro/launcher/VoiceInputWave.java app/src/main/java/com/gt30pro/launcher/VoiceToggleDrawable.java
"$JAVA" -cp "$DIR/classes" com.gt30pro.launcher.VoiceToggleDrawableTest
