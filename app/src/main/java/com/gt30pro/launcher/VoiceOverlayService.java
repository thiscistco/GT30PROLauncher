package com.gt30pro.launcher;

import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.ImageButton;
import android.widget.Toast;

/** Opt-in, non-microphone foreground service. Recording only starts from the
 * visible review activity after a deliberate tap or hold. */
public final class VoiceOverlayService extends Service {
    static final String START="com.gt30pro.launcher.OVERLAY_START", STOP="com.gt30pro.launcher.OVERLAY_STOP";
    private static final String CHANNEL="voice_overlay", PREFS="voice_overlay", ENABLED="enabled";
    private static final int ID=734;
    private static VoiceOverlayService instance;
    private static int startedActivities;
    private WindowManager windows;
    private ImageButton button;
    private WindowManager.LayoutParams buttonParams;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private VoiceMoveGesture gesture;
    private boolean holding,screenOff,receiverRegistered,foregroundReady;
    private int width,height,size;
    private float density,offsetX,offsetY,rawX,rawY;
    private VoiceEdgePosition original,current;
    private final Runnable permissionCheck=new Runnable() {
        @Override public void run() {
            if(!foregroundReady)return;
            syncVisibility();
            if(foregroundReady)handler.postDelayed(this,5000);
        }
    };
    private final Runnable tick=() -> { if(gesture!=null){gesture.advance(SystemClock.uptimeMillis());drain();} };
    private final BroadcastReceiver screenReceiver=new BroadcastReceiver() {
        @Override public void onReceive(Context context,Intent intent) {
            if(Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {screenOff=true;VoiceOverlayActivity.cancelActive();}
            else if(Intent.ACTION_USER_PRESENT.equals(intent.getAction()) || Intent.ACTION_SCREEN_ON.equals(intent.getAction()))screenOff=false;
            syncVisibility();
        }
    };
    static boolean running() { return instance!=null && instance.foregroundReady; }
    static void activityStarted() { startedActivities++; if(instance!=null)instance.syncVisibility(); }
    static void activityStopped() { startedActivities=Math.max(0,startedActivities-1); if(instance!=null)instance.syncVisibility(); }
    static boolean notificationsAllowed(Context c) {
        NotificationManager n=(NotificationManager)c.getSystemService(NOTIFICATION_SERVICE);
        return n!=null && n.areNotificationsEnabled() && (n.getNotificationChannel(CHANNEL)==null || n.getNotificationChannel(CHANNEL).getImportance()!=NotificationManager.IMPORTANCE_NONE) && (Build.VERSION.SDK_INT<33 || c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)==android.content.pm.PackageManager.PERMISSION_GRANTED);
    }
    @Override public void onCreate() {
        super.onCreate();instance=this;windows=(WindowManager)getSystemService(WINDOW_SERVICE);
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Tombol suara mengambang",NotificationManager.IMPORTANCE_LOW));
        IntentFilter filter=new IntentFilter();filter.addAction(Intent.ACTION_SCREEN_OFF);filter.addAction(Intent.ACTION_SCREEN_ON);filter.addAction(Intent.ACTION_USER_PRESENT);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(screenReceiver,filter,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(screenReceiver,filter);
        receiverRegistered=true;
    }
    private Notification notification() {
        Intent stop=new Intent(this,VoiceOverlayService.class).setAction(STOP);
        PendingIntent stopIntent=PendingIntent.getService(this,1,stop,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Intent settings=new Intent(this,LauncherSettingsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent open=PendingIntent.getActivity(this,1,settings,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.ic_voice_mic)
            .setContentTitle("Tombol suara mengambang aktif")
            .setContentText("Mikrofon mati sampai Anda mengaktifkan suara. Ketuk untuk membuka setelan.")
            .setContentIntent(open).setOngoing(true).addAction(new Notification.Action.Builder(null,"Sembunyikan tombol",stopIntent).build()).build();
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId) {
        if(intent==null || STOP.equals(intent.getAction())) { disable();return START_NOT_STICKY; }
        if(!START.equals(intent.getAction()) || !Settings.canDrawOverlays(this) || !notificationsAllowed(this)) { disable();return START_NOT_STICKY; }
        try {
            if(Build.VERSION.SDK_INT>=34)startForeground(ID,notification(),ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            else startForeground(ID,notification());
            foregroundReady=true;getSharedPreferences(PREFS,MODE_PRIVATE).edit().putBoolean(ENABLED,true).apply();
            syncVisibility();handler.removeCallbacks(permissionCheck);if(foregroundReady)handler.postDelayed(permissionCheck,5000);
        } catch(RuntimeException ex) { disable();Toast.makeText(this,"Tombol mengambang tidak dapat dimulai.",Toast.LENGTH_LONG).show(); }
        return START_NOT_STICKY;
    }
    private void disable() { foregroundReady=false;VoiceOverlayActivity.cancelActive();handler.removeCallbacks(permissionCheck);removeWindows();getSharedPreferences(PREFS,MODE_PRIVATE).edit().putBoolean(ENABLED,false).apply();stopSelf(); }
    private void dimensions() {
        DisplayMetrics m=new DisplayMetrics();windows.getDefaultDisplay().getMetrics(m);
        density=getResources().getDisplayMetrics().density;width=m.widthPixels;height=m.heightPixels;size=Math.round(76*SharedAppearance.iconScale(this)*density);
    }
    private boolean locked() {
        KeyguardManager km=(KeyguardManager)getSystemService(KEYGUARD_SERVICE);
        return screenOff || km==null || km.isDeviceLocked();
    }
    private void syncVisibility() {
        if(windows==null || !foregroundReady)return;
        if(!Settings.canDrawOverlays(this) || !notificationsAllowed(this)) { disable();return; }
        if((startedActivities>0 && !holding) || locked()) { removeWindows();return; }
        if(button==null)createWindows(); else {
            int oldWidth=width,oldHeight=height,oldSize=size;dimensions();
            // Permission checks must not snap an in-progress drag back to the saved position.
            if(width!=oldWidth || height!=oldHeight || size!=oldSize)apply(VoicePositionStore.read(this));
        }
    }
    private float marginX() { return Math.max(0,PageSwitchGeometry.voiceRight(width,density)+(76*density-size)/2f); }
    private float marginY() { return Math.max(0,PageSwitchGeometry.voiceBottom(width,density)+(76*density-size)/2f); }
    private WindowManager.LayoutParams params(int w,int h,int flags) {
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(w,h,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,flags,PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.LEFT;p.setTitle("GT30 tombol suara");return p;
    }
    private void createWindows() {
        dimensions();if(width<=0 || height<=0 || size<=0)return;
        AppUi ui=new AppUi(this,true);
        button=new ImageButton(this);button.setImageDrawable(new VoiceWaveDrawable(this,true));button.setColorFilter(ui.ink);
        int inset=Math.round((size-40f*SharedAppearance.iconScale(this)*density)/2f);button.setPadding(inset,inset,inset,inset);button.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        ui.soft(button,ui.control,false,38f*SharedAppearance.iconScale(this));button.setContentDescription("Suara. Ketuk atau tahan. Untuk pindah, ketuk, ketuk lagi dan tahan, lalu seret.");
        button.setOnClickListener(v -> launch(false));
        buttonParams=params(size,size,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        gesture=new VoiceMoveGesture(ViewConfiguration.getDoubleTapTimeout(),ViewConfiguration.getLongPressTimeout(),ViewConfiguration.get(this).getScaledDoubleTapSlop());
        installAccessibility();installTouch();
        try { windows.addView(button,buttonParams);apply(VoicePositionStore.read(this)); }
        catch(RuntimeException ex) { removeWindows();disable();Toast.makeText(this,"Izin tombol mengambang tidak tersedia.",Toast.LENGTH_LONG).show(); }
    }
    private void apply(VoiceEdgePosition position) {
        if(button==null || buttonParams==null || width<=0 || height<=0)return;
        VoiceEdgePosition.Point point=position==null ? new VoiceEdgePosition.Point(width-marginX()-size/2f,height-marginY()-size/2f) : position.center(width,height,size,marginX(),marginY());
        buttonParams.x=Math.round(point.x-size/2f);buttonParams.y=Math.round(point.y-size/2f);buttonParams.width=size;buttonParams.height=size;
        try { if(button.isAttachedToWindow())windows.updateViewLayout(button,buttonParams); }
        catch(RuntimeException ex) { removeWindows();disable(); }
    }
    private void installTouch() {
        button.setOnTouchListener((v,e) -> {
            rawX=e.getRawX();rawY=e.getRawY();
            switch(e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    handler.removeCallbacks(tick);offsetX=buttonParams.x+size/2f-rawX;offsetY=buttonParams.y+size/2f-rawY;
                    gesture.down(e.getEventTime(),rawX,rawY);drain();button.setPressed(true);handler.postDelayed(tick,ViewConfiguration.getLongPressTimeout()+1);return true;
                case MotionEvent.ACTION_MOVE:gesture.move(e.getEventTime(),rawX,rawY);drain();return true;
                case MotionEvent.ACTION_UP:
                    handler.removeCallbacks(tick);gesture.up(e.getEventTime(),rawX,rawY);drain();if(button!=null)button.setPressed(false);
                    handler.postDelayed(tick,ViewConfiguration.getDoubleTapTimeout()+1);return true;
                case MotionEvent.ACTION_POINTER_DOWN:case MotionEvent.ACTION_CANCEL:
                    handler.removeCallbacks(tick);gesture.cancel();drain();if(button!=null)button.setPressed(false);return true;
            }
            return true;
        });
    }
    private void drain() {
        VoiceMoveGesture.Action action;
        while(gesture!=null && (action=gesture.poll())!=null) switch(action) {
            case TAP:if(button!=null)button.performClick();break;
            case HOLD_START:
                if(!getSharedPreferences("voice_consent",MODE_PRIVATE).getBoolean("accepted",false) || checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this,"Ketuk sekali untuk memberikan izin, lalu tahan kembali.",Toast.LENGTH_LONG).show();break;
                }
                holding=true;launch(true);break;
            case HOLD_END:if(holding) {holding=false;VoiceOverlayActivity.releaseHold(false);syncVisibility();}break;
            case HOLD_CANCEL:if(holding) {holding=false;VoiceOverlayActivity.releaseHold(true);syncVisibility();}break;
            case DRAG_START:original=VoicePositionStore.read(this);if(button!=null)button.announceForAccessibility("Seret tombol suara di sepanjang tepi");break;
            case DRAG_MOVE:case DRAG_END:
                current=VoiceEdgePosition.nearest(rawX+offsetX,rawY+offsetY,width,height,size,marginX(),marginY());apply(current);
                if(action==VoiceMoveGesture.Action.DRAG_END){VoicePositionStore.write(this,current);if(button!=null)button.announceForAccessibility("Posisi tombol suara disimpan");}
                break;
            case DRAG_CANCEL:apply(original);break;
        }
    }
    private void launch(boolean hold) {
        if(locked())return;
        VoiceOverlayActivity.prepareHold(hold);
        try {startActivity(new Intent(this,VoiceOverlayActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS|Intent.FLAG_ACTIVITY_NO_ANIMATION).putExtra("hold",hold));}
        catch(RuntimeException ex) {VoiceOverlayActivity.releaseHold(true);Toast.makeText(this,"Buka launcher untuk menggunakan suara.",Toast.LENGTH_LONG).show();}
    }
    private void installAccessibility() {
        button.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            private static final int LEFT=0x00f00101,RIGHT=0x00f00102,TOP=0x00f00103,BOTTOM=0x00f00104;
            @Override public void onInitializeAccessibilityNodeInfo(View host,AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host,info);
                info.addAction(new AccessibilityNodeInfo.AccessibilityAction(LEFT,"Pindahkan suara ke kiri"));info.addAction(new AccessibilityNodeInfo.AccessibilityAction(RIGHT,"Pindahkan suara ke kanan"));
                info.addAction(new AccessibilityNodeInfo.AccessibilityAction(TOP,"Pindahkan suara ke atas"));info.addAction(new AccessibilityNodeInfo.AccessibilityAction(BOTTOM,"Pindahkan suara ke bawah"));
            }
            @Override public boolean performAccessibilityAction(View host,int action,Bundle args) {
                VoiceEdgePosition.Edge edge=action==LEFT?VoiceEdgePosition.Edge.LEFT:action==RIGHT?VoiceEdgePosition.Edge.RIGHT:action==TOP?VoiceEdgePosition.Edge.TOP:action==BOTTOM?VoiceEdgePosition.Edge.BOTTOM:null;
                if(edge==null)return super.performAccessibilityAction(host,action,args);
                VoiceEdgePosition next=new VoiceEdgePosition(edge,.5f);VoicePositionStore.write(VoiceOverlayService.this,next);apply(next);host.announceForAccessibility("Posisi tombol suara disimpan");return true;
            }
        });
    }
    private void removeWindows() {
        if(holding) {holding=false;VoiceOverlayActivity.releaseHold(true);}
        handler.removeCallbacks(tick);
        if(button!=null) {try {if(button.isAttachedToWindow())windows.removeViewImmediate(button);}catch(RuntimeException ignored){}button=null;}
        buttonParams=null;gesture=null;
    }
    @Override public void onConfigurationChanged(Configuration config) { super.onConfigurationChanged(config);removeWindows();handler.post(this::syncVisibility); }
    @Override public void onDestroy() {
        foregroundReady=false;handler.removeCallbacksAndMessages(null);removeWindows();if(receiverRegistered)unregisterReceiver(screenReceiver);
        getSharedPreferences(PREFS,MODE_PRIVATE).edit().putBoolean(ENABLED,false).apply();instance=null;super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
