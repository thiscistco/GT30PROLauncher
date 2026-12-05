package com.gt30pro.launcher;

import java.io.PrintWriter;
import java.io.StringWriter;

/** Pure crash-report formatting, kept separate so it can be verified on the JVM. */
final class CrashLogFormat {
    private CrashLogFormat() {}
    static String format(String time,String manufacturer,String model,String release,int sdk,
                          String version,String process,String thread,Throwable error,int limit) {
        StringWriter stack=new StringWriter();
        if(error==null)stack.write("Tidak ada exception");
        else error.printStackTrace(new PrintWriter(stack));
        String text="Waktu: "+safe(time)+"\n"+
                "Perangkat: "+safe(manufacturer)+" "+safe(model)+"\n"+
                "Android: "+safe(release)+" (SDK "+sdk+")\n"+
                "Launcher: "+safe(version)+"\n"+
                "Proses: "+safe(process)+"\n"+
                "Thread: "+safe(thread)+"\n\n"+stack;
        int max=Math.max(1024,limit);
        return text.length()<=max?text:text.substring(0,max)+"\n… log dipotong …";
    }
    private static String safe(String value){return value==null||value.isEmpty()?"tidak diketahui":value;}
}