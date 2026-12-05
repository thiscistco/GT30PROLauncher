package com.gt30pro.launcher;

import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Blank local editor shell; its reset script deletes the previous farm design. */
public final class FarmEditorActivity extends BottomSwipeActivity {
    private static final String PAGE="https://farm.gt30.local/index.html";
    private static final Set<String> ASSETS=new HashSet<>(Arrays.asList("index.html","android.css","android.js","farm-editor.css","farm-reset.js"));
    private WebView web;
    private boolean rendererGone,resumed;
    @Override protected boolean supportsVoice(){return true;}
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if(VoiceService.mode!=VoiceCommands.OFF) VoiceController.stop(this);
        AppUi ui=new AppUi(this);ui.window(this);
        android.widget.FrameLayout root=new android.widget.FrameLayout(this);root.setBackgroundColor(ui.canvas);
        LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
        root.addView(content,new android.widget.FrameLayout.LayoutParams(-1,-1));AppUi.pageInsets(root,content,12);
        Typeface font=AppUi.nunito(this);content.addView(ui.header(this,font,"Game"));
        web=new WebView(this);web.setBackgroundColor(ui.canvas);content.addView(web,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
        // A previous in-progress export can leave a private temporary copy.
        File oldExport=new File(getCacheDir(),"farm-export.json");
        if(oldExport.exists()&&!oldExport.delete())Toast.makeText(this,"Salinan sementara rancangan lama belum dapat dihapus.",Toast.LENGTH_LONG).show();
        WebSettings settings=web.getSettings();settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setGeolocationEnabled(false);settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        web.setWebViewClient(new LocalClient());web.loadUrl(PAGE+(ui.dark?"?theme=dark":"?theme=light"));
    }
    @Override protected void onResume(){
        super.onResume(); resumed=true;
        if(rendererGone){recoverEditor();return;}
        if(web!=null)web.onResume();
    }
    private void recoverEditor(){
        if(!rendererGone || isFinishing() || isDestroyed())return;
        rendererGone=false;recreate();
    }
    private boolean handleEditorGone(WebView view){
        return WebViewRecovery.handle(view,web,()->{
            web=null;rendererGone=true;
            if(resumed)recoverEditor();
        });
    }
    @Override protected void onPause(){resumed=false;if(web!=null)web.onPause();super.onPause();}
    @Override protected void onDestroy(){resumed=false;if(web!=null){web.stopLoading();web.destroy();web=null;}super.onDestroy();}
    private final class LocalClient extends WebViewClient {
        @Override public boolean onRenderProcessGone(WebView view,android.webkit.RenderProcessGoneDetail detail){return handleEditorGone(view);}
        @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){return true;}
        @Override public boolean shouldOverrideUrlLoading(WebView view,String url){return true;}
        @Override public WebResourceResponse shouldInterceptRequest(WebView view,WebResourceRequest request){
            Uri uri=request.getUrl();String path=uri.getPath();
            if("https".equals(uri.getScheme())&&"farm.gt30.local".equals(uri.getHost())&&uri.getPort()==-1&&path!=null&&path.startsWith("/")){
                String name=path.substring(1);if(ASSETS.contains(name))try{
                    String mime=name.endsWith(".js")?"application/javascript":name.endsWith(".css")?"text/css":"text/html";
                    return new WebResourceResponse(mime,"UTF-8",getAssets().open("farm/"+name));
                }catch(Exception ignored){}
            }
            return new WebResourceResponse("text/plain","UTF-8",403,"Forbidden",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
        }
    }
}
