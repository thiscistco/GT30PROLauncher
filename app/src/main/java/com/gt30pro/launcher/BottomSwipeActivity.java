package com.gt30pro.launcher;

import android.app.Activity;
import android.view.MotionEvent;
import android.view.View;
import android.view.KeyEvent;

/** Intercepts only an upward drag starting near the bottom, before child scrolling or clicks. */
public abstract class BottomSwipeActivity extends Activity {
    private float startX, startY, startHeight;
    private boolean candidate, intercepting;

    private final VoiceVolumeShortcut volumeShortcut=new VoiceVolumeShortcut();
    @Override protected void onCreate(android.os.Bundle state) { super.onCreate(state); if(state==null) recordBuiltInOpen(); }
    @Override protected void onNewIntent(android.content.Intent intent) { super.onNewIntent(intent); recordBuiltInOpen(); }
    private void recordBuiltInOpen() {
        String key=this instanceof ClockActivity ? "clock" : this instanceof CalendarActivity ? "calendar" :
            this instanceof WeatherActivity ? "weather" : this instanceof TimeTableActivity ? "timetable" :
            this instanceof NotesActivity ? "notes" : this instanceof FarmEditorActivity ? "farm" : null;
        if(key==null) return;
        android.content.SharedPreferences usage=getSharedPreferences("launcher_app_usage",MODE_PRIVATE);
        String id="module:"+key; long count=Math.max(0,usage.getLong(id,0));
        usage.edit().putLong(id,count==Long.MAX_VALUE?count:count+1).apply();
    }
    @Override protected void onStart() { super.onStart(); VoiceOverlayService.activityStarted(); }
    @Override protected void onStop() { VoiceController.clearAuthorizedStart(this); VoiceOverlayService.activityStopped(); super.onStop(); }
    @Override public void onWindowFocusChanged(boolean focused) { super.onWindowFocusChanged(focused); VoiceController.windowFocusChanged(this,focused); }
    protected boolean supportsVoice() { return true; }
    @Override public void onConfigurationChanged(android.content.res.Configuration config) { super.onConfigurationChanged(config);VoiceController.refreshFloatingPalette(this); }
    @Override protected void onResume() { super.onResume(); if(supportsVoice()) { VoiceController.resume(this); VoiceController.attachFloatingButton(this); } }
    @Override protected void onPause() { VoiceController.pause(this); super.onPause(); }
    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request,permissions,results); VoiceController.permissionResult(this,request);
    }
    boolean handleVoiceVolumeKey(KeyEvent event) {
        if(!supportsVoice()) return false;
        int key=event.getKeyCode();
        if ((key!=KeyEvent.KEYCODE_VOLUME_UP && key!=KeyEvent.KEYCODE_VOLUME_DOWN) || event.getAction()!=KeyEvent.ACTION_DOWN || event.getRepeatCount()!=0) return false;
        if (volumeShortcut.press(key,event.getEventTime())) {
            VoiceController.toggle(this,key==KeyEvent.KEYCODE_VOLUME_UP ? VoiceCommands.COMMAND : VoiceCommands.TYPING); return true;
        }
        return false;
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event) { return handleVoiceVolumeKey(event) || super.dispatchKeyEvent(event); }
    protected boolean handleVoiceAction(String action) { return false; }

    protected boolean hitsVoiceControl(MotionEvent event) {
        View root=findViewById(android.R.id.content); if(root==null)return false;
        for(String tag:new String[]{"voice_fab","voice_review_panel","voice_floating_transcript"}) {
            View v=root.findViewWithTag(tag); if(v==null || !v.isShown())continue;
            int[] pos=new int[2];v.getLocationOnScreen(pos);
            if(event.getRawX()>=pos[0] && event.getRawX()<pos[0]+v.getWidth() && event.getRawY()>=pos[1] && event.getRawY()<pos[1]+v.getHeight())return true;
        }
        return false;
    }
    protected boolean supportsBottomSwipe() { return false; }
    protected void onBottomSwipe() { }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            startX = event.getX(); startY = event.getY();
            startHeight = getWindow().getDecorView().getHeight();
            intercepting = false;
            candidate = supportsBottomSwipe() && !hitsVoiceControl(event) && BottomSwipe.startsAtBottom(startY, startHeight);
            boolean handled = super.dispatchTouchEvent(event);
            return candidate || handled;
        }
        if (action == MotionEvent.ACTION_POINTER_DOWN) candidate = false;
        if (action == MotionEvent.ACTION_MOVE && candidate && !intercepting &&
                BottomSwipe.shouldIntercept(startX, startY, event.getX(), event.getY(), getResources().getDisplayMetrics().density)) {
            MotionEvent cancel = MotionEvent.obtain(event);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(cancel);
            cancel.recycle();
            intercepting = true;
        }
        if (intercepting) {
            if (action == MotionEvent.ACTION_UP) {
                boolean complete = candidate && BottomSwipe.completes(startX, startY, event.getX(), event.getY(), startHeight);
                candidate = false; intercepting = false;
                if (complete) onBottomSwipe();
            } else if (action == MotionEvent.ACTION_CANCEL) {
                candidate = false; intercepting = false;
            }
            return true;
        }
        boolean handled = super.dispatchTouchEvent(event);
        boolean wasCandidate = candidate;
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) candidate = false;
        return handled || wasCandidate;
    }
}
