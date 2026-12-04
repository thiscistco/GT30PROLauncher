package com.gt30pro.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Per-launcher appearance; never edits or stores third-party package data. */
final class DrawerAppearanceStore {
    private static final String PREF="drawer_customization",HIDDEN="hidden_components";
    private static final Object ICON_LOCK=new Object();
    private static final java.util.Map<String,Long> ICON_REVISION=new java.util.HashMap<>();
    private final Context context;
    private final SharedPreferences prefs;
    DrawerAppearanceStore(Context c){context=c.getApplicationContext();prefs=context.getSharedPreferences(PREF,Context.MODE_PRIVATE);}
    String alias(String key){return prefs.getString("name:"+key,"");}
    boolean rename(String key,String value){String name=value==null?"":value.trim();SharedPreferences.Editor e=prefs.edit();if(name.isEmpty())e.remove("name:"+key);else e.putString("name:"+key,name);return e.commit();}
    Set<String> hidden(){return new HashSet<>(prefs.getStringSet(HIDDEN,Collections.emptySet()));}
    boolean hide(String key,boolean hide){Set<String> values=hidden();if(hide)values.add(key);else values.remove(key);return prefs.edit().putStringSet(HIDDEN,values).commit();}
    private File iconFile(String key){
        try {byte[] hash=MessageDigest.getInstance("SHA-256").digest(key.getBytes("UTF-8"));StringBuilder n=new StringBuilder();for(byte b:hash)n.append(String.format(Locale.ROOT,"%02x",b&255));return new File(new File(context.getFilesDir(),"drawer-icons"),n+".png");}
        catch(Exception e){throw new IllegalStateException(e);}
    }
    long beginIconChange(String key){synchronized(ICON_LOCK){long n=ICON_REVISION.containsKey(key)?ICON_REVISION.get(key)+1:1;ICON_REVISION.put(key,n);return n;}}
    boolean resetIcon(String key){synchronized(ICON_LOCK){beginIconChange(key);File file=iconFile(key);return !file.exists() || file.delete();}}
    Drawable customIcon(String key){try {File f=iconFile(key);if(!f.isFile())return null;Bitmap b=BitmapFactory.decodeFile(f.getAbsolutePath());return b==null?null:new BitmapDrawable(context.getResources(),b);}catch(RuntimeException|OutOfMemoryError e){return null;}}
    /** Import only a user-selected content URI, bounded in bytes, dimensions and output size. */
    boolean importIcon(String key,Uri uri){return importIcon(key,uri,beginIconChange(key));}
    boolean importIcon(String key,Uri uri,long revision){
        if(uri==null || !"content".equals(uri.getScheme()))return false;
        File dest=iconFile(key),dir=dest.getParentFile();if(!dir.isDirectory() && !dir.mkdirs())return false;
        File raw=null,encoded=null;Bitmap bitmap=null;
        try {
            raw=File.createTempFile("incoming-",".tmp",dir);encoded=File.createTempFile("icon-",".tmp",dir);
            try(InputStream in=context.getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(raw)){
                if(in==null)return false;byte[] buf=new byte[16384];int n,total=0;while((n=in.read(buf))!=-1){total+=n;if(total>8*1024*1024)return false;out.write(buf,0,n);}
            }
            BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;BitmapFactory.decodeFile(raw.getAbsolutePath(),bounds);
            if(bounds.outWidth<=0 || bounds.outHeight<=0 || bounds.outWidth>32768 || bounds.outHeight>32768)return false;
            BitmapFactory.Options opt=new BitmapFactory.Options();opt.inSampleSize=1;while(Math.max(bounds.outWidth,bounds.outHeight)/opt.inSampleSize>512)opt.inSampleSize*=2;
            bitmap=BitmapFactory.decodeFile(raw.getAbsolutePath(),opt);if(bitmap==null)return false;
            try(FileOutputStream out=new FileOutputStream(encoded)){if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,out))return false;out.getFD().sync();}
            synchronized(ICON_LOCK){Long current=ICON_REVISION.get(key);return current!=null && current==revision && encoded.renameTo(dest);}
        }catch(Exception|OutOfMemoryError e){return false;}
        finally{if(bitmap!=null)bitmap.recycle();if(raw!=null)raw.delete();if(encoded!=null)encoded.delete();}
    }
    List<AppInfo> display(List<AppInfo> apps,boolean hiddenOnly){
        Set<String> hidden=hidden();List<AppInfo> result=new ArrayList<>();
        for(AppInfo app:apps){if(hidden.contains(app.component)!=hiddenOnly)continue;AppInfo item=new AppInfo();item.component=app.component;item.packageName=app.packageName;String name=alias(item.component);item.label=name.isEmpty()?app.label:name;Drawable icon=customIcon(item.component);item.icon=icon==null?app.icon:icon;result.add(item);}
        final Collator collator=Collator.getInstance(new Locale("id","ID"));Collections.sort(result,new java.util.Comparator<AppInfo>(){public int compare(AppInfo a,AppInfo b){int n=collator.compare(a.label,b.label);return n!=0?n:a.component.compareTo(b.component);}});return result;
    }
}
