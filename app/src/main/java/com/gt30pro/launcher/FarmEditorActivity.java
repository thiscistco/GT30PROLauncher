package com.gt30pro.launcher;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.JsResult;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.Toast;
import org.json.JSONObject;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/** Local-only editor. The WebView cannot navigate to external content or access files. */
public final class FarmEditorActivity extends BottomSwipeActivity {
    private static final String ORIGIN = "https://farm.gt30.local";
    private static final String PAGE = ORIGIN + "/index.html";
    private static final int IMPORT = 5121, EXPORT = 5122, MAX_BYTES = 2 * 1024 * 1024;
    private static final Set<String> ASSETS = new HashSet<>(Arrays.asList(
        "index.html", "android.css", "android.js", "farm-editor.css", "farm-editor.js",
        "farm-model.js", "farm-camera.js", "farm-character.js", "farm-art.js",
        "assets/farm-house-epaper.png", "assets/farm-tree-epaper.png",
        "assets/farmer-pixel-front-epaper.png", "assets/farmer-pixel-side-epaper.png",
        "assets/farmer-pixel-back-epaper.png"));
    private WebView web;
    private AppUi ui;
    private ValueCallback<Uri[]> fileCallback;
    private final AtomicBoolean exportInFlight = new AtomicBoolean(false);
    private boolean checkingExit;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ui = new AppUi(this); ui.window(this);
        android.widget.FrameLayout root = new android.widget.FrameLayout(this);
        root.setBackgroundColor(ui.canvas);
        LinearLayout content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        root.addView(content, new android.widget.FrameLayout.LayoutParams(-1,-1));
        AppUi.pageInsets(root,content,12);
        Typeface font = Typeface.createFromAsset(getAssets(),"fonts/Doto.ttf");
        LinearLayout header = ui.header(this,font,"Editor Kebun");
        header.getChildAt(0).setOnClickListener(v -> requestExit());
        content.addView(header);
        web = new WebView(this); web.setBackgroundColor(ui.canvas);
        content.addView(web,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        WebSettings settings=web.getSettings();
        settings.setJavaScriptEnabled(true); settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false); settings.setAllowContentAccess(true);
        settings.setAllowFileAccessFromFileURLs(false); settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setGeolocationEnabled(false); settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        web.setWebViewClient(new LocalClient()); web.setWebChromeClient(new LocalChrome());
        web.addJavascriptInterface(new ExportBridge(),"FarmAndroid");
        if(state!=null && state.getBoolean("farm_export_pending",false)) exportInFlight.set(true);
        web.loadUrl(PAGE + (ui.dark ? "?theme=dark" : "?theme=light"));
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putBoolean("farm_export_pending",exportInFlight.get()); super.onSaveInstanceState(state);
    }
    @Override protected void onResume() { super.onResume(); if(web!=null) web.onResume(); }
    @Override protected void onPause() { if(web!=null) web.onPause(); super.onPause(); }
    @Override protected void onDestroy() {
        if(fileCallback!=null){fileCallback.onReceiveValue(null);fileCallback=null;}
        if(web!=null){web.removeJavascriptInterface("FarmAndroid");web.stopLoading();web.destroy();web=null;}
        super.onDestroy();
    }
    @Override public void onBackPressed() { requestExit(); }
    private void requestExit() {
        if(checkingExit)return;
        if(web==null){finish();return;}
        checkingExit=true;
        web.evaluateJavascript("Boolean(window.farmHasUnsavedChanges && window.farmHasUnsavedChanges())", value -> {
            checkingExit=false; if(isFinishing() || isDestroyed())return;
            if(!"true".equals(value)){finish();return;}
            ui.dialog(this).setTitle("Keluar dari Editor Kebun?").setMessage("Perubahan yang belum disimpan akan hilang.")
                .setNegativeButton("Batal",null).setPositiveButton("Keluar",(d,w)->finish()).show();
        });
    }
    private final class LocalClient extends WebViewClient {
        @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) { return true; }
        @Override public boolean shouldOverrideUrlLoading(WebView view, String url) { return true; }
        @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            Uri uri=request.getUrl(); String path=uri.getPath();
            if("https".equals(uri.getScheme()) && "farm.gt30.local".equals(uri.getHost()) && uri.getPort()==-1 && path!=null && path.startsWith("/")) {
                String name=path.substring(1);
                if(ASSETS.contains(name)) try {
                    String mime=name.endsWith(".js")?"application/javascript":name.endsWith(".css")?"text/css":name.endsWith(".png")?"image/png":"text/html";
                    return new WebResourceResponse(mime,name.endsWith(".png")?null:"UTF-8",getAssets().open("farm/"+name));
                } catch(Exception ignored) { }
            }
            // No network fallback, even for unknown paths on the local origin.
            return new WebResourceResponse("text/plain","UTF-8",403,"Forbidden",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
        }
    }
    private final class LocalChrome extends WebChromeClient {
        @Override public boolean onJsConfirm(WebView view,String url,String message,JsResult result) {
            ui.dialog(FarmEditorActivity.this).setMessage(message).setCancelable(false)
                .setNegativeButton("Batal",(d,w)->result.cancel()).setPositiveButton("Lanjutkan",(d,w)->result.confirm()).show(); return true;
        }
        @Override public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> callback,FileChooserParams params) {
            if(fileCallback!=null)fileCallback.onReceiveValue(null);fileCallback=callback;
            Intent open=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
            open.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/json","text/plain","application/octet-stream"});
            try { startActivityForResult(open,IMPORT); }
            catch(ActivityNotFoundException e){fileCallback.onReceiveValue(null);fileCallback=null;toast("Pemilih berkas tidak tersedia.");}
            return true;
        }
    }
    private File pendingExport(){return new File(getCacheDir(),"farm-export.json");}
    public final class ExportBridge {
        private StringBuilder chunks;
        private int expectedLength;
        // WebView JavaScript bridges use IPC, so a full 100x100 map must not
        // be passed as one giant UTF-16 string. Each chunk is at most 16 KiB.
        @JavascriptInterface public synchronized boolean beginExport(int length) {
            if(length<=0 || length>MAX_BYTES || !exportInFlight.compareAndSet(false,true))return false;
            expectedLength=length;chunks=new StringBuilder(Math.min(length,MAX_BYTES));return true;
        }
        @JavascriptInterface public synchronized boolean appendExport(String part) {
            if(chunks==null || part==null || part.length()>16384 || chunks.length()+part.length()>expectedLength)return false;
            chunks.append(part);return true;
        }
        @JavascriptInterface public synchronized void cancelExport() {
            chunks=null;expectedLength=0;pendingExport().delete();exportInFlight.set(false);
        }
        @JavascriptInterface public synchronized boolean finishExport() {
            try {
                if(chunks==null || chunks.length()!=expectedLength)throw new IllegalArgumentException("incomplete");
                String json=chunks.toString();chunks=null;expectedLength=0;
                byte[] bytes=json.getBytes(StandardCharsets.UTF_8);
                if(bytes.length>MAX_BYTES)throw new IllegalArgumentException("too large");
                JSONObject data=new JSONObject(json);
                if(data.optInt("version")!=7 || data.optJSONArray("cells")==null || data.optJSONArray("cells").length()!=10000)throw new IllegalArgumentException("invalid design");
                try(FileOutputStream out=new FileOutputStream(pendingExport())){out.write(bytes);out.getFD().sync();}
                runOnUiThread(() -> {
                    if(isFinishing() || isDestroyed()){pendingExport().delete();exportInFlight.set(false);return;}
                    Intent save=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json");
                    save.putExtra(Intent.EXTRA_TITLE,"gt30-kebun.json");
                    try{startActivityForResult(save,EXPORT);}catch(ActivityNotFoundException e){pendingExport().delete();exportInFlight.set(false);exportResult(false);toast("Pemilih berkas tidak tersedia.");}
                });
                return true;
            } catch(Exception e) {cancelExport();runOnUiThread(() -> {exportResult(false);toast("Ekspor gagal.");});return false;}
        }
    }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if(request==IMPORT){
            ValueCallback<Uri[]> callback=fileCallback;fileCallback=null;
            Uri uri=result==RESULT_OK&&data!=null?data.getData():null;
            if(callback!=null)callback.onReceiveValue(uri!=null&&"content".equals(uri.getScheme())?new Uri[]{uri}:null);
        } else if(request==EXPORT){
            Uri uri=result==RESULT_OK&&data!=null?data.getData():null;
            if(uri==null||!"content".equals(uri.getScheme())){pendingExport().delete();exportInFlight.set(false);exportResult(false);return;}
            new Thread(() -> {
                boolean ok=false;
                try(InputStream in=new FileInputStream(pendingExport());OutputStream out=getContentResolver().openOutputStream(uri,"wt")) {
                    if(out==null)throw new java.io.IOException("output unavailable");byte[] buffer=new byte[8192];int n,total=0;
                    while((n=in.read(buffer))!=-1){total+=n;if(total>MAX_BYTES)throw new java.io.IOException("too large");out.write(buffer,0,n);}out.flush();ok=true;
                } catch(Exception ignored) { }
                pendingExport().delete();exportInFlight.set(false);final boolean success=ok;
                runOnUiThread(() -> {exportResult(success);toast(success?"Rancangan diekspor.":"Ekspor gagal.");});
            },"farm-export").start();
        }
    }
    private void exportResult(boolean ok){if(web!=null&&!isDestroyed())web.evaluateJavascript("window.farmExportComplete && window.farmExportComplete("+ok+")",null);}
    private void toast(String text){if(!isFinishing()&&!isDestroyed())Toast.makeText(this,text,Toast.LENGTH_LONG).show();}
}
