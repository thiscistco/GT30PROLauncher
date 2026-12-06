#!/usr/bin/env bash
# Validates app-icon plate draw passes, direction, contrast and geometry.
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
'android/graphics/Rect.java':'''package android.graphics; public class Rect { public int left,top,right,bottom;public Rect(int l,int t,int r,int b){left=l;top=t;right=r;bottom=b;}public int width(){return right-left;}public int height(){return bottom-top;} }''',
'android/graphics/RectF.java':'''package android.graphics; public class RectF { public float left,top,right,bottom;public RectF(Rect r){this(r.left,r.top,r.right,r.bottom);}public RectF(float l,float t,float r,float b){left=l;top=t;right=r;bottom=b;}public float width(){return right-left;}public float height(){return bottom-top;}public void inset(float x,float y){left+=x;top+=y;right-=x;bottom-=y;}public float centerX(){return (left+right)/2;}public float centerY(){return (top+bottom)/2;} }''',
'android/graphics/Color.java':'''package android.graphics; public class Color {public static final int BLACK=0xff000000,WHITE=0xffffffff;}''',
'android/graphics/ColorFilter.java':'''package android.graphics; public class ColorFilter {}''',
'android/graphics/PixelFormat.java':'''package android.graphics; public class PixelFormat {public static final int TRANSLUCENT=-3;}''',
'android/graphics/Shader.java':'''package android.graphics; public class Shader {public enum TileMode {CLAMP}}''',
'android/graphics/LinearGradient.java':'''package android.graphics; public class LinearGradient extends Shader {public final int[] colors;public LinearGradient(float a,float b,float c,float d,int[] e,float[] f,TileMode g){colors=e;}}''',
'android/graphics/Paint.java':'''package android.graphics; public class Paint {public static final int ANTI_ALIAS_FLAG=1;public float blur,dx,dy;public int shadow,color;public Shader shader;public Paint(int f){}public void setColor(int c){color=c;}public void setColorFilter(ColorFilter f){}public void setShader(Shader s){shader=s;}public void setShadowLayer(float b,float x,float y,int c){blur=b;dx=x;dy=y;shadow=c;}public void clearShadowLayer(){blur=dx=dy=0;shadow=0;} }''',
'android/graphics/Path.java':'''package android.graphics; public class Path {public enum Direction {CW,CCW}public enum FillType {EVEN_ODD}public void setFillType(FillType f){}public void addRect(float a,float b,float c,float d,Direction dir){}public void addRoundRect(RectF r,float x,float y,Direction dir){}}''',
'android/graphics/Canvas.java':'''package android.graphics;import java.util.*;public class Canvas {public static class Draw {public RectF r;public float corner,blur,dx,dy;public int shadow,color;public Shader shader;Draw(RectF a,float c,Paint p){r=a;corner=c;blur=p.blur;dx=p.dx;dy=p.dy;shadow=p.shadow;color=p.color;shader=p.shader;}}public List<Draw> draws=new ArrayList<>(),paths=new ArrayList<>();public int layerAlpha=-1;public boolean hardware,clipped;public int save(){return 1;}public int saveLayerAlpha(RectF r,int a){layerAlpha=a;return 1;}public void restoreToCount(int i){}public boolean isHardwareAccelerated(){return hardware;}public void drawRoundRect(RectF r,float x,float y,Paint p){draws.add(new Draw(r,x,p));}public void drawPath(Path path,Paint p){paths.add(new Draw(null,0,p));}public boolean clipPath(Path p){clipped=true;return true;}}''',
'android/graphics/drawable/Drawable.java':'''package android.graphics.drawable;import android.graphics.*;public abstract class Drawable {private Rect bounds=new Rect(0,0,0,0);public Rect getBounds(){return bounds;}public void setBounds(int l,int t,int r,int b){bounds=new Rect(l,t,r,b);}public void invalidateSelf(){}public abstract void draw(Canvas c);public abstract void setAlpha(int a);public abstract void setColorFilter(ColorFilter f);public abstract int getOpacity();}''',
'com/gt30pro/launcher/AppIconPlateDrawableTest.java':'''package com.gt30pro.launcher;import android.graphics.*;public final class AppIconPlateDrawableTest {
static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
static void full(Canvas.Draw d,float w,float h){check(d.r.left==0&&d.r.top==0&&d.r.right==w&&d.r.bottom==h,"full approved plate bounds");}
public static void main(String[] args){
 check(AppIconPlateDrawable.raisedLight(false)==0xB3FFFFFF&&AppIconPlateDrawable.raisedShadow(false)==0x40000000,"light settings-button shadow");
 check(AppIconPlateDrawable.raisedLight(true)==0x35FFFFFF&&AppIconPlateDrawable.raisedShadow(true)==0xB3000000,"dark settings-button shadow");
 for(float d:new float[]{.75f,1f,2f,3f})for(boolean dark:new boolean[]{false,true}){
  float size=Math.round(10f*96f/25.4f*d);AppIconPlateDrawable v=new AppIconPlateDrawable(d,dark?0xff30353c:0xffe9eaec,dark,false);v.setBounds(0,0,Math.round(size),Math.round(size));
  Canvas c=new Canvas();c.hardware=true;v.draw(c);check(c.draws.size()==3,"three raised passes");Canvas.Draw light=c.draws.get(0),shade=c.draws.get(1),plate=c.draws.get(2);
  full(light,Math.round(size),Math.round(size));full(shade,Math.round(size),Math.round(size));full(plate,Math.round(size),Math.round(size));
  check(light.dx<0&&light.dy<0&&light.shadow==AppIconPlateDrawable.raisedLight(dark),"upper-left light in both themes");
  check(shade.dx>0&&shade.dy>0&&shade.shadow==AppIconPlateDrawable.raisedShadow(dark),"lower-right shadow in both themes");
  check(light.blur>=3*d&&shade.blur>=3*d&&plate.blur==0,"visible but bounded shadows");check(plate.shader!=null,"raised neutral gradient");
  Canvas soft=new Canvas();soft.hardware=false;v.draw(soft);check(soft.draws.size()==3,"software fallback renders");Canvas.Draw softPlate=soft.draws.get(2);
  check(softPlate.r.left>0&&softPlate.r.top>0&&softPlate.r.right<Math.round(size)&&softPlate.r.bottom<Math.round(size),"software shadows stay inside bounds");
  AppIconPlateDrawable down=new AppIconPlateDrawable(d,dark?0xff30353c:0xffe9eaec,dark,true);down.setBounds(0,0,Math.round(size),Math.round(size));Canvas r=new Canvas();r.hardware=true;down.draw(r);
  check(r.clipped&&r.paths.size()==2&&r.draws.size()==1,"recessed uses clipped inner shadows");full(r.draws.get(0),Math.round(size),Math.round(size));
  check(r.paths.get(0).dx>0&&r.paths.get(0).dy>0&&r.paths.get(0).shadow==RefinedSurfaceStyle.insetShadow(dark),"pressed shadow direction");
  check(r.paths.get(1).dx<0&&r.paths.get(1).dy<0&&r.paths.get(1).shadow==RefinedSurfaceStyle.insetLight(dark),"pressed light direction");
  v.setAlpha(80);Canvas a=new Canvas();a.hardware=true;v.draw(a);check(a.layerAlpha==80,"alpha preserved");
 }
 System.out.println("App icon plates: full-bleed hardware squircle, visible settings-strength shadows, stable direction, software fallback and pressed geometry OK");
}}'''
}
for name,content in files.items():
 p=r/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(content)
PY
mkdir -p "$DIR/classes"
"$JAVA" -Dsun.boot.class.path="$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$ANDROID" -d "$DIR/classes" $(find "$DIR/src" -name '*.java') \
 app/src/main/java/com/gt30pro/launcher/AppIconPlateDrawable.java \
 app/src/main/java/com/gt30pro/launcher/SoftCornerGeometry.java \
 app/src/main/java/com/gt30pro/launcher/RefinedSurfaceStyle.java \
 app/src/main/java/com/gt30pro/launcher/SharedThemeTokens.java
"$JAVA" -cp "$DIR/classes" com.gt30pro.launcher.AppIconPlateDrawableTest