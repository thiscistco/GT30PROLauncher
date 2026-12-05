#!/usr/bin/env bash
# Exercise real adapter rendering/filtering against deterministic Android view stubs.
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
'android/graphics/drawable/Drawable.java':'package android.graphics.drawable;public class Drawable {}',
'android/content/res/AssetManager.java':'package android.content.res;public class AssetManager {}',
'android/util/DisplayMetrics.java':'package android.util;public class DisplayMetrics {public float density=2f;public float xdpi=320f;public float ydpi=320f;}',
'android/util/TypedValue.java':'package android.util;public class TypedValue {public static final int COMPLEX_UNIT_MM=5;public static float applyDimension(int unit,float value,DisplayMetrics m){return value*m.xdpi/25.4f;}}',
'android/content/res/Resources.java':'package android.content.res;public class Resources {public android.util.DisplayMetrics getDisplayMetrics(){return new android.util.DisplayMetrics();}}',
'android/content/Context.java':'package android.content;public class Context {public float scale;public Context(float s){scale=s;}public android.content.res.Resources getResources(){return new android.content.res.Resources();}public android.content.res.AssetManager getAssets(){return new android.content.res.AssetManager();}}',
'android/graphics/Typeface.java':'package android.graphics;public class Typeface {public String name;public static Typeface createFromAsset(android.content.res.AssetManager a,String s){Typeface t=new Typeface();t.name=s;return t;}public static Typeface create(Typeface base,int style){return base;}}',
'android/view/ViewGroup.java':'package android.view;public class ViewGroup extends View {public static class LayoutParams {public int width,height;}}',
'android/view/View.java':'''package android.view;import java.util.*;public class View {public static final int VISIBLE=0,GONE=8;public int visibility,padding;public CharSequence description;public ViewGroup.LayoutParams params=new ViewGroup.LayoutParams();public android.graphics.drawable.Drawable background;public Map<Integer,View> children=new HashMap<>();public <T extends View>T findViewById(int i){return (T)children.get(i);}public void setDuplicateParentStateEnabled(boolean b){}public ViewGroup.LayoutParams getLayoutParams(){return params;}public void setLayoutParams(ViewGroup.LayoutParams p){params=p;}public void setPadding(int l,int t,int r,int b){padding=l;}public void setContentDescription(CharSequence d){description=d;}public void setVisibility(int v){visibility=v;}public void setBackground(android.graphics.drawable.Drawable d){background=d;}}''',
'android/view/LayoutInflater.java':'''package android.view;import com.gt30pro.launcher.R;import android.widget.*;public class LayoutInflater {public static LayoutInflater from(android.content.Context c){return new LayoutInflater();}public View inflate(int id,ViewGroup parent,boolean attach){View v=new View();v.children.put(R.id.icon_plate,new View());v.children.put(R.id.icon,new ImageView());v.children.put(R.id.favorite_badge,new ImageView());v.children.put(R.id.label,new TextView());return v;}}''',
'android/widget/BaseAdapter.java':'package android.widget;public abstract class BaseAdapter {public void notifyDataSetChanged(){}public abstract int getCount();public abstract Object getItem(int i);public abstract long getItemId(int i);public abstract android.view.View getView(int i,android.view.View v,android.view.ViewGroup p);}',
'android/widget/ImageView.java':'package android.widget;public class ImageView extends android.view.View {public android.graphics.drawable.Drawable image;public int imageResource;public void setImageResource(int id){imageResource=id;}public void setImageDrawable(android.graphics.drawable.Drawable d){image=d;}public void setColorFilter(int c){}}',
'android/widget/TextView.java':'package android.widget;public class TextView extends android.view.View {public android.graphics.Typeface font;public float size;public CharSequence text;public void setTypeface(android.graphics.Typeface f){font=f;}public void setTextSize(float s){size=s;}public void setTextColor(int c){}public void setText(CharSequence s){text=s;}}',
'com/gt30pro/launcher/R.java':'package com.gt30pro.launcher;public final class R {public static class id {public static int icon_plate=1,icon=2,favorite_badge=3,label=4;}public static class layout {public static int item_app=1;}public static class drawable {public static int ic_shared_favorite=5;}}',
'com/gt30pro/launcher/AppUi.java':'package com.gt30pro.launcher;public class AppUi {public int control=1,canvas=2;public static float radius;public static boolean iconPlate;public AppUi(android.content.Context c){}public static android.graphics.Typeface nunito(android.content.Context c){return android.graphics.Typeface.createFromAsset(c.getAssets(),\"fonts/Nunito.ttf\");}public static android.graphics.Typeface nunito(android.content.Context c,int style){return android.graphics.Typeface.create(nunito(c),style);}public void soft(android.view.View v,int c,boolean r){soft(v,c,r,12f);}public void soft(android.view.View v,int c,boolean r,float corner){radius=corner;iconPlate=false;v.setBackground(new android.graphics.drawable.Drawable());}public void appIconPlate(android.view.View v){radius=12f;iconPlate=true;v.setBackground(new android.graphics.drawable.Drawable());}}',
'com/gt30pro/launcher/SharedAppearance.java':'package com.gt30pro.launcher;public class SharedAppearance {public static float iconScale(android.content.Context c){return c.scale;}}',
'com/gt30pro/launcher/AdapterTest.java':'''package com.gt30pro.launcher;import android.view.*;import android.widget.*;import java.util.*;public class AdapterTest {
 static void ok(boolean b,String m){if(!b)throw new AssertionError(m);}
 static View verifyPage(AppGridAdapter adapter,View recycled,Set<String> favorites){
   for(int i=0;i<adapter.getCount();i++){
     AppInfo expected=adapter.getItem(i);recycled=adapter.getView(i,recycled,new ViewGroup());
     TextView label=recycled.findViewById(R.id.label);ImageView icon=recycled.findViewById(R.id.icon),badge=recycled.findViewById(R.id.favorite_badge);
     boolean favorite=favorites.contains(expected.packageName);
     ok(label.text.equals(expected.label),"rendered label matches clicked app "+expected.label+" got "+label.text);
     ok(icon.image==expected.icon,"rendered icon matches clicked app "+expected.label);
     ok(recycled.description.toString().equals(expected.label+(favorite?", favorit":"")+". Tekan lama untuk mengelola aplikasi"),"accessible label matches clicked app");
     ok(badge.visibility==(favorite?View.VISIBLE:View.GONE),"favorite matches displayed app");
   }return recycled;
 }
 public static void main(String[] a){
 for(float scale:new float[]{.8f,1f,1.1f}){AppGridAdapter adapter=new AppGridAdapter(new android.content.Context(scale),true);AppInfo one=new AppInfo(),two=new AppInfo();one.label="Alpha";one.packageName="a";one.icon=new android.graphics.drawable.Drawable();two.label="Beta";two.packageName="b";two.icon=new android.graphics.drawable.Drawable();adapter.setApps(Arrays.asList(one,two));adapter.setFavorites(Collections.singleton("a"));
 View row=adapter.getView(0,null,new ViewGroup());View plate=row.findViewById(R.id.icon_plate);ImageView icon=row.findViewById(R.id.icon),badge=row.findViewById(R.id.favorite_badge);TextView label=row.findViewById(R.id.label);
 ok(plate.params.width==Math.round(12.5f*320f/25.4f*scale)&&plate.params.height==plate.params.width,"physical 12.5mm square plate");ok(icon.params.width==plate.params.width&&icon.params.height==plate.params.height&&icon.padding==Math.round(plate.params.width*.125f),"square icon keeps 75% glyph proportion");ok(plate.background!=null,"shared icon plate restores a raised frame");ok(AppUi.radius==12f && AppUi.iconPlate,"shared icon plate uses the raised settings-style squircle");ok(icon.image==one.icon,"original icon");ok(label.font.name.equals("fonts/Nunito.ttf")&&Math.abs(label.size-11*scale)<.01,"shared font");ok(badge.visibility==View.VISIBLE&&badge.imageResource==R.drawable.ic_shared_favorite&&row.description.toString().contains("favorit"),"rounded favorite");ok(label.visibility==View.GONE,"shared label is hidden but still available to management");
 adapter.setQuery("bEt");ok(adapter.getCount()==1&&adapter.getItem(0)==two,"filter");View recycled=adapter.getView(0,row,new ViewGroup());ok(recycled==row&&icon.image==two.icon&&badge.visibility==View.GONE&&label.text.equals("Beta"),"recycled row");adapter.setQuery("missing");ok(adapter.getCount()==0,"empty filter");}
 // The hidden folder is a real app-style tile appended after the catalog.
 AppGridAdapter special=new AppGridAdapter(new android.content.Context(1),true);
 AppInfo first=new AppInfo(),second=new AppInfo();first.label="Alpha";first.packageName="a";first.icon=new android.graphics.drawable.Drawable();second.label="Beta";second.packageName="b";second.icon=new android.graphics.drawable.Drawable();
 android.graphics.drawable.Drawable folderIcon=new android.graphics.drawable.Drawable();special.setHiddenFolder(folderIcon);special.setApps(Arrays.asList(second,first));
 ok(special.getCount()==3&&special.getItem(2).label.equals("Folder tersembunyi")&&special.isHiddenFolder(special.getItem(2)),"folder is final item");
 View specialRow=special.getView(2,null,new ViewGroup());ImageView specialIcon=specialRow.findViewById(R.id.icon);TextView specialLabel=specialRow.findViewById(R.id.label);ImageView specialBadge=specialRow.findViewById(R.id.favorite_badge);
 ok(specialIcon.image==folderIcon&&specialLabel.text.equals("Folder tersembunyi")&&specialBadge.visibility==View.GONE,"folder renders as an icon without favorite badge");
 ok(specialRow.description.toString().equals("Folder tersembunyi. Ketuk untuk membuka"),"folder has its own accessible action");
 special.setQuery("alpha");ok(special.getCount()==1&&special.getItem(0)==first,"search still filters apps");special.setQuery("folder");ok(special.getCount()==1&&special.isHiddenFolder(special.getItem(0)),"folder can be found by name");special.setQuery("tidak ada");ok(special.getCount()==0,"folder does not match unrelated query");special.setQuery("");ok(special.getCount()==3&&special.isHiddenFolder(special.getItem(2)),"folder returns to last after search");
 AppGridAdapter pages=new AppGridAdapter(new android.content.Context(1),true);List<AppInfo> many=new ArrayList<>();for(int i=0;i<63;i++){AppInfo item=new AppInfo();item.label=String.format("app%02d",i)+(i%2==0?" group":"");item.packageName="p"+i;item.icon=new android.graphics.drawable.Drawable();many.add(item);}pages.setApps(many);pages.setPageSize(25);ok(pages.pageCount()==3&&pages.getCount()==25,"25 per page");ok(pages.setPage(1)&&pages.getItem(0)==many.get(25),"page 2");ok(pages.setPage(2)&&pages.getCount()==13&&pages.getItem(12)==many.get(62),"last page");ok(!pages.setPage(3),"direct set remains clamped");ok(!pages.movePage(1)&&pages.pageIndex()==2,"last page has no next drawer page");ok(pages.movePage(-1)&&pages.pageIndex()==1,"previous page");ok(pages.movePage(-1)&&pages.pageIndex()==0,"first page");ok(!pages.movePage(-1)&&pages.pageIndex()==0,"previous at first does not wrap");pages.setPage(2);pages.setPageSize(12);ok(pages.pageIndex()==4&&pages.getItem(0)==many.get(48),"resize retains first visible range");pages.setQuery("app60");ok(pages.pageIndex()==0&&pages.pageCount()==1&&pages.getItem(0)==many.get(60),"search resets page");ok(!pages.movePage(1)&&pages.pageIndex()==0,"single page stays");pages.setQuery("");pages.setPage(5);pages.setApps(many.subList(0,4));ok(pages.pageIndex()==0&&pages.getCount()==4,"catalog shrink clamps page");
 // Test the actual views for every item, not just adapter indices. Click and
 // long-press use getItem, so the visible label, icon, badge and accessibility
 // description must all describe that same item even when views are recycled.
 pages.setApps(many);pages.setQuery("");Set<String> marked=new HashSet<>(Arrays.asList("p0","p25","p51","p62"));pages.setFavorites(marked);
 for(int size:new int[]{25,12,5}){
   pages.setPageSize(size);pages.setPage(0);View recycled=null;Set<AppInfo> seen=new HashSet<>();
   for(int page=0;page<pages.pageCount();page++){
     pages.setPage(page);recycled=verifyPage(pages,recycled,marked);
     for(int pos=0;pos<pages.getCount();pos++)ok(seen.add(pages.getItem(pos)),"duplicate in catalog pages");
   }
   ok(seen.size()==63,"every installed app shown exactly once");
   ok(!pages.movePage(1)&&pages.pageIndex()==pages.pageCount()-1,"final page does not wrap");verifyPage(pages,recycled,marked);
 }
 pages.setPageSize(25);pages.setQuery("group");ok(pages.pageCount()==2,"filtered results span pages");View recycled=verifyPage(pages,null,marked);pages.movePage(1);verifyPage(pages,recycled,marked);
 pages.setQuery("app60");verifyPage(pages,recycled,marked);
 for(int cols=1;cols<=5;cols++)for(int rows=1;rows<=7;rows++){ok(DrawerGridGeometry.columns(cols*100,100,0)==cols,"columns");ok(DrawerGridGeometry.rows(rows*100,100,0)==rows,"rows");}ok(DrawerGridGeometry.rows(1000,100,0)==7,"seven rows cap");
 // After columns stretch, the visible vertical gap between plates must equal the horizontal one.
 for(int width:new int[]{260,350,500}){int cols=5,plate=38,pad=4,gap=6;int vertical=DrawerGridGeometry.matchingVerticalGap(width,cols,plate,pad,gap);int columnWidth=(width-gap*(cols-1))/cols;int horizontal=columnWidth-plate+gap;ok(vertical+2*pad==horizontal,"visible plate gaps match exactly");}
 {int width=281,cols=2,plate=109,pad=12,gap=17;int vertical=DrawerGridGeometry.matchingVerticalGap(width,cols,plate,pad,gap);int columnWidth=(width-gap*(cols-1))/cols;int horizontal=columnWidth-plate+gap;ok(vertical+2*pad==horizontal,"rounding cannot leave a one-pixel vertical mismatch");}
 ok(DrawerGridGeometry.matchingVerticalGap(300,1,38,4,6)==6,"single column keeps base gap");
 System.out.println("Shared drawer adapter: physical 12.5mm buttons, scaled icons, filtering, favorites, paging, final folder tile, hidden labels and seven-row geometry OK");}}
'''
}
for name,content in files.items():
 p=root/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(content)
PY
mkdir "$DIR/out"
"$JAVA" -Dsun.boot.class.path="$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$ANDROID" -d "$DIR/out" $(find "$DIR/src" -name '*.java') app/src/main/java/com/gt30pro/launcher/AppGridAdapter.java app/src/main/java/com/gt30pro/launcher/SharedSearchGeometry.java app/src/main/java/com/gt30pro/launcher/PageSwitchGeometry.java app/src/main/java/com/gt30pro/launcher/DrawerGridGeometry.java app/src/main/java/com/gt30pro/launcher/AppInfo.java
"$JAVA" -cp "$DIR/out" com.gt30pro.launcher.AdapterTest
