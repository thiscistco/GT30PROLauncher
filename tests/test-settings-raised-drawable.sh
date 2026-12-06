#!/usr/bin/env bash
# Validates drawing commands and geometry, not Android device rendering.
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
'android/graphics/RectF.java':'''package android.graphics; public class RectF { public float left,top,right,bottom;public RectF(Rect r){this(r.left,r.top,r.right,r.bottom);}public RectF(float l,float t,float r,float b){left=l;top=t;right=r;bottom=b;}public float width(){return right-left;}public float height(){return bottom-top;} }''',
'android/graphics/ColorFilter.java':'''package android.graphics; public class ColorFilter {}''',
'android/graphics/PixelFormat.java':'''package android.graphics; public class PixelFormat {public static final int TRANSLUCENT=-3;}''',
'android/graphics/Shader.java':'''package android.graphics; public class Shader {public enum TileMode {CLAMP}}''',
'android/graphics/LinearGradient.java':'''package android.graphics; public class LinearGradient extends Shader {public LinearGradient(float a,float b,float c,float d,int[] e,float[] f,TileMode g){} }''',
'android/graphics/Paint.java':'''package android.graphics; public class Paint {public static final int ANTI_ALIAS_FLAG=1;public float blur,dx,dy;public int shadow;public Paint(int f){}public void setColor(int c){}public void setColorFilter(ColorFilter f){}public void setShader(Shader s){}public void setShadowLayer(float b,float x,float y,int c){blur=b;dx=x;dy=y;shadow=c;}public void clearShadowLayer(){blur=dx=dy=0;} }''',
'android/graphics/Canvas.java':'''package android.graphics;import java.util.*;public class Canvas {public static class Draw {public RectF r;public float corner,blur,dx,dy;public int shadow;Draw(RectF a,float c,Paint p){r=a;corner=c;blur=p.blur;dx=p.dx;dy=p.dy;shadow=p.shadow;}}public List<Draw> draws=new ArrayList<>();public int layerAlpha=-1;public int save(){return 1;}public int saveLayerAlpha(RectF r,int a){layerAlpha=a;return 1;}public void restoreToCount(int i){}public void drawRoundRect(RectF r,float x,float y,Paint p){draws.add(new Draw(r,x,p));} }''',
'android/graphics/drawable/Drawable.java':'''package android.graphics.drawable;import android.graphics.*;public abstract class Drawable {private Rect bounds=new Rect(0,0,0,0);public Rect getBounds(){return bounds;}public void setBounds(int l,int t,int r,int b){bounds=new Rect(l,t,r,b);}public void invalidateSelf(){}public abstract void draw(Canvas c);public abstract void setAlpha(int a);public abstract void setColorFilter(ColorFilter f);public abstract int getOpacity();}''',
'com/gt30pro/launcher/RefinedSurfaceStyle.java':'''package com.gt30pro.launcher;public class RefinedSurfaceStyle {static int[] neutralGradient(int c,boolean d){return new int[]{c,c};}}''',
'com/gt30pro/launcher/ClockSurfaceDrawable.java':'''package com.gt30pro.launcher;import android.graphics.*;public class ClockSurfaceDrawable {static RectF last;static float radius;static void drawPlate(Canvas c,RectF a,float r,int color,boolean dark,boolean recessed,float density,boolean outline,ColorFilter filter,boolean refined){if(!recessed)throw new AssertionError();last=a;radius=r;}}''',
'com/gt30pro/launcher/SettingsRaisedDrawableTest.java':'''package com.gt30pro.launcher;import android.graphics.*;public final class SettingsRaisedDrawableTest {public static void main(String[] args){for(float d:new float[]{.75f,1f,2f,3f})for(int w:new int[]{48,280})for(boolean dark:new boolean[]{false,true}){int width=Math.round(w*d),height=Math.round(48*d);SettingsRaisedDrawable v=new SettingsRaisedDrawable(d,0xffe5e5e5,dark,false);v.setBounds(0,0,width,height);Canvas c=new Canvas();v.draw(c);if(c.draws.size()!=3)throw new AssertionError("three passes");Canvas.Draw light=c.draws.get(0),shade=c.draws.get(1),plate=c.draws.get(2);if(light.dx>=0||shade.dx<=0||light.blur<3*d||shade.blur<3*d||plate.blur!=0)throw new AssertionError("raised shadow");if(shade.shadow!=0x40000000&&shade.shadow!=0xB3000000)throw new AssertionError("lower-right shade is the dock settings shadow");
if(light.shadow!=0xB3FFFFFF&&light.shadow!=0x35FFFFFF)throw new AssertionError("upper-left light is the dock settings shadow");if(plate.r.left<=0||plate.r.top<=0||plate.r.right>=width||plate.r.bottom>=height)throw new AssertionError("bounded shadow");SettingsRaisedDrawable recessed=new SettingsRaisedDrawable(d,0xffe5e5e5,dark,true);recessed.setBounds(0,0,width,height);recessed.draw(new Canvas());if(ClockSurfaceDrawable.last.left!=plate.r.left||ClockSurfaceDrawable.last.right!=plate.r.right||ClockSurfaceDrawable.last.top!=plate.r.top||ClockSurfaceDrawable.last.bottom!=plate.r.bottom||ClockSurfaceDrawable.radius!=plate.corner)throw new AssertionError("pressed geometry shifted");v.setAlpha(80);Canvas a=new Canvas();v.draw(a);if(a.layerAlpha!=80)throw new AssertionError("alpha");}System.out.println("Settings raised and recessed surfaces: bounded, contrasting, matching geometry and alpha OK");}}'''
}
for name,content in files.items():
 p=r/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(content)
PY
mkdir -p "$DIR/classes"
"$JAVA" -Dsun.boot.class.path="$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$ANDROID" -d "$DIR/classes" $(find "$DIR/src" -name '*.java') app/src/main/java/com/gt30pro/launcher/SettingsRaisedDrawable.java
"$JAVA" -cp "$DIR/classes" com.gt30pro.launcher.SettingsRaisedDrawableTest
