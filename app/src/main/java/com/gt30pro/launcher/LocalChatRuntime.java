package com.gt30pro.launcher;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import java.io.File;
import java.io.FileInputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/** One bounded local inference at a time. Never logs or persists chat content. */
final class LocalChatRuntime {
    interface Listener { void onUpdate(String text); void onComplete(String text); void onError(String message); }
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static volatile Job current;
    private static boolean loaded;
    private static native void nativeReset();
    private static native void nativeCancel();
    private static native byte[] nativeGenerate(String model,byte[][] messages,Object sink,int maxTokens);
    static boolean isBusy(){return current!=null;}
    private static synchronized boolean load(){
        if(loaded)return true;
        try{System.loadLibrary("gt30_local_chat");loaded=true;return true;}catch(UnsatisfiedLinkError|SecurityException e){return false;}
    }
    static synchronized Job start(Context context,int index,List<String> messages,Listener listener) {
        if(current!=null)return null;
        if(index<0 || index>=ModelDownload.MODELS.length || messages==null || messages.isEmpty() || messages.size()>7 || messages.size()%2!=1)return null;
        List<String> copy=new ArrayList<>(messages);for(String text:copy)if(text==null || text.length()>3000)return null;
        Job job=new Job(context.getApplicationContext(),index,copy,listener);current=job;
        new Thread(job,"local-chat").start();return job;
    }
    static final class Job implements Runnable {
        private final Context app;private final int index;private final List<String> messages;private volatile Listener listener;
        private volatile boolean cancelled;private long lastUpdate;
        Job(Context app,int index,List<String> messages,Listener listener){this.app=app;this.index=index;this.messages=messages;this.listener=listener;}
        void cancel(){cancelled=true;listener=null;synchronized(LocalChatRuntime.class){if(current==this && loaded)nativeCancel();}}
        private String decode(byte[] bytes) {
            if(bytes==null)return null;
            try{return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();}
            catch(CharacterCodingException e){return null;}
        }
        // Called from JNI on this worker; partial UTF-8 sequences are held back.
        public void onNativeBytes(byte[] bytes) {
            long now=android.os.SystemClock.uptimeMillis();if(cancelled || now-lastUpdate<100)return;
            String text=decode(bytes);if(text==null)return;lastUpdate=now;
            MAIN.post(() -> {Listener l=listener;if(!cancelled && l!=null)l.onUpdate(text);});
        }
        @Override public void run() {
            String answer=null,problem=null;
            try {
                if(!load())throw new Exception("Runtime hanya tersedia untuk Android arm64; library tidak dapat dimuat.");
                nativeReset();if(cancelled)return;
                ModelDownload.Model m=ModelDownload.MODELS[index];File file=ModelDownload.model(app,index);
                if(!file.isFile() || file.length()!=m.bytes)throw new Exception("Model belum diunduh. Pilih dan unduh model di Setelan.");
                ActivityManager am=(ActivityManager)app.getSystemService(Context.ACTIVITY_SERVICE);
                if(am!=null){ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();am.getMemoryInfo(info);
                    if(info.lowMemory || info.availMem<m.bytes+384_000_000L)throw new Exception("Memori tersedia tidak cukup untuk model ini.");}
                MessageDigest digest=MessageDigest.getInstance("SHA-256");long size=0;
                try(FileInputStream in=new FileInputStream(file)){byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1){if(cancelled)return;size+=n;digest.update(buf,0,n);}}
                if(!ModelIntegrity.matches(m.bytes,size,m.sha,digest.digest()))throw new Exception("Verifikasi model gagal. Hapus dan unduh ulang model.");
                if(cancelled)return;
                byte[][] bytes=new byte[messages.size()][];for(int i=0;i<bytes.length;i++)bytes[i]=messages.get(i).getBytes(StandardCharsets.UTF_8);
                byte[] output=nativeGenerate(file.getAbsolutePath(),bytes,this,256);
                if(cancelled)return;answer=output==null?null:new String(output,StandardCharsets.UTF_8);if(answer==null || answer.trim().isEmpty())throw new Exception("Model tidak menghasilkan jawaban yang valid.");
            } catch(Exception | LinkageError | OutOfMemoryError e) {problem=e instanceof IllegalStateException?e.getMessage():e instanceof Exception?e.getMessage():"Runtime gagal atau memori tidak cukup.";}
            finally {
                messages.clear();synchronized(LocalChatRuntime.class){if(current==this)current=null;}
                final String value=answer,issue=problem;
                if(!cancelled)MAIN.post(() -> {Listener l=listener;listener=null;if(cancelled || l==null)return;if(issue!=null)l.onError(issue);else if(value!=null)l.onComplete(value);});
            }
        }
    }
    private LocalChatRuntime(){}
}
