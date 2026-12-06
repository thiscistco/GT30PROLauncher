#!/usr/bin/env python3
"""Exercise Android preference normalization and the actual offline CSS stream with fake Android APIs."""
from pathlib import Path
import os, shutil, subprocess, tempfile
root=Path(__file__).resolve().parents[1]
source=root/'app/src/main/java/com/gt30pro/launcher'
with tempfile.TemporaryDirectory() as temp:
    d=Path(temp)
    files={
      'android/content/SharedPreferences.java':'''package android.content; public interface SharedPreferences { String getString(String k, String d); int getInt(String k, int d); Editor edit(); interface Editor { Editor putInt(String k, int v); Editor putString(String k, String v); void apply(); } }''',
      'android/content/Context.java':'''package android.content; import android.content.res.AssetManager; import android.content.res.Resources; public abstract class Context { public static final int MODE_PRIVATE=0; public abstract SharedPreferences getSharedPreferences(String n,int m); public abstract AssetManager getAssets(); public abstract Resources getResources(); }''',
      'android/content/res/Resources.java':'''package android.content.res; import android.util.DisplayMetrics; public class Resources { private final DisplayMetrics metrics=new DisplayMetrics(); public DisplayMetrics getDisplayMetrics(){return metrics;} }''',
      'android/util/DisplayMetrics.java':'''package android.util; public class DisplayMetrics { public float density=2f; public float xdpi=320f; }''',
      'android/util/TypedValue.java':'''package android.util; public class TypedValue { public static final int COMPLEX_UNIT_MM=5; public static float applyDimension(int unit,float value,DisplayMetrics metrics){return value*metrics.xdpi/25.4f;} }''',
      'android/content/res/AssetManager.java':'''package android.content.res; import java.io.*; public class AssetManager { public InputStream open(String name) throws IOException { return new ByteArrayInputStream(("asset:"+name+"\\n").getBytes("UTF-8")); } }''',
      'com/gt30pro/launcher/AppearanceTest.java':'''package com.gt30pro.launcher;
import android.content.*; import android.content.res.*; import java.io.*; import java.util.*;
public class AppearanceTest extends Context {
  Map<String,String> values=new HashMap<>(); Map<String,Integer> ints=new HashMap<>();
  public SharedPreferences getSharedPreferences(String name,int mode) { if(!name.equals("shared_appearance")) throw new AssertionError(); return new SharedPreferences() { public String getString(String key,String def) { return values.containsKey(key)?values.get(key):def; } public int getInt(String key,int def) { return ints.containsKey(key)?ints.get(key):def; } public Editor edit() { return new Editor() { public Editor putInt(String key,int value) { ints.put(key,value); return this; } public Editor putString(String key,String value) { values.put(key,value); return this; } public void apply() {} }; } }; }
  public AssetManager getAssets(){return new AssetManager();}
  public Resources getResources(){return new Resources();}
  static String read(InputStream in) throws Exception {ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[128];int n;while((n=in.read(buf))!=-1)b.write(buf,0,n);in.close();return new String(b.toByteArray(),"UTF-8");}
  public static void main(String[] args) throws Exception {
    AppearanceTest a=new AppearanceTest(); String[] options={"small","medium","large","invalid"};
    float[] scales={.8f,1f,1.1f,1f};
    if(!SharedAppearance.choice(a,SharedAppearance.ICON).equals("medium"))throw new AssertionError();
    for(int i=0;i<options.length;i++) for(int j=0;j<options.length;j++) {
      a.values.put(SharedAppearance.BUTTON,options[i]);a.values.put(SharedAppearance.FONT,options[j]);
      if(SharedAppearance.iconScale(a)!=scales[i] || SharedAppearance.fontScale(a)!=scales[i])throw new AssertionError();
      String css=read(SharedDockStyles.open(a,"/super-app.css"));
      if(!css.contains("asset:super-app/super-app.css") || !css.contains("asset:super-app/super-app-android.css") || !css.contains("--icon-scale:"+scales[i]+"; --font-scale:"+scales[i]+";") || css.contains("--search-side-margin"))throw new AssertionError(css);
      String html=read(SharedDockStyles.open(a,"/super-app.html")); if(!html.equals("asset:super-app/super-app.html\\n"))throw new AssertionError(html);
    }
    a.values.remove(SharedAppearance.BUTTON); a.values.put(SharedAppearance.ICON,"small");
    if(SharedAppearance.iconScale(a)!=.8f || SharedAppearance.fontScale(a)!=.8f) throw new AssertionError("migration");
    if(SharedAppearance.gridColumns(a)!=6 || SharedAppearance.gridRows(a)!=9) throw new AssertionError("grid defaults");
    SharedAppearance.setGridColumns(a,99); SharedAppearance.setGridRows(a,3);
    if(SharedAppearance.gridColumns(a)!=8 || SharedAppearance.gridRows(a)!=7) throw new AssertionError("grid clamp high/low");
    SharedAppearance.setGridColumns(a,4); SharedAppearance.setGridRows(a,13);
    if(SharedAppearance.gridColumns(a)!=5 || SharedAppearance.gridRows(a)!=12) throw new AssertionError("grid clamp low/high");
    SharedAppearance.setGridColumns(a,7); SharedAppearance.setGridRows(a,10);
    if(SharedAppearance.gridColumns(a)!=7 || SharedAppearance.gridRows(a)!=10) throw new AssertionError("grid rounded values");
  }
}'''
    }
    for path,content in files.items():
        f=d/path; f.parent.mkdir(parents=True,exist_ok=True); f.write_text(content)
    javac=shutil.which('javac'); java=shutil.which('java')
    if javac:
        command=[javac]
    else:
        tc=Path(os.environ.get('TOOLCHAIN',str(Path.home()/'toolchain')))
        java=str(tc/'venv/lib/python3.11/site-packages/jdk4py/java-runtime/bin/java')
        android_jar=str(tc/'android-platforms/android-35/android.jar')
        command=[java,'-Dsun.boot.class.path='+android_jar,'-cp',str(tc/'npm/dataslope-tools-jar-1.0.0/tools.jar'),'com.sun.tools.javac.Main','-bootclasspath',android_jar]
    subprocess.run(command+['-source','8','-target','8','-d',str(d)]+[str(d/p) for p in files]+[str(source/'SharedAppearance.java'),str(source/'SharedDockStyles.java'),str(source/'SharedSearchGeometry.java'),str(source/'PageSwitchGeometry.java'),str(source/'GridGeometry.java')],check=True)
    subprocess.run([java,'-cp',str(d),'com.gt30pro.launcher.AppearanceTest'],check=True)
