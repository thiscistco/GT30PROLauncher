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
p=Path(sys.argv[1])/'src'
files={
'java/lang/invoke/LambdaMetafactory.java':'''package java.lang.invoke; public final class LambdaMetafactory { public static CallSite metafactory(MethodHandles.Lookup c,String n,MethodType t,MethodType s,MethodHandle h,MethodType i) throws LambdaConversionException {throw new UnsupportedOperationException();} public static CallSite altMetafactory(MethodHandles.Lookup c,String n,MethodType t,Object... a) throws LambdaConversionException {throw new UnsupportedOperationException();} }''',
'android/graphics/drawable/Drawable.java':'''package android.graphics.drawable; public class Drawable {}''',
'android/content/ComponentName.java':'''package android.content; public class ComponentName {private final String pkg,cls;public ComponentName(String p,String c){pkg=p;cls=c;}public String flattenToShortString(){return pkg+"/"+cls;}public static ComponentName unflattenFromString(String s){if(s==null || !s.contains("/"))return null;String[] p=s.split("/",2);return new ComponentName(p[0],p[1]);}public String getPackageName(){return pkg;}}''',
'android/content/Intent.java':'''package android.content; public class Intent {public static final String ACTION_MAIN="main",CATEGORY_LAUNCHER="launcher";public static final int FLAG_ACTIVITY_NEW_TASK=1;public String action,category;public ComponentName component;public Intent(String a){action=a;}public Intent addCategory(String c){category=c;return this;}public Intent setComponent(ComponentName c){component=c;return this;}public Intent addFlags(int f){return this;}}''',
'android/content/ActivityNotFoundException.java':'''package android.content; public class ActivityNotFoundException extends RuntimeException {}''',
'android/content/SharedPreferences.java':'''package android.content; import java.util.*; public class SharedPreferences {public Map<String,Long> counts=new HashMap<>();public long getLong(String key,long d){return counts.getOrDefault(key,d);}public Editor edit(){return new Editor();}public class Editor {public Editor putLong(String k,long v){counts.put(k,v);return this;}public void apply(){}}}''',
'android/content/Context.java':'''package android.content; public class Context {public static final int MODE_PRIVATE=0;public android.content.pm.PackageManager pm;public SharedPreferences prefs=new SharedPreferences();public boolean fail;public Intent last;public android.content.pm.PackageManager getPackageManager(){return pm;}public String getPackageName(){return "self";}public void startActivity(Intent i){if(fail)throw new ActivityNotFoundException();last=i;}public SharedPreferences getSharedPreferences(String n,int m){return prefs;}}''',
'android/content/pm/ActivityInfo.java':'''package android.content.pm; public class ActivityInfo {public String packageName,name;public ActivityInfo(String p,String n){packageName=p;name=n;}}''',
'android/content/pm/ResolveInfo.java':'''package android.content.pm; import android.graphics.drawable.Drawable; public class ResolveInfo {public ActivityInfo activityInfo;public String label;public boolean badIcon;public ResolveInfo(String p,String n,String label,boolean bad){activityInfo=new ActivityInfo(p,n);this.label=label;badIcon=bad;}public CharSequence loadLabel(PackageManager p){return label;}public Drawable loadIcon(PackageManager p){if(badIcon)throw new RuntimeException();return new Drawable();}}''',
'android/content/pm/PackageManager.java':'''package android.content.pm; import android.content.Intent; import android.graphics.drawable.Drawable; import java.util.*; public class PackageManager {public List<ResolveInfo> rows=new ArrayList<>();public Intent query;public List<ResolveInfo> queryIntentActivities(Intent i,int flags){query=i;return rows;}public Drawable getDefaultActivityIcon(){return new Drawable();}}''',
'com/gt30pro/launcher/InstalledAppsCatalogTest.java':'''package com.gt30pro.launcher; import java.util.*;import android.content.*;import android.content.pm.*;public class InstalledAppsCatalogTest {static void ok(boolean b,String s){if(!b)throw new AssertionError(s);}public static void main(String[]args){
 Context c=new Context();c.pm=new PackageManager();c.pm.rows.add(new ResolveInfo("zeta","Main","Zeta",false));c.pm.rows.add(new ResolveInfo("alpha","Start","Alpha",false));c.pm.rows.add(new ResolveInfo("alpha","Start","duplicate",false));c.pm.rows.add(new ResolveInfo("noicon","Main",null,true));c.pm.rows.add(new ResolveInfo("self","Main","Launcher",false));c.pm.rows.add(new ResolveInfo(null,"Main","broken",false));
 List<AppInfo> apps=InstalledApps.load(c);ok(c.pm.query.action.equals(Intent.ACTION_MAIN)&&c.pm.query.category.equals(Intent.CATEGORY_LAUNCHER),"launcher query");ok(apps.size()==3,"current profile, duplicate and self");ok(apps.get(0).label.equals("Alpha"),"sorted");ok(apps.get(1).label.equals("noicon") && apps.get(1).icon!=null,"fallback");
 ok(!InstalledApps.launch(c,"invalid") && !InstalledApps.launch(c,"self/Main"),"invalid/self");c.fail=true;ok(!InstalledApps.launch(c,"alpha/Start") && c.prefs.getLong("alpha",0)==0,"failed launch");c.fail=false;ok(InstalledApps.launch(c,"alpha/Start") && c.last.component.getPackageName().equals("alpha") && c.prefs.getLong("alpha",0)==1,"launch and count");System.out.println("Launcher query, sort, duplicate handling, icon fallback and explicit launch OK");}}'''
}
for n,s in files.items():f=p/n;f.parent.mkdir(parents=True,exist_ok=True);f.write_text(s)
PY
mkdir "$DIR/out" "$DIR/stub"
JAVAC=("$JAVA" -Dsun.boot.class.path="$DIR/stub:$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$DIR/stub:$ANDROID")
"${JAVAC[@]}" -d "$DIR/stub" "$DIR/src/java/lang/invoke/LambdaMetafactory.java"
find "$DIR/src" -name '*.java' ! -path '*/java/lang/invoke/*' > "$DIR/sources"
printf '%s\n' app/src/main/java/com/gt30pro/launcher/InstalledApps.java app/src/main/java/com/gt30pro/launcher/AppInfo.java >> "$DIR/sources"
"${JAVAC[@]}" -d "$DIR/out" @"$DIR/sources"
"$JAVA" -cp "$DIR/out" com.gt30pro.launcher.InstalledAppsCatalogTest
