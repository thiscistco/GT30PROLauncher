package com.gt30pro.launcher;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/** Download pinned official GGUF files into private storage and verify before publication. */
final class ModelDownload {
    static final class Model {
        final String name,file,url,sha;final long bytes;
        Model(String name,String file,String url,long bytes,String sha) {this.name=name;this.file=file;this.url=url;this.bytes=bytes;this.sha=sha;}
    }
    static final Model[] MODELS={
        new Model("Qwen3 0.6B Q8 · 639 MB","qwen3-0.6b-q8_0.gguf","https://huggingface.co/Qwen/Qwen3-0.6B-GGUF/resolve/1eaf4d9657fe65ad10a51eab76a8db5b363bddaa/Qwen3-0.6B-Q8_0.gguf",639446688L,"9465e63a22add5354d9bb4b99e90117043c7124007664907259bd16d043bb031"),
        new Model("Qwen3 4B Q4 · 2,5 GB","qwen3-4b-q4_k_m.gguf","https://huggingface.co/Qwen/Qwen3-4B-GGUF/resolve/bc640142c66e1fdd12af0bd68f40445458f3869b/Qwen3-4B-Q4_K_M.gguf",2497280256L,"7485fe6f11af29433bc51cab58009521f205840f5b4ae3a32fa7f92e8534fdf5")
    };
    private static volatile boolean active,cancel;
    private static volatile long received;
    private static volatile int activeIndex=-1,messageIndex=-1;
    private static volatile String message="";
    private static int valid(int index){return index>=0 && index<MODELS.length?index:0;}
    private static File folder(Context c) {return new File(c.getFilesDir(),"ai");}
    private static File model(Context c,int index) {return new File(folder(c),MODELS[valid(index)].file);}
    static boolean available(Context c,int index) {Model m=MODELS[valid(index)];return model(c,index).isFile() && model(c,index).length()==m.bytes;}
    static boolean active() {return active;}
    static String status(Context c,int index) {
        index=valid(index);
        if(active && activeIndex==index)return "Mengunduh: "+(received*100/MODELS[index].bytes)+"% · biarkan aplikasi terbuka";
        if(messageIndex==index && !message.isEmpty())return message;
        return available(c,index)?"Model tersimpan. Runtime AI belum tersedia.":"Model belum diunduh. Runtime AI belum tersedia.";
    }
    static synchronized boolean start(Context context,int index) {
        Context app=context.getApplicationContext();final int id=valid(index);Model m=MODELS[id];
        if(active) {messageIndex=id;message="Unduhan lain masih berjalan.";return false;}
        if(available(app,id)) {messageIndex=id;message="Model sudah tersimpan. Runtime AI belum tersedia.";return false;}
        File dir=folder(app),stale=new File(dir,m.file+".part");
        // Remove interrupted partial downloads from the old single-model implementation.
        File legacy=new File(dir,"qwen.part");
        if(legacy.exists() && !legacy.delete()){messageIndex=id;message="File sementara tidak dapat dihapus.";return false;}
        if(dir.isDirectory() && stale.exists() && !stale.delete()){messageIndex=id;message="File sementara tidak dapat dihapus.";return false;}
        if((!dir.isDirectory() && !dir.mkdirs()) || dir.getUsableSpace()<m.bytes+100_000_000L) {messageIndex=id;message="Ruang penyimpanan tidak cukup.";return false;}
        active=true;activeIndex=id;cancel=false;received=0;message="";messageIndex=id;
        new Thread(() -> download(app,id),"model-download").start();return true;
    }
    static void cancel() {cancel=true;}
    static synchronized boolean delete(Context context,int index) {
        int id=valid(index);if(active)return false;File file=model(context,id);boolean ok=!file.exists() || file.delete();
        messageIndex=id;message=ok?"Model dihapus.":"Model tidak dapat dihapus.";return ok;
    }
    private static HttpURLConnection connect(URL initial) throws Exception {
        URL url=initial;
        for(int i=0;i<6;i++) {
            if(!"https".equalsIgnoreCase(url.getProtocol()))throw new java.io.IOException("HTTPS diperlukan");
            HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(20000);c.setReadTimeout(20000);
            int status=c.getResponseCode();
            if(status>=300 && status<400) {String location=c.getHeaderField("Location");c.disconnect();if(location==null)throw new java.io.IOException("redirect tanpa tujuan");url=new URL(url,location);continue;}
            if(status!=200) {c.disconnect();throw new java.io.IOException("HTTP "+status);}return c;
        }
        throw new java.io.IOException("terlalu banyak redirect");
    }
    private static void download(Context app,int index) {
        Model m=MODELS[index];File temp=new File(folder(app),m.file+".part");HttpURLConnection c=null;
        try {
            if(temp.exists() && !temp.delete())throw new java.io.IOException("file sementara tidak dapat dihapus");
            c=connect(new URL(m.url));long length=c.getContentLengthLong();if(length>0 && length!=m.bytes)throw new java.io.IOException("ukuran model tidak sesuai");
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(temp)) {
                byte[] buf=new byte[65536];int n;
                while((n=in.read(buf))!=-1) {if(cancel)throw new InterruptedException();received+=n;if(received>m.bytes)throw new java.io.IOException("file terlalu besar");digest.update(buf,0,n);out.write(buf,0,n);}out.getFD().sync();
            }
            if(cancel)throw new InterruptedException();
            if(!ModelIntegrity.matches(m.bytes,received,m.sha,digest.digest()))throw new java.io.IOException("verifikasi SHA-256 gagal");
            if(!temp.renameTo(model(app,index)))throw new java.io.IOException("model tidak dapat disimpan");
            message="Unduhan terverifikasi. Runtime AI belum tersedia.";
        } catch(Exception e) {message=cancel?"Unduhan dibatalkan.":"Unduhan gagal: "+(e.getMessage()==null?"coba lagi":e.getMessage());}
        finally {if(c!=null)c.disconnect();if(temp.exists())temp.delete();messageIndex=index;activeIndex=-1;active=false;}
    }
    private ModelDownload() { }
}
