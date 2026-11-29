package com.gt30pro.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Shared current-profile launcher catalog; drawer and Super App use the same activity icon. */
final class InstalledApps {
    static List<AppInfo> load(Context context) {
        PackageManager pm=context.getPackageManager(); Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<AppInfo> apps=new ArrayList<>(); java.util.HashSet<String> seen=new java.util.HashSet<>();
        for(ResolveInfo info:pm.queryIntentActivities(query,0)) {
            if(info.activityInfo==null || context.getPackageName().equals(info.activityInfo.packageName)) continue;
            ComponentName component=new ComponentName(info.activityInfo.packageName,info.activityInfo.name);
            String key=component.flattenToShortString(); if(!seen.add(key)) continue;
            try {
                AppInfo app=new AppInfo(); app.label=info.loadLabel(pm).toString(); app.packageName=info.activityInfo.packageName;
                app.component=key; app.icon=info.loadIcon(pm); apps.add(app);
            } catch(RuntimeException ignored) { /* An app may disappear while scanning. */ }
        }
        Collator collator=Collator.getInstance(new Locale("id","ID"));
        Collections.sort(apps,(a,b)->{int order=collator.compare(a.label,b.label); return order!=0?order:a.component.compareTo(b.component);});
        return apps;
    }
    static boolean launch(Context context,String key) {
        ComponentName component=ComponentName.unflattenFromString(key); if(component==null || context.getPackageName().equals(component.getPackageName())) return false;
        Intent intent=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { context.startActivity(intent); }
        catch(android.content.ActivityNotFoundException | SecurityException e) { return false; }
        try {
            android.content.SharedPreferences usage=context.getSharedPreferences("launcher_app_usage",Context.MODE_PRIVATE);
            String name=component.getPackageName(); long count=Math.max(0,usage.getLong(name,0));
            usage.edit().putLong(name,count==Long.MAX_VALUE?count:count+1).apply();
        } catch(RuntimeException ignored) { /* Launch succeeded even if the counter cannot be saved. */ }
        return true;
    }
    private InstalledApps() {}
}
