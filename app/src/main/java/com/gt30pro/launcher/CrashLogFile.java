package com.gt30pro.launcher;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Small app-private crash report file. No storage permission is needed. */
final class CrashLogFile {
    static final String NAME="last_crash.txt";
    private CrashLogFile() {}
    static void write(File directory,String text) throws IOException {
        if(directory==null)throw new IOException("Direktori log tidak tersedia");
        if(!directory.exists()&&!directory.mkdirs())throw new IOException("Direktori log tidak dapat dibuat");
        File target=new File(directory,NAME),temporary=new File(directory,NAME+".tmp");
        byte[] data=(text==null?"":text).getBytes(StandardCharsets.UTF_8);
        FileOutputStream output=new FileOutputStream(temporary);
        try{output.write(data);output.flush();}finally{output.close();}
        if(target.exists()&&!target.delete())throw new IOException("Log lama tidak dapat diganti");
        if(!temporary.renameTo(target))throw new IOException("Log tidak dapat disimpan");
    }
    static String read(File directory,int limit) {
        File source=new File(directory,NAME);
        if(!source.isFile())return null;
        int max=Math.max(1024,limit);
        try{
            FileInputStream input=new FileInputStream(source);
            try{
                ByteArrayOutputStream output=new ByteArrayOutputStream(Math.min(max,(int)Math.min(source.length(),max)));
                byte[] buffer=new byte[4096];int count,total=0;
                while(total<max&&(count=input.read(buffer,0,Math.min(buffer.length,max-total)))!=-1){
                    output.write(buffer,0,count);total+=count;
                }
                String text=new String(output.toByteArray(),StandardCharsets.UTF_8);
                return total==max&&source.length()>max?text+"\n… log dipotong …":text;
            }finally{input.close();}
        }catch(IOException|RuntimeException e){return null;}
    }
    static void clear(File directory){
        if(directory==null)return;
        File target=new File(directory,NAME),temporary=new File(directory,NAME+".tmp");
        if(target.exists())target.delete();
        if(temporary.exists())temporary.delete();
    }
}