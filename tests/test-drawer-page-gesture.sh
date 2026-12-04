#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
TC="${TOOLCHAIN:-$HOME/toolchain}"; JAVA="${JAVA_HOME:-$TC/venv/lib/python3.11/site-packages/jdk4py/java-runtime}/bin/java"; ANDROID="${ANDROID_JAR:-$TC/android-platforms/android-35/android.jar}"; TOOLS="${TOOLSJAR:-$TC/npm/dataslope-tools-jar-1.0.0/tools.jar}"
D=$(mktemp -d);trap 'rm -rf "$D"' EXIT
python3 - "$D" <<'PY'
from pathlib import Path
import sys
r=Path(sys.argv[1])/'src'
f={
'android/R.java':'package android;public class R {public static class id {public static int content=1;}}',
'android/util/DisplayMetrics.java':'package android.util;public class DisplayMetrics {public float density=1;}',
'android/content/res/Resources.java':'package android.content.res;public class Resources {public android.util.DisplayMetrics getDisplayMetrics(){return new android.util.DisplayMetrics();}}',
'android/view/ViewConfiguration.java':'package android.view;public class ViewConfiguration {public static int getLongPressTimeout(){return 500;}}',
'android/view/View.java':'''package android.view;public class View {public boolean shared;public View findViewWithTag(String s){if("shared_page_surface".equals(s)){View v=new View();v.shared=true;return v;}return null;}public boolean isShown(){return true;}public void getLocationOnScreen(int[] p){p[0]=p[1]=0;}public int getWidth(){return 400;}public int getHeight(){return 800;}}''',
'android/view/MotionEvent.java':'''package android.view;public class MotionEvent {public static final int ACTION_DOWN=0,ACTION_UP=1,ACTION_MOVE=2,ACTION_CANCEL=3,ACTION_POINTER_DOWN=5;int action;float x,y;long time;public MotionEvent(int a,float x,float y,long t){action=a;this.x=x;this.y=y;time=t;}public int getActionMasked(){return action;}public float getX(){return x;}public float getY(){return y;}public float getX(int i){return x;}public float getY(int i){return y;}public float getRawX(){return x;}public float getRawY(){return y;}public int getPointerId(int i){return 1;}public int findPointerIndex(int p){return 0;}public long getEventTime(){return time;}public static MotionEvent obtain(MotionEvent e){return new MotionEvent(e.action,e.x,e.y,e.time);}public void setAction(int a){action=a;}public void recycle(){}}''',
'com/gt30pro/launcher/SwipeBackActivity.java':'''package com.gt30pro.launcher;public class SwipeBackActivity {public int cancelled;public android.view.View findViewById(int x){return new android.view.View();}public android.content.res.Resources getResources(){return new android.content.res.Resources();}public boolean dispatchTouchEvent(android.view.MotionEvent e){if(e.getActionMasked()==3)cancelled++;return true;}}''',
'com/gt30pro/launcher/SuperAppActivity.java':'package com.gt30pro.launcher;public class SuperAppActivity extends PageSwipeActivity {protected void switchPageBySwipe(){} protected boolean isDrawerPage(){return false;}}',
'com/gt30pro/launcher/SharedAppearance.java':'package com.gt30pro.launcher;public class SharedAppearance {public static float iconScale(Object a){return 1;}}',
'com/gt30pro/launcher/PageSwitchGeometry.java':'package com.gt30pro.launcher;public class PageSwitchGeometry {public static boolean contains(float x,float y,int w,int h,float d,float s){return false;}public static boolean completes(float x,float y,boolean a,float d){return false;}}',
'com/gt30pro/launcher/GestureTest.java':'''package com.gt30pro.launcher;import android.view.MotionEvent;public class GestureTest extends PageSwipeActivity {
 boolean drawer=true;int page=0,superCount=0;protected boolean isDrawerPage(){return drawer;}protected void switchPageBySwipe(){drawer=!drawer;}protected void onPageBodySwipe(boolean left){if(!drawer){if(left)drawer=true;}else if(left){page=(page+1)%3;}else if(page>0)page--;else {drawer=false;superCount++;}}
 void e(int a,float x,float y,long t){dispatchTouchEvent(new MotionEvent(a,x,y,t));}void swipe(float x,float y){e(0,200,300,0);e(2,x,y,100);e(1,x,y,120);}static void ok(boolean b,String s){if(!b)throw new AssertionError(s);}
 public static void main(String[] args){GestureTest g=new GestureTest();g.swipe(100,300);ok(g.page==1&&g.cancelled==1,"left page 2, child cancelled");g.swipe(100,300);ok(g.page==2,"left page 3");g.swipe(100,300);ok(g.page==0,"left last to first");g.swipe(100,300);g.swipe(100,300);g.swipe(300,300);ok(g.page==1,"right previous");g.swipe(300,300);ok(g.page==0,"right first");g.swipe(300,300);ok(!g.drawer&&g.superCount==1,"right super");g.swipe(100,300);ok(g.drawer,"super left drawer");g.swipe(180,300);ok(g.page==0,"short gesture");g.swipe(100,450);ok(g.page==0,"vertical gesture");g.e(0,200,300,0);g.e(5,200,300,20);g.e(2,100,300,50);g.e(1,100,300,80);ok(g.page==0,"multi-touch");g.e(0,200,300,0);g.e(2,100,300,600);g.e(1,100,300,620);ok(g.page==0,"long press preserved");System.out.println("Native page-body gesture direction, bounds, cancellation, long press and multi-touch OK");}}
'''}
for name,content in f.items():p=r/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(content)
PY
mkdir "$D/classes"
"$JAVA" -Dsun.boot.class.path="$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$ANDROID" -d "$D/classes" $(find "$D/src" -name '*.java') app/src/main/java/com/gt30pro/launcher/PageSwipeActivity.java
"$JAVA" -cp "$D/classes" com.gt30pro.launcher.GestureTest
