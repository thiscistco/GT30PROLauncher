#!/usr/bin/env bash
# Drawable call-level checks against recording canvas stubs, not a device rendering test.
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
'android/graphics/Rect.java':'''package android.graphics; public class Rect { public int left,top,right,bottom; public Rect(int l,int t,int r,int b){left=l;top=t;right=r;bottom=b;} }''',
'android/graphics/RectF.java':'''package android.graphics; public class RectF {public float left,top,right,bottom; public RectF(Rect r){left=r.left;top=r.top;right=r.right;bottom=r.bottom;} public RectF(RectF r){left=r.left;top=r.top;right=r.right;bottom=r.bottom;} public float width(){return right-left;} public float height(){return bottom-top;} }''',
'android/graphics/Color.java':'''package android.graphics; public class Color {public static final int BLACK=0xff000000,WHITE=0xffffffff;}''',
'android/graphics/ColorFilter.java':'''package android.graphics; public class ColorFilter {}''',
'android/graphics/PixelFormat.java':'''package android.graphics; public class PixelFormat {public static final int TRANSLUCENT=-3;}''',
'android/graphics/Paint.java':'''package android.graphics; public class Paint {public static final int ANTI_ALIAS_FLAG=1;public int color,shadow; public float blur,dx,dy;public Paint(int f){} public void setColorFilter(ColorFilter f){} public void setColor(int c){color=c;} public void setShadowLayer(float b,float x,float y,int c){blur=b;dx=x;dy=y;shadow=c;} public void clearShadowLayer(){blur=dx=dy=0;} }''',
'android/graphics/Path.java':'''package android.graphics; public class Path {public enum Direction {CW} public enum FillType {EVEN_ODD} public RectF shape;public float[] radii;public FillType fill;public void addRoundRect(RectF r,float[] a,Direction d){shape=new RectF(r);radii=a.clone();} public void addRect(float l,float t,float r,float b,Direction d){} public void setFillType(FillType v){fill=v;} }''',
'android/graphics/Canvas.java':'''package android.graphics; import java.util.*; public class Canvas { public static class Draw {public Path path;public float blur,dx,dy;public int color,shadow;Draw(Path p,Paint x){path=p;blur=x.blur;dx=x.dx;dy=x.dy;color=x.color;shadow=x.shadow;}} public List<Draw> draws=new ArrayList<>();public RectF clip;public Path clippedPath;public int layerAlpha=-1;public int save(){return 1;}public int saveLayerAlpha(RectF r,int a){layerAlpha=a;return 1;}public void restoreToCount(int i){}public boolean clipRect(RectF r){clip=new RectF(r);return true;}public boolean clipPath(Path p){clippedPath=p;return true;}public void drawPath(Path p,Paint x){draws.add(new Draw(p,x));} }''',
'android/graphics/drawable/Drawable.java':'''package android.graphics.drawable; import android.graphics.*; public abstract class Drawable {private Rect bounds=new Rect(0,0,0,0);public Rect getBounds(){return bounds;}public void setBounds(int l,int t,int r,int b){bounds=new Rect(l,t,r,b);}public void invalidateSelf(){}public abstract void draw(Canvas c);public abstract void setAlpha(int a);public abstract void setColorFilter(ColorFilter f);public abstract int getOpacity();}''',
'com/gt30pro/launcher/VoiceInsetSurfaceTest.java':'''package com.gt30pro.launcher;
import android.graphics.*;
public final class VoiceInsetSurfaceTest {
 static void ok(boolean b,String s){if(!b)throw new AssertionError(s);}
 public static void main(String[] args){
  for(boolean right:new boolean[]{false,true})for(boolean dark:new boolean[]{false,true}) {
   VoiceInsetSurfaceDrawable d=new VoiceInsetSurfaceDrawable(2f,0xff123456,dark,right,30f);d.setBounds(0,0,200,240);Canvas c=new Canvas();d.draw(c);
   ok(c.draws.size()==3,"fill + two inner shadows");Canvas.Draw fill=c.draws.get(0),shade=c.draws.get(1),light=c.draws.get(2);
   ok(fill.color==0xff123456 && fill.path==c.clippedPath,"clipped to filled shape");
   ok(c.clip.left==0 && c.clip.right==200 && c.clip.top==0 && c.clip.bottom==240,"clip to field");
   ok(right ? fill.path.shape.left<0 && fill.path.shape.right==200 : fill.path.shape.left==0 && fill.path.shape.right>200,"contact edge extends under panel");
   ok(right ? fill.path.radii[0]==0 && fill.path.radii[2]==30 : fill.path.radii[0]==30 && fill.path.radii[2]==0,"rounded free edge only");
   ok(shade.blur==16 && shade.dx==10 && shade.dy==10 && shade.shadow==RefinedSurfaceStyle.insetShadow(dark),"upper shadow");
   ok(light.blur==16 && light.dx==-10 && light.dy==-10 && light.shadow==RefinedSurfaceStyle.insetLight(dark),"lower highlight");
   VoiceInsetSurfaceDrawable closed=new VoiceInsetSurfaceDrawable(2f,0xff123456,dark,right,30f,true);closed.setBounds(0,0,200,240);Canvas box=new Canvas();closed.draw(box);
   ok(box.draws.get(0).path.shape.left==0 && box.draws.get(0).path.shape.right==200,"enclosing surface closes both edges");
   ok(box.draws.get(0).path.radii[0]==30 && box.draws.get(0).path.radii[2]==30,"enclosing surface rounds both ends");
   d.setAlpha(80);Canvas faded=new Canvas();d.draw(faded);ok(faded.layerAlpha==80,"drawable alpha");
   d.setBounds(0,0,0,240);Canvas empty=new Canvas();d.draw(empty);ok(empty.draws.isEmpty(),"zero width");
  }
  System.out.println("Voice inset drawable: theme, both joined edges, shadows, clipping and alpha OK");
 }
}'''
}
for name,content in files.items():
 p=r/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(content)
PY
mkdir -p "$DIR/classes"
"$JAVA" -Dsun.boot.class.path="$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$ANDROID" -d "$DIR/classes" $(find "$DIR/src" -name '*.java') app/src/main/java/com/gt30pro/launcher/VoiceInsetSurfaceDrawable.java app/src/main/java/com/gt30pro/launcher/RefinedSurfaceStyle.java app/src/main/java/com/gt30pro/launcher/SharedThemeTokens.java
"$JAVA" -cp "$DIR/classes" com.gt30pro.launcher.VoiceInsetSurfaceTest
