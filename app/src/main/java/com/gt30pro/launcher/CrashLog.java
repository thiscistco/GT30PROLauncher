package com.gt30pro.launcher;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Process;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Captures an uncaught Java crash in app-private storage and offers a shareable
 * report on the next launcher start. The previous handler is always preserved. */
final class CrashLog {
    private static final int MAX_REPORT=120000;
    private static boolean showing;
    private CrashLog() {}
    static void install(Application app) {
        Thread.UncaughtExceptionHandler previous=Thread.getDefaultUncaughtExceptionHandler();
        if(previous instanceof Handler)return;
        Thread.setDefaultUncaughtExceptionHandler(new Handler(app,previous));
    }
    private static final class Handler implements Thread.UncaughtExceptionHandler {
        private final Application app;
        private final Thread.UncaughtExceptionHandler previous;
        Handler(Application app,Thread.UncaughtExceptionHandler previous){this.app=app;this.previous=previous;}
        @Override public void uncaughtException(Thread thread,Throwable error){
            try{write(app,thread,error);}catch(Throwable ignored){}
            if(previous!=null)previous.uncaughtException(thread,error);
            else{Process.killProcess(Process.myPid());System.exit(10);}
        }
    }
    private static void write(Application app,Thread thread,Throwable error){
        String version="tidak diketahui";
        try{
            PackageInfo info=app.getPackageManager().getPackageInfo(app.getPackageName(),0);
            if(info!=null&&info.versionName!=null)version=info.versionName+" ("+info.versionCode+")";
        }catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
        String time=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z",Locale.US).format(new Date());
        String report=CrashLogFormat.format(time,Build.MANUFACTURER,Build.MODEL,Build.VERSION.RELEASE,
                Build.VERSION.SDK_INT,version,app.getPackageName(),
                thread==null?"tidak diketahui":thread.getName()+" #"+thread.getId(),error,MAX_REPORT);
        try{CrashLogFile.write(app.getFilesDir(),report);}catch(Exception ignored){}
    }
    static void showPending(final Activity activity){
        if(showing||activity==null||activity.isFinishing()||activity.isDestroyed())return;
        final String report=CrashLogFile.read(activity.getFilesDir(),MAX_REPORT);
        if(report==null||report.trim().isEmpty())return;
        showing=true;
        float density=activity.getResources().getDisplayMetrics().density;
        int padding=Math.round(20*density);
        TextView text=new TextView(activity);
        text.setText(report);text.setTextSize(11);text.setTypeface(Typeface.MONOSPACE);
        text.setTextIsSelectable(true);text.setPadding(padding,padding,padding,padding);
        ScrollView scroll=new ScrollView(activity);scroll.setFillViewport(true);
        scroll.addView(text,new ScrollView.LayoutParams(-1,-2));
        try{
            android.app.AlertDialog dialog=new AppUi(activity).dialog(activity)
                    .setTitle("Launcher berhenti")
                    .setView(scroll)
                    .setPositiveButton("Bagikan log",(d,w)->{
                        CrashLogFile.clear(activity.getFilesDir());
                        share(activity,report);
                    })
                    .setNeutralButton("Hapus log",(d,w)->CrashLogFile.clear(activity.getFilesDir()))
                    .create();
            dialog.setOnDismissListener(d->showing=false);
            dialog.show();
        }catch(RuntimeException e){showing=false;}
    }
    private static void share(Activity activity,String report){
        try{
            Intent send=new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_SUBJECT,"GT30 PRO Launcher — log crash");
            send.putExtra(Intent.EXTRA_TEXT,report);
            activity.startActivity(Intent.createChooser(send,"Bagikan log crash"));
        }catch(RuntimeException e){
            Toast.makeText(activity,"Tidak ada aplikasi untuk membagikan log.",Toast.LENGTH_LONG).show();
        }
    }
}