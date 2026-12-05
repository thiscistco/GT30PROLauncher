package com.gt30pro.launcher;

import java.io.File;

public final class CrashLogTest {
    private static void ok(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static void delete(File file){if(file==null||!file.exists())return;if(file.isDirectory())for(File child:file.listFiles())delete(child);file.delete();}
    public static void main(String[] args)throws Exception{
        IllegalStateException failure=new IllegalStateException("renderer kembali gagal");
        for(int i=0;i<80;i++)failure.addSuppressed(new RuntimeException("penyebab tambahan "+i));
        String report=CrashLogFormat.format("2026-12-05 20:00:00 +0000","Infinix","X6873","15",35,"0.1.400 (401)","com.gt30pro.launcher","main",failure,120000);
        ok(report.contains("Infinix X6873"),"identitas perangkat");
        ok(report.contains("0.1.400 (401)"),"versi launcher");
        ok(report.contains("IllegalStateException")&&report.contains("renderer kembali gagal"),"stack trace asli");
        ok(report.contains("main"),"nama thread");
        String longReport=CrashLogFormat.format("x","a","b","c",1,"v","p","t",failure,1024);
        ok(longReport.length()<1100&&longReport.contains("dipotong"),"batas ukuran laporan");
        File directory=new File(System.getProperty("java.io.tmpdir"),"gt30-crash-log-"+System.nanoTime());
        try{
            CrashLogFile.write(directory,"log pertama\nbaris kedua");
            ok("log pertama\nbaris kedua".equals(CrashLogFile.read(directory,120000)),"round-trip log");
            CrashLogFile.write(directory,"log terbaru");
            ok("log terbaru".equals(CrashLogFile.read(directory,120000)),"log baru menggantikan log lama");
            CrashLogFile.clear(directory);
            ok(CrashLogFile.read(directory,120000)==null,"hapus log");
        }finally{delete(directory);}
        System.out.println("Crash report format, bounded stack trace and app-private file round-trip OK");
    }
}