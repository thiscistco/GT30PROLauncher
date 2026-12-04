package com.gt30pro.launcher;

import android.app.KeyguardManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import java.lang.ref.WeakReference;

/** A transparent, foreground review surface above the previous application.
 * It never reads or writes the other application's focused field. */
public final class VoiceOverlayActivity extends BottomSwipeActivity {
    private static WeakReference<VoiceOverlayActivity> current=new WeakReference<>(null);
    private static boolean requestedHold,releasedHold,canceledHold;
    private boolean attempted,sawVoice,waitingForFocus;
    static void prepareHold(boolean hold) { requestedHold=hold;releasedHold=false;canceledHold=false; }
    static void releaseHold(boolean cancel) {
        if(!requestedHold)return;
        releasedHold=true;canceledHold=cancel;
        VoiceOverlayActivity a=current.get();
        if(a!=null) {
            if(cancel) { VoiceController.stop(a);a.finish(); }
            else if(a.sawVoice) VoiceController.finishHold(a);
            else {VoiceController.stop(a);a.finish();} // Never start recording after the finger was released.
        }
    }
    boolean holdWasReleased() { return requestedHold && releasedHold; }
    static void cancelActive() {
        VoiceOverlayActivity a=current.get();
        if(a!=null && !a.isFinishing()) {VoiceController.stop(a);a.finish();}
        if(requestedHold) {releasedHold=true;canceledHold=true;}
    }
    static void voiceStateChanged(int mode) {
        VoiceOverlayActivity a=current.get();if(a==null || a.isFinishing())return;
        if(mode==VoiceCommands.COMBINED) {
            a.sawVoice=true;
            if(requestedHold && releasedHold) {
                if(canceledHold) {VoiceController.stop(a);a.finish();}
                else VoiceController.finishHold(a);
            }
        } else if(mode==VoiceCommands.OFF && a.attempted) {
            // The microphone service is already stopped. Keep the transparent
            // activity briefly for the text and control collapse animation.
            if(a.sawVoice && android.animation.ValueAnimator.areAnimatorsEnabled())
                a.getWindow().getDecorView().postDelayed(() -> {if(!a.isFinishing() && VoiceService.mode==VoiceCommands.OFF)a.finish();},560);
            else a.finish();
        }
    }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);current=new WeakReference<>(this);
        FrameLayout content=new FrameLayout(this);content.setBackgroundColor(Color.TRANSPARENT);
        content.setClickable(true);content.setContentDescription("Tutup panel suara");
        content.setOnClickListener(v -> {VoiceController.stop(this);finish();});setContentView(content);
    }
    void resumeAuthorizedStart() {
        waitingForFocus=true;
        getWindow().getDecorView().post(() -> maybeResumeAuthorizedStart());
    }
    private void maybeResumeAuthorizedStart() {
        if(!waitingForFocus || isFinishing() || !getWindow().getDecorView().hasWindowFocus())return;
        waitingForFocus=false;VoiceController.startOverlayCombined(this);
    }
    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if(isFinishing())return;
        if(!focused) { if(sawVoice) {VoiceController.stop(this);finish();} return; }
        if(attempted) {maybeResumeAuthorizedStart();return;}
        KeyguardManager lock=(KeyguardManager)getSystemService(Context.KEYGUARD_SERVICE);
        if(lock==null || lock.isDeviceLocked() || holdWasReleased()) {finish();return;}
        attempted=true;VoiceController.startOverlayCombined(this);
    }
    @Override protected void onDestroy() {
        if(current.get()==this)current.clear();requestedHold=false;releasedHold=false;canceledHold=false;
        super.onDestroy();
    }
    @Override public void onBackPressed() {VoiceController.stop(this);super.onBackPressed();}
}