settings=(source/'LauncherSettingsActivity.java').read_text()
assert 'sizeChoices("Ukuran tombol",SharedAppearance.BUTTON)' in settings and 'sizeChoices("Ukuran ikon"' not in settings and 'sizeChoices("Ukuran font"' not in settings
settings=(source/'LauncherSettingsActivity.java').read_text()
assert 'numberChoices("Kolom grid",GridGeometry.COLUMNS_MIN,GridGeometry.COLUMNS_MAX,GridGeometry.COLUMNS_DEFAULT' in settings
assert 'numberChoices("Baris grid",GridGeometry.ROWS_MIN,GridGeometry.ROWS_MAX,GridGeometry.ROWS_DEFAULT' in settings
assert 'SharedAppearance.setGridColumns' in settings and 'SharedAppearance.setGridRows' in settings
for page in ('SuperAppActivity','AppDrawerActivity'):
    activity=(source/(page+'.java')).read_text()
    assert 'LOAD_NO_CACHE' in activity and 'SharedAppearance.choice(this,SharedAppearance.ICON)' in activity and 'SharedAppearance.choice(this,SharedAppearance.FONT)' in activity and 'recreate(); return;' in activity
print('Android unified appearance choices, migration, invalid fallback, CSS stream and refresh wiring OK')
