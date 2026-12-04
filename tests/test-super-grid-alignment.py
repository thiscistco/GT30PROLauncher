from pathlib import Path
import tempfile,subprocess,os,shutil
root=Path(__file__).resolve().parents[1]
java=root/'app/src/main/java/com/gt30pro/launcher'
source='''package com.gt30pro.launcher;
public class GridTest {
 public static void main(String[] args) {
  for(float density : new float[]{.75f,1f,1.5f,2f,3f,4f}) for(int width=6;width<=2500;width++) {
   int target=Math.round(48*density); SuperGridGeometry g=new SuperGridGeometry(width,target,density);
   float head=ClockShadowGeometry.inset(density,target,target), inset=ClockShadowGeometry.inset(density,g.plate,g.plate);
   for(int i=0;i<6;i++) {
    if(g.left[i]<g.start[i] || g.left[i]+g.plate>g.start[i]+g.width[i]) throw new AssertionError("plate outside touch cell: "+width+" "+density+" "+i);
    if(i>0 && g.left[i]<g.left[i-1]+g.plate) throw new AssertionError("overlap");
    if(i>1 && Math.abs((g.left[i]-g.left[i-1])-(g.left[1]-g.left[0]))>1) throw new AssertionError("unequal gaps");
   }
   if(width>=6*target && (Math.abs(g.left[0]+inset-head)>1 || Math.abs(g.left[5]+g.plate-inset-(width-head))>1)) throw new AssertionError("header edges");
   if(g.start[0]!=0 || g.start[5]+g.width[5]!=width) throw new AssertionError("coverage");
  }
 }
}'''
with tempfile.TemporaryDirectory() as d:
 p=Path(d)/'GridTest.java';p.write_text(source)
 tc=Path(os.environ.get('TOOLCHAIN',Path.home()/'toolchain'))
 runtime=Path(os.environ.get('JAVA_HOME',tc/'venv/lib/python3.11/site-packages/jdk4py/java-runtime'))/'bin/java'
 tools=Path(os.environ.get('TOOLSJAR',tc/'npm/dataslope-tools-jar-1.0.0/tools.jar'))
 if shutil.which('javac'): compiler=['javac']; runtime=shutil.which('java')
 else: compiler=[str(runtime),'-Dsun.boot.class.path='+str(tc/'android-platforms/android-35/android.jar'),'-cp',str(tools),'com.sun.tools.javac.Main','-bootclasspath',str(tc/'android-platforms/android-35/android.jar')]
 subprocess.run(compiler+['-d',d,str(java/'ClockShadowGeometry.java'),str(java/'SuperGridGeometry.java'),str(p)],check=True)
 subprocess.run([str(runtime),'-cp',d,'com.gt30pro.launcher.GridTest'],check=True)
print('Native six-column geometry: two header edges, gap distribution, hit bounds and narrow fallback across widths/densities OK')
