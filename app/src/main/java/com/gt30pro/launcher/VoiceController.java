package com.gt30pro.launcher;

import android.Manifest;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.text.Editable;
import android.text.InputType;
import android.view.View;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.util.WeakHashMap;

/** UI bridge: microphone control and foreground-only safe operations. */
final class VoiceController {
    static final int AUDIO_PERMISSION=713;
    private static final float SHARED_VOICE_SIZE_DP=76f;
    private static boolean sharedPage(Context c) { return c instanceof BottomSwipeActivity; }
    // The shared voice control uses the same chosen size on every page.
    private static float voiceScale(Context c) { return SharedAppearance.iconScale(c); }
    private static WeakReference<BottomSwipeActivity> active=new WeakReference<>(null);
    private static WeakReference<Dialog> dialog=new WeakReference<>(null);
    private static WeakReference<BottomSwipeActivity> dialogOwner=new WeakReference<>(null);
    private static int pendingMode=VoiceCommands.OFF;
    private static int wavePhase;
    private static boolean startingCombined;
    private static WeakReference<BottomSwipeActivity> authorizedOwner=new WeakReference<>(null);
    private static int authorizedMode=VoiceCommands.OFF;
    private static WeakReference<BottomSwipeActivity> heldOwner=new WeakReference<>(null);
    private static final WeakHashMap<TextView,Boolean> transcripts=new WeakHashMap<>();
    private static final WeakHashMap<TextView,WeakReference<ImageView>> transcriptRobots=new WeakHashMap<>();
    private static final WeakHashMap<ImageButton,Runnable> movementCancels=new WeakHashMap<>();
    private static final WeakHashMap<View,Boolean> panelGrowsDown=new WeakHashMap<>();
    private static final WeakHashMap<TextView,Boolean> transcriptOnRight=new WeakHashMap<>();
    private static final WeakHashMap<TextView,Float> transcriptPivot=new WeakHashMap<>();
    private static final WeakHashMap<View,Float> panelProgress=new WeakHashMap<>();
    private static final WeakHashMap<View,android.animation.ValueAnimator> panelAnimations=new WeakHashMap<>();
    private static final WeakHashMap<View,Boolean> reviewPanelStates=new WeakHashMap<>();
    private static final WeakHashMap<View,WeakReference<ImageButton>> reviewPanels=new WeakHashMap<>();
    private static final WeakHashMap<View,WeakReference<FrameLayout>> reviewDialogFrames=new WeakHashMap<>();
    private static final WeakHashMap<ImageView,Boolean> reviewWaves=new WeakHashMap<>();
    private static WeakReference<BottomSwipeActivity> reviewOwner=new WeakReference<>(null);
    private static WeakReference<Dialog> reviewDialog=new WeakReference<>(null);
    private static boolean reviewStartedInDialog;
    private static WeakReference<EditText> reviewTextTarget=new WeakReference<>(null);
    private static boolean reviewHadTextTarget;
    private static String transcript="";
    private static boolean finalVisible;
    private static int transcriptGeneration;
    // Weak keys avoid retaining destroyed pages or calendar headers after re-rendering.
    private static final WeakHashMap<ImageButton,Integer> buttons=new WeakHashMap<>();
    static void resume(BottomSwipeActivity activity) {
        active=new WeakReference<>(activity);
        if(dialogOwner.get()!=activity) { dialog.clear(); dialogOwner.clear(); }
        updateTranscripts();
        activity.getWindow().getDecorView().post(() -> windowFocusChanged(activity,true));
    }
    static void windowFocusChanged(BottomSwipeActivity activity,boolean focused) {
        if(!focused || authorizedOwner.get()!=activity || active.get()!=activity || activity.isFinishing() || !activity.getWindow().getDecorView().hasWindowFocus())return;
        int mode=authorizedMode;authorizedMode=VoiceCommands.OFF;authorizedOwner.clear();
        if(mode!=VoiceCommands.OFF)start(activity,mode);
    }
    static void clearAuthorizedStart(BottomSwipeActivity activity) {
        if(authorizedOwner.get()==activity) {authorizedOwner.clear();authorizedMode=VoiceCommands.OFF;}
    }
    private static void startWhenFocused(BottomSwipeActivity activity,int mode) {
        authorizedOwner=new WeakReference<>(activity);authorizedMode=mode;
        activity.getWindow().getDecorView().post(() -> windowFocusChanged(activity,true));
    }
    static void pause(BottomSwipeActivity activity) {
        for(java.util.Map.Entry<ImageButton,Runnable> e:movementCancels.entrySet()) if(e.getKey().getContext()==activity) e.getValue().run();
        if (heldOwner.get()==activity) heldOwner.clear();
        if (reviewOwner.get()==activity && (VoiceService.mode==VoiceCommands.COMBINED || startingCombined)) stop(activity);
        if (active.get()==activity) { active.clear(); clearTranscript(); resetWave(); }
    }
    static void watchDialog(BottomSwipeActivity activity, Dialog value) {
        dialogOwner=new WeakReference<>(activity); dialog=new WeakReference<>(value);
        value.setOnKeyListener((d, code, event) -> activity.handleVoiceVolumeKey(event));
    }
    static ImageButton button(BottomSwipeActivity a, int color) {
        ImageButton b=new ImageButton(a);
        b.setImageDrawable(new VoiceWaveDrawable(a,sharedPage(a)));
        b.setScaleType(ImageView.ScaleType.FIT_CENTER);
        boolean largePage=sharedPage(a);
        int padding=Math.round((largePage?(SHARED_VOICE_SIZE_DP-40f)*voiceScale(a)/2f:12f)*a.getResources().getDisplayMetrics().density);
        b.setPadding(padding,padding,padding,padding);
        if(largePage) b.addOnLayoutChangeListener((v,l,t,r,bottom,ol,ot,oright,ob) -> {
            int side=Math.min(r-l,bottom-t);
            int inset=Math.max(0,Math.round((side-side*(40f/SHARED_VOICE_SIZE_DP))/2f));
            if(v.getPaddingLeft()!=inset) v.setPadding(inset,inset,inset,inset);
        });
        {
            b.setOnClickListener(v -> { if(VoiceService.mode!=VoiceCommands.OFF || startingCombined) stop(a); else { startingCombined=true; start(a,VoiceCommands.COMBINED); } });
            final boolean[] held={false}, inside={false}, owned={false};
            Runnable begin=() -> {
                if(!inside[0]) return;
                held[0]=true;
                if(VoiceService.mode==VoiceCommands.OFF && !startingCombined) {
                    if (!readyForHold(a)) { Toast.makeText(a,"Ketuk tombol sekali untuk memberikan izin, lalu tahan kembali.",Toast.LENGTH_LONG).show(); return; }
                    owned[0]=true; heldOwner=new WeakReference<>(a); startingCombined=true; start(a,VoiceCommands.COMBINED);
                }
            };
            b.setOnTouchListener((v,event) -> {
                switch(event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        inside[0]=true; held[0]=false; owned[0]=false; b.setPressed(true);
                        b.postDelayed(begin,ViewConfiguration.getLongPressTimeout()); return true;
                    case MotionEvent.ACTION_MOVE:
                        float slop=ViewConfiguration.get(a).getScaledTouchSlop();
                        if(event.getX() < -slop || event.getY() < -slop || event.getX()>b.getWidth()+slop || event.getY()>b.getHeight()+slop) {
                            inside[0]=false; b.removeCallbacks(begin); b.setPressed(false);
                            if(owned[0]) { owned[0]=false; if(heldOwner.get()==a) { heldOwner.clear(); stop(a); } }
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        b.removeCallbacks(begin); b.setPressed(false);
                        if(owned[0]) { owned[0]=false; if(heldOwner.get()==a) { heldOwner.clear(); if(event.getActionMasked()==MotionEvent.ACTION_UP && inside[0]) finishHold(a); else stop(a); } }
                        else if(event.getActionMasked()==MotionEvent.ACTION_UP && inside[0] && !held[0]) b.performClick();
                        inside[0]=false; return true;
                }
                return true;
            });
        }
        setButtonColor(b,color); return b;
    }
    /** One floating control on each launcher-owned page. */
    static void attachFloatingButton(BottomSwipeActivity a) {
        android.widget.FrameLayout content=a.findViewById(android.R.id.content);
        if (content==null) return;
        boolean largePage=sharedPage(a);
        int size=Math.round((largePage?SHARED_VOICE_SIZE_DP*voiceScale(a):56f)*a.getResources().getDisplayMetrics().density);
        ImageButton existing=content.findViewWithTag("voice_fab");
        if(existing!=null) {
            updateFloatingSize(a,content,existing,size);refreshFloatingPalette(a);
            content.post(() -> { VoiceEdgePosition saved=VoicePositionStore.read(a);if(saved!=null && existing.isAttachedToWindow())positionAtEdge(a,content,existing,saved); });
            return;
        }
        ImageButton button=button(a,new AppUi(a,true).ink); button.setTag("voice_fab");
        int margin=Math.round(16*a.getResources().getDisplayMetrics().density);
        android.widget.FrameLayout.LayoutParams params=new android.widget.FrameLayout.LayoutParams(size,size,android.view.Gravity.BOTTOM|android.view.Gravity.RIGHT);
        params.rightMargin=margin; params.bottomMargin=margin;
        content.addView(button,params);
        attachTranscript(a,content,button);
        installMoveGesture(a,content,button);
        // Match preview CSS pixels to the actual width of the home design, across densities.
        Runnable updatePosition=() -> {
            if(content.getWidth()<=0) return;
            float cssPixel=(content.getWidth()/70.9f)*25.4f/96f;
            int shifted=margin+Math.round(10f*cssPixel);
            android.widget.FrameLayout.LayoutParams p=(android.widget.FrameLayout.LayoutParams)button.getLayoutParams();
            int centerShift=largePage ? Math.round((Math.round(SHARED_VOICE_SIZE_DP*a.getResources().getDisplayMetrics().density)-p.width)/2f) : 0;
            VoiceEdgePosition saved=VoicePositionStore.read(a);
            if(saved!=null) { positionAtEdge(a,content,button,saved); return; }
            int right=largePage ? PageSwitchGeometry.voiceRight(content.getWidth(),a.getResources().getDisplayMetrics().density)+centerShift : shifted;
            int bottom=largePage ? PageSwitchGeometry.voiceBottom(content.getWidth(),a.getResources().getDisplayMetrics().density)+centerShift : shifted;
            if(p.rightMargin!=right || p.bottomMargin!=bottom) { p.rightMargin=right; p.bottomMargin=bottom; button.setLayoutParams(p); }
        };
        content.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,oright,ob) -> { if(r-l!=oright-ol || b-t!=ob-ot) updatePosition.run(); });
        content.post(updatePosition);
    }
    private static float edgeMarginX(BottomSwipeActivity a,FrameLayout root,int size) {
        float density=a.getResources().getDisplayMetrics().density;
        return Math.max(0,PageSwitchGeometry.voiceRight(root.getWidth(),density)+(76f*density-size)/2f);
    }
    private static float edgeMarginY(BottomSwipeActivity a,FrameLayout root,int size) {
        float density=a.getResources().getDisplayMetrics().density;
        return Math.max(0,PageSwitchGeometry.voiceBottom(root.getWidth(),density)+(76f*density-size)/2f);
    }
    private static void positionAtEdge(BottomSwipeActivity a,FrameLayout root,ImageButton button,VoiceEdgePosition edge) {
        FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)button.getLayoutParams();
        VoiceEdgePosition.Point center=edge.center(root.getWidth(),root.getHeight(),p.width,edgeMarginX(a,root,p.width),edgeMarginY(a,root,p.width));
        int right=Math.round(root.getWidth()-center.x-p.width/2f), bottom=Math.round(root.getHeight()-center.y-p.height/2f);
        if(p.rightMargin!=right || p.bottomMargin!=bottom) { p.rightMargin=right; p.bottomMargin=bottom; button.setLayoutParams(p); }
    }
    /** Delay a single tap until the second-tap window closes: dragging must
        never start the microphone. Keyboard/accessibility click remains direct. */
    private static void installMoveGesture(BottomSwipeActivity a,FrameLayout root,ImageButton button) {
        int doubleMs=ViewConfiguration.getDoubleTapTimeout(), holdMs=ViewConfiguration.getLongPressTimeout();
        VoiceMoveGesture gesture=new VoiceMoveGesture(doubleMs,holdMs,ViewConfiguration.get(a).getScaledDoubleTapSlop());
        final float[] pointer={0,0,0,0}; final boolean[] owned={false};
        final VoiceEdgePosition[] origin={null},current={null};
        Runnable drain=() -> {
            VoiceMoveGesture.Action action;
            while((action=gesture.poll())!=null) switch(action) {
                case TAP:
                    if(active.get()==a && button.isAttachedToWindow()) button.performClick(); break;
                case HOLD_START:
                    if(VoiceService.mode==VoiceCommands.OFF && !startingCombined && active.get()==a) {
                        if(!readyForHold(a)) { Toast.makeText(a,"Ketuk tombol sekali untuk memberikan izin, lalu tahan kembali.",Toast.LENGTH_LONG).show(); break; }
                        owned[0]=true; heldOwner=new WeakReference<>(a); startingCombined=true; start(a,VoiceCommands.COMBINED);
                    } break;
                case HOLD_END:
                    if(owned[0] && heldOwner.get()==a) { heldOwner.clear(); finishHold(a); } owned[0]=false; break;
                case HOLD_CANCEL:
                    if(owned[0] && heldOwner.get()==a) { heldOwner.clear(); stop(a); } owned[0]=false; break;
                case DRAG_START: origin[0]=VoicePositionStore.read(a); button.announceForAccessibility("Pindahkan tombol suara di sepanjang tepi layar"); break;
                case DRAG_MOVE:
                case DRAG_END:
                    int[] location=new int[2]; root.getLocationOnScreen(location);
                    FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)button.getLayoutParams();
                    current[0]=VoiceEdgePosition.nearest(pointer[0]-location[0]+pointer[2],pointer[1]-location[1]+pointer[3],root.getWidth(),root.getHeight(),lp.width,edgeMarginX(a,root,lp.width),edgeMarginY(a,root,lp.width));
                    positionAtEdge(a,root,button,current[0]);
                    if(action==VoiceMoveGesture.Action.DRAG_END) { VoicePositionStore.write(a,current[0]); button.announceForAccessibility("Posisi tombol suara disimpan"); }
                    break;
                case DRAG_CANCEL:
                    if(origin[0]!=null) positionAtEdge(a,root,button,origin[0]);
                    else { FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)button.getLayoutParams(); p.rightMargin=Math.round(edgeMarginX(a,root,p.width));p.bottomMargin=Math.round(edgeMarginY(a,root,p.width));button.setLayoutParams(p); }
                    break;
            }
        };
        Runnable tick=() -> { gesture.advance(android.os.SystemClock.uptimeMillis()); drain.run(); };
        button.setOnTouchListener((v,e) -> {
            pointer[0]=e.getRawX();pointer[1]=e.getRawY();
            switch(e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    button.removeCallbacks(tick);int[] bp=new int[2];button.getLocationOnScreen(bp);
                    pointer[2]=bp[0]+button.getWidth()/2f-pointer[0];pointer[3]=bp[1]+button.getHeight()/2f-pointer[1];
                    owned[0]=false;gesture.down(e.getEventTime(),pointer[0],pointer[1]);drain.run();button.setPressed(true);button.postDelayed(tick,holdMs+1);return true;
                case MotionEvent.ACTION_MOVE: gesture.move(e.getEventTime(),pointer[0],pointer[1]);drain.run();return true;
                case MotionEvent.ACTION_UP:
                    button.removeCallbacks(tick);gesture.up(e.getEventTime(),pointer[0],pointer[1]);drain.run();button.setPressed(false);button.postDelayed(tick,doubleMs+1);return true;
                case MotionEvent.ACTION_POINTER_DOWN:
                case MotionEvent.ACTION_CANCEL:
                    button.removeCallbacks(tick);gesture.cancel();drain.run();button.setPressed(false);return true;
            }
            return true;
        });
        Runnable cancelMove=() -> { button.removeCallbacks(tick);gesture.cancel();drain.run();button.setPressed(false); };
        movementCancels.put(button,cancelMove);
        button.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            private static final int LEFT=0x00f00101, RIGHT=0x00f00102, TOP=0x00f00103, BOTTOM=0x00f00104;
            @Override public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host,info);
                info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(LEFT,"Pindahkan tombol suara ke kiri"));
                info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(RIGHT,"Pindahkan tombol suara ke kanan"));
                info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(TOP,"Pindahkan tombol suara ke atas"));
                info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(BOTTOM,"Pindahkan tombol suara ke bawah"));
            }
            @Override public boolean performAccessibilityAction(View host,int action,android.os.Bundle args) {
                VoiceEdgePosition.Edge edge=action==LEFT?VoiceEdgePosition.Edge.LEFT:action==RIGHT?VoiceEdgePosition.Edge.RIGHT:action==TOP?VoiceEdgePosition.Edge.TOP:action==BOTTOM?VoiceEdgePosition.Edge.BOTTOM:null;
                if(edge==null)return super.performAccessibilityAction(host,action,args);
                VoiceEdgePosition result=new VoiceEdgePosition(edge,.5f);VoicePositionStore.write(a,result);positionAtEdge(a,root,button,result);
                button.announceForAccessibility("Posisi tombol suara disimpan");return true;
            }
        });
        button.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            public void onViewAttachedToWindow(View v) { }
            public void onViewDetachedFromWindow(View v) { cancelMove.run(); }
        });
    }
    /** Refresh the visual size after returning from settings without recreating an
        activity (and therefore without destroying unsaved module contents). */
    private static void updateFloatingSize(BottomSwipeActivity a,FrameLayout root,ImageButton button,int size) {
        FrameLayout.LayoutParams bp=(FrameLayout.LayoutParams)button.getLayoutParams();
        if(bp.width==size && bp.height==size) return;
        int centerShift=Math.round((bp.width-size)/2f);
        bp.rightMargin+=centerShift; bp.bottomMargin+=centerShift; bp.width=size; bp.height=size; button.setLayoutParams(bp);
        setButtonColor(button,new AppUi(a,true).ink);
        float density=a.getResources().getDisplayMetrics().density;
        int inset=Math.max(0,Math.round((size-40f*voiceScale(a)*density)/2f));
        LinearLayout panel=root.findViewWithTag("voice_review_panel");
        if(panel!=null) {
            AppUi ui=new AppUi(a,true);
            panel.setBackground(joinedSurface(a,true,false,(size+Math.round(8*density))/2f));
            for(int i=0;i<panel.getChildCount();i++) {
                View child=panel.getChildAt(i); LinearLayout.LayoutParams cp=(LinearLayout.LayoutParams)child.getLayoutParams();
                cp.width=size; cp.height=size; child.setLayoutParams(cp); child.setPadding(inset,inset,inset,inset);
                if(child instanceof ImageButton) ui.soft(child,ui.control,false,(size/density)/2f);
            }
        }
        TextView text=root.findViewWithTag("voice_floating_transcript");
        if(text!=null) {
            text.setTextSize(18*voiceScale(a)); text.setMinHeight(size);
            transcriptOnRight.remove(text); // Rebuild joined corners at the new size on layout.
        }
    }
    /** Refresh the shared voice palette when the system or launcher theme changes. */
    static void refreshFloatingPalette(BottomSwipeActivity activity) {
        FrameLayout root=activity.findViewById(android.R.id.content);if(root==null)return;
        ImageButton button=root.findViewWithTag("voice_fab");if(button==null)return;
        AppUi ui=new AppUi(activity,true);float density=activity.getResources().getDisplayMetrics().density;
        int size=((FrameLayout.LayoutParams)button.getLayoutParams()).width,diameter=size+Math.round(8*density);
        setButtonColor(button,ui.ink);
        LinearLayout panel=root.findViewWithTag("voice_review_panel");TextView text=root.findViewWithTag("voice_floating_transcript");
        if(panel!=null) {
            boolean opened=Boolean.TRUE.equals(reviewPanelStates.get(panel)) && text!=null && text.getScaleX()>=.999f;
            if(opened)panel.setBackgroundColor(android.graphics.Color.TRANSPARENT);else panel.setBackground(joinedSurface(activity,true,false,diameter/2f));
            ImageButton yes=panel.findViewWithTag("voice_review_yes"),no=panel.findViewWithTag("voice_review_no");ImageView wave=panel.findViewWithTag("voice_review_wave");
            if(yes!=null) {yes.setColorFilter(ui.dark?0xFF9BCDA8:0xFF466D51);ui.soft(yes,ui.control,false,size/density/2f);}
            if(no!=null) {no.setColorFilter(ui.dark?0xFFE7A5A5:0xFF9A5151);ui.soft(no,ui.control,false,size/density/2f);}
            if(wave!=null)wave.setColorFilter(ui.ink);
        }
        if(text!=null) {text.setTextColor(ui.ink);text.setBackground(joinedSurface(activity,false,Boolean.TRUE.equals(transcriptOnRight.get(text)),size/2f));}
    }
    static void setButtonColor(ImageButton b,int color) { buttons.put(b,color); updateButton(b,color); }
    static void refreshButtons() {
        startingCombined=false; updateTranscripts(); updateReviewPanels();
        VoiceOverlayActivity.voiceStateChanged(VoiceService.mode);
        for (java.util.Map.Entry<ImageButton,Integer> entry : buttons.entrySet()) updateButton(entry.getKey(),entry.getValue());
    }
    static void voiceLevel(float rms) {
        BottomSwipeActivity foreground=active.get();
        if (foreground==null || VoiceService.mode==VoiceCommands.OFF) return;
        int phase=wavePhase++ & 1023;
        for (ImageView w : reviewWaves.keySet()) {
            if(w.getContext()==foreground && w.isShown() && w.getDrawable() instanceof VoiceWaveDrawable)
                ((VoiceWaveDrawable)w.getDrawable()).setLevel(rms,phase);
        }
        for (ImageButton b : buttons.keySet()) {
            if (b.getContext()==foreground && b.isShown() && b.getWindowVisibility()==View.VISIBLE && b.getDrawable() instanceof VoiceWaveDrawable)
                ((VoiceWaveDrawable)b.getDrawable()).setLevel(rms,phase);
        }
    }
    static void resetWave() {
        for (ImageButton b : buttons.keySet()) if (b.getDrawable() instanceof VoiceWaveDrawable) ((VoiceWaveDrawable)b.getDrawable()).reset();
        for (ImageView w : reviewWaves.keySet()) if(w.getDrawable() instanceof VoiceWaveDrawable) ((VoiceWaveDrawable)w.getDrawable()).reset();
    }
    private static void updateButton(ImageButton b,int color) {
        int mode=VoiceService.mode;
        boolean lightInk=android.graphics.Color.red(color)+android.graphics.Color.green(color)+android.graphics.Color.blue(color)>420;
        int tint=(mode==VoiceCommands.COMMAND || mode==VoiceCommands.COMBINED) ? (lightInk ? 0xFFFFB000 : 0xFF9F3D12)
                : mode==VoiceCommands.TYPING ? (lightInk ? 0xFFFF625A : 0xFFA92A1D) : color;
        b.setColorFilter(tint);
        AppUi ui=new AppUi(b.getContext(),false);
        if(sharedPage(b.getContext())) {AppUi shared=new AppUi(b.getContext(),true);shared.soft(b,shared.control,false,SHARED_VOICE_SIZE_DP*voiceScale(b.getContext())/2f);}
        else ui.soft(b,ui.control,false,36);
        b.setSelected(mode!=VoiceCommands.OFF);
        String label=mode!=VoiceCommands.OFF ? "Hentikan suara" : "Aktifkan suara";
        String state=mode==VoiceCommands.TYPING ? ". Mode mengetik aktif" : "";
        b.setContentDescription(label+state+". Ketuk atau tahan, lalu setujui atau batalkan. Untuk memindahkan, ketuk, ketuk lagi dan tahan, lalu seret. Tindakan aksesibilitas juga tersedia.");
        b.setTooltipText(label);
    }
    private static AlertDialog.Builder voiceDialog(BottomSwipeActivity a) {
        return a instanceof MainActivity ? new AlertDialog.Builder(a) : new AppUi(a).dialog(a);
    }
    static void menu(BottomSwipeActivity a) {
        String mode=VoiceService.mode==VoiceCommands.COMMAND ? "Perintah" : VoiceService.mode==VoiceCommands.TYPING ? "Ketik" : "Tidak aktif";
        voiceDialog(a).setTitle("Kontrol suara · " + mode)
            .setMessage("Pendengaran berlanjut di latar belakang sampai dihentikan. Suara dapat dikirim ke penyedia pengenalan perangkat. Ucapkan yo, kalender, atau set untuk perintah; ketik untuk mendikte. Volume naik dua kali: perintah; turun dua kali: ketik.")
            .setItems(new String[]{"Mulai perintah · yo", "Mulai mengetik · ketik", "Hentikan suara"}, (d,which) -> {
                if (which==2) stop(a); else start(a, which==0 ? VoiceCommands.COMMAND : VoiceCommands.TYPING);
            }).setNegativeButton("Batal",null).show();
    }
    static void toggle(BottomSwipeActivity a, int mode) {
        if (VoiceService.mode==mode) stop(a); else start(a,mode);
    }
    static void startOverlayCombined(VoiceOverlayActivity activity) {
        startingCombined=true;start(activity,VoiceCommands.COMBINED);
    }
    static void start(BottomSwipeActivity a, int mode) {
        if(a instanceof VoiceOverlayActivity && ((VoiceOverlayActivity)a).holdWasReleased()) { startingCombined=false;a.finish();return; }
        if (!a.getSharedPreferences("voice_consent",Context.MODE_PRIVATE).getBoolean("accepted",false)) {
            startingCombined=false;
            voiceDialog(a).setTitle("Aktifkan mikrofon?")
                .setMessage("Mikrofon akan mendengarkan berulang kali, termasuk di latar belakang, sampai dihentikan atau Android menghentikannya. Suara dapat dikirim ke penyedia pengenalan suara perangkat. Notifikasi berisi tombol Hentikan. Dikte hanya di kolom launcher dan aplikasi bawaannya. Pengenalan pemilik belum tersedia: suara orang lain juga dapat menjalankan perintah.")
                .setNegativeButton("Batal",(d,w) -> { if(a instanceof VoiceOverlayActivity)a.finish(); }).setOnCancelListener(d -> { if(a instanceof VoiceOverlayActivity)a.finish(); }).setPositiveButton("Lanjutkan",(d,w) -> {
                    a.getSharedPreferences("voice_consent",Context.MODE_PRIVATE).edit().putBoolean("accepted",true).apply();
                    if(a instanceof VoiceOverlayActivity) ((VoiceOverlayActivity)a).resumeAuthorizedStart(); else startWhenFocused(a,mode);
                }).show();
            return;
        }
        boolean audio=a.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED;
        boolean notification=Build.VERSION.SDK_INT<33 || a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;
        if (!audio || !notification) {
            startingCombined=false; pendingMode=mode;
            if (Build.VERSION.SDK_INT>=33 && !notification && !audio) a.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO,Manifest.permission.POST_NOTIFICATIONS},AUDIO_PERMISSION);
            else a.requestPermissions(new String[]{audio ? Manifest.permission.POST_NOTIFICATIONS : Manifest.permission.RECORD_AUDIO},AUDIO_PERMISSION);
            return;
        }
        android.app.NotificationManager nm=(android.app.NotificationManager)a.getSystemService(Context.NOTIFICATION_SERVICE);
        android.app.NotificationChannel channel=nm.getNotificationChannel("voice_listening");
        if (!nm.areNotificationsEnabled() || (channel!=null && channel.getImportance()==android.app.NotificationManager.IMPORTANCE_NONE)) {
            startingCombined=false; Toast.makeText(a,"Aktifkan notifikasi launcher di setelan agar tombol Hentikan tersedia.",Toast.LENGTH_LONG).show(); if(a instanceof VoiceOverlayActivity)a.finish(); return;
        }
        if(mode==VoiceCommands.COMBINED) {
            reviewOwner=new WeakReference<>(a); Dialog visible=dialog.get();
            reviewStartedInDialog=visible!=null && visible.isShowing() && visible.getWindow()!=null && visible.getWindow().getDecorView().hasWindowFocus();
            reviewDialog=new WeakReference<>(reviewStartedInDialog ? visible : null);
            EditText field=focusedText(a); reviewHadTextTarget=field!=null; reviewTextTarget=new WeakReference<>(field);
        }
        try {
            Intent i=new Intent(a,VoiceService.class).setAction(VoiceService.ACTION_START).putExtra("mode",mode);
            a.startForegroundService(i);
        } catch (RuntimeException e) { startingCombined=false; Toast.makeText(a,"Suara tidak dapat dimulai. Coba saat launcher terbuka.",Toast.LENGTH_LONG).show(); if(a instanceof VoiceOverlayActivity)a.finish(); }
    }
    static void permissionResult(BottomSwipeActivity a, int requestCode) {
        if (requestCode!=AUDIO_PERMISSION) return;
        int requested=pendingMode; pendingMode=VoiceCommands.OFF;
        boolean audio=a.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED;
        boolean notification=Build.VERSION.SDK_INT<33 || a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;
        if (requested!=VoiceCommands.OFF && audio && notification) {
            if(a instanceof VoiceOverlayActivity) ((VoiceOverlayActivity)a).resumeAuthorizedStart(); else startWhenFocused(a,requested);
        }
        else { Toast.makeText(a,"Izin mikrofon dan notifikasi diperlukan. Aktifkan di setelan aplikasi.",Toast.LENGTH_LONG).show(); if(a instanceof VoiceOverlayActivity)a.finish(); }
    }
    static void stop(Context c) { startingCombined=false; heldOwner.clear(); reviewOwner.clear(); reviewDialog.clear(); reviewStartedInDialog=false; reviewHadTextTarget=false; reviewTextTarget.clear(); clearTranscript(); c.stopService(new Intent(c,VoiceService.class)); }
    static void cancelReviewForDialog(BottomSwipeActivity a,Dialog d) {
        if(reviewOwner.get()==a && reviewStartedInDialog && reviewDialog.get()==d) stop(a);
    }
    static boolean reviewValid(Context c) {
        BottomSwipeActivity a=reviewOwner.get(); if(a==null || active.get()!=a || !foregroundUnlocked(c)) return false;
        Dialog d=reviewDialog.get();
        if(reviewStartedInDialog) return d!=null && d==dialog.get() && d.isShowing() && d.getWindow()!=null && d.getWindow().getDecorView().hasWindowFocus();
        return a.getWindow().getDecorView().hasWindowFocus();
    }
    private static void approve(BottomSwipeActivity a) {
        if(VoiceService.mode!=VoiceCommands.COMBINED || !reviewValid(a)) { stop(a); return; }
        try { a.startService(new Intent(a,VoiceService.class).setAction(VoiceService.ACTION_APPROVE)); }
        catch(RuntimeException e) { stop(a); Toast.makeText(a,"Suara tidak dapat diselesaikan.",Toast.LENGTH_SHORT).show(); }
    }
    static void finishHold(Context c) {
        startingCombined=false;
        try { c.startService(new Intent(c,VoiceService.class).setAction(VoiceService.ACTION_FINISH)); }
        catch(RuntimeException ex) { stop(c); }
    }
    private static boolean readyForHold(BottomSwipeActivity a) {
        return a.getSharedPreferences("voice_consent",Context.MODE_PRIVATE).getBoolean("accepted",false)
            && a.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED
            && (Build.VERSION.SDK_INT<33 || a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED);
    }
    private static TextView transcriptView(Context context) {
        TextView t=new TextView(context); AppUi ui=new AppUi(context,true);
        t.setTypeface(android.graphics.Typeface.createFromAsset(context.getAssets(),"fonts/Doto.ttf"));
        t.setTextColor(ui.ink); t.setTextSize(13); t.setPadding(ui.dp(context,12),ui.dp(context,8),ui.dp(context,12),ui.dp(context,8));
        t.setMaxLines(1500); t.setMovementMethod(new android.text.method.ScrollingMovementMethod()); ui.soft(t,ui.control,false,12);
        t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES); t.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        t.setVisibility(View.GONE); transcripts.put(t,Boolean.FALSE);
        t.addOnLayoutChangeListener((v,l,top,r,b,ol,ot,oright,ob) -> v.setPivotX(transcriptPivot.containsKey(t)?transcriptPivot.get(t):r-l));
        return t;
    }
    /** Window overlay is decorative and never intercepts touches. */
    private static void installRobot(TextView text) {
        text.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            ImageView robot; ViewGroup root; android.view.ViewTreeObserver.OnPreDrawListener position;
            public void onViewAttachedToWindow(View view) {
                if(!(view.getRootView() instanceof ViewGroup))return;
                root=(ViewGroup)view.getRootView();
                robot=new VoiceRobotView(view.getContext());
                robot.setScaleType(ImageView.ScaleType.FIT_CENTER);robot.setClickable(false);robot.setFocusable(false);
                robot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);robot.setVisibility(View.GONE);
                root.getOverlay().add(robot);transcriptRobots.put(text,new WeakReference<>(robot));
                position=() -> {
                    if(robot==null || root==null || !view.isAttachedToWindow())return true;
                    ((VoiceRobotView)robot).syncMotion();
                    int[] p=new int[2],r=new int[2];view.getLocationOnScreen(p);root.getLocationOnScreen(r);
                    VoiceRobotLayout g=VoiceRobotLayout.calculate(root.getWidth(),root.getHeight(),p[0]-r[0],p[1]-r[1],view.getWidth(),view.getHeight(),view.getResources().getDisplayMetrics().density);
                    if(robot.getLeft()!=g.left || robot.getTop()!=g.top || robot.getWidth()!=g.width || robot.getHeight()!=g.height)
                        robot.layout(g.left,g.top,g.left+g.width,g.top+g.height);
                    return true;
                };
                root.getViewTreeObserver().addOnPreDrawListener(position);
            }
            public void onViewDetachedFromWindow(View view) {
                if(root!=null && position!=null && root.getViewTreeObserver().isAlive())root.getViewTreeObserver().removeOnPreDrawListener(position);
                if(robot!=null)((VoiceRobotView)robot).stopMotion();
                if(root!=null && robot!=null)root.getOverlay().remove(robot);
                transcriptRobots.remove(text);robot=null;root=null;position=null;
            }
        });
    }
    private static void updateRobotExpression(TextView text,String value) {
        WeakReference<ImageView> ref=transcriptRobots.get(text);ImageView robot=ref==null?null:ref.get();
        if(robot==null)return;
        String expression=VoiceExpression.fromText(value);
        int resource=expression.equals("sad")?R.drawable.voice_robot_sad:expression.equals("happy")?R.drawable.voice_robot_happy:expression.equals("thinking")?R.drawable.voice_robot_thinking:R.drawable.voice_robot;
        if(!expression.equals(robot.getTag())) {robot.setTag(expression);((VoiceRobotView)robot).setExpression(resource);}
    }
    private static void setRobotVisible(TextView text,boolean visible) {
        WeakReference<ImageView> ref=transcriptRobots.get(text); ImageView robot=ref==null?null:ref.get();
        if(robot!=null) {robot.setVisibility(visible?View.VISIBLE:View.GONE);((VoiceRobotView)robot).syncMotion();}
    }
    private static LinearLayout reviewPanel(BottomSwipeActivity a,int size,ImageButton anchor) {
        AppUi ui=new AppUi(a,true); float density=a.getResources().getDisplayMetrics().density;
        int pad=ui.dp(a,4), gap=ui.dp(a,4), iconPadding=sharedPage(a)?Math.round((size-40f*voiceScale(a)*density)/2f):ui.dp(a,14);
        LinearLayout panel=new LinearLayout(a); panel.setTag("voice_review_panel"); panel.setOrientation(LinearLayout.VERTICAL); panel.setGravity(android.view.Gravity.CENTER);
        panel.setPadding(pad,pad,pad,pad); panel.setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        float corner=sharedPage(a)?(size/density)/2f:36f;
        panel.setBackground(new ClockSurfaceDrawable(density,ui.control,ui.dark,false,false,36));
        ImageButton yes=new ImageButton(a); yes.setTag("voice_review_yes"); yes.setImageResource(sharedPage(a) ? R.drawable.ic_voice_review_save_rounded : R.drawable.ic_voice_review_save); yes.setColorFilter(ui.dark?0xFF9BCDA8:0xFF466D51);
        yes.setPadding(iconPadding,iconPadding,iconPadding,iconPadding); if(sharedPage(a)) ui.soft(yes,ui.control,false,corner); else ui.soft(yes,ui.control,false,36);
        yes.setContentDescription("Setujui dan selesaikan suara"); yes.setOnClickListener(v -> approve(a));
        panel.addView(yes,new LinearLayout.LayoutParams(size,size));
        ImageView wave=new ImageView(a); wave.setTag("voice_review_wave"); wave.setBackgroundColor(android.graphics.Color.TRANSPARENT); wave.setImageDrawable(new VoiceWaveDrawable(a,sharedPage(a))); wave.setColorFilter(ui.ink);
        wave.setPadding(iconPadding,iconPadding,iconPadding,iconPadding); wave.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO); reviewWaves.put(wave,Boolean.TRUE);
        LinearLayout.LayoutParams mid=new LinearLayout.LayoutParams(size,size); mid.topMargin=gap; panel.addView(wave,mid);
        ImageButton no=new ImageButton(a); no.setTag("voice_review_no"); no.setImageResource(sharedPage(a) ? R.drawable.ic_voice_review_cancel_rounded : R.drawable.ic_voice_review_cancel); no.setColorFilter(ui.dark?0xFFE7A5A5:0xFF9A5151);
        no.setPadding(iconPadding,iconPadding,iconPadding,iconPadding); if(sharedPage(a)) ui.soft(no,ui.control,false,corner); else ui.soft(no,ui.control,false,36);
        no.setContentDescription("Batalkan dan selesaikan suara"); no.setOnClickListener(v -> stop(a));
        LinearLayout.LayoutParams bottom=new LinearLayout.LayoutParams(size,size); bottom.topMargin=gap; panel.addView(no,bottom);
        panel.setVisibility(View.GONE); reviewPanels.put(panel,new WeakReference<>(anchor)); return panel;
    }
    private static void updateReviewPanels() {
        BottomSwipeActivity owner=reviewOwner.get();
        for(View panel:reviewPanels.keySet()) {
            WeakReference<ImageButton> anchorRef=reviewPanels.get(panel); ImageButton anchor=anchorRef==null ? null : anchorRef.get();
            if(anchor==null) continue;
            boolean show=owner!=null && panel.getContext()==owner && VoiceService.mode==VoiceCommands.COMBINED;
            boolean changed=Boolean.TRUE.equals(reviewPanelStates.get(panel))!=show;
            if(!changed) continue;
            reviewPanelStates.put(panel,show);
            boolean wasVisible=panel.getVisibility()==View.VISIBLE;
            float scale=panel.getScaleY(), alpha=panel.getAlpha();
            panel.animate().cancel();
            boolean restoreFocus=!show && panel.hasFocus() && anchor.isShown();
            panel.setImportantForAccessibility(show?View.IMPORTANT_FOR_ACCESSIBILITY_AUTO:View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            panel.setEnabled(show);
            if(panel instanceof android.view.ViewGroup) {
                android.view.ViewGroup group=(android.view.ViewGroup)panel;
                for(int i=0;i<group.getChildCount();i++) group.getChildAt(i).setEnabled(show);
            }
            anchor.setImportantForAccessibility(show?View.IMPORTANT_FOR_ACCESSIBILITY_NO:View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
            if(restoreFocus) anchor.requestFocus();
            WeakReference<FrameLayout> slotRef=reviewDialogFrames.get(panel); FrameLayout slot=slotRef==null ? null : slotRef.get();
            int size=((FrameLayout.LayoutParams)anchor.getLayoutParams()).width;
            int full=size*3+Math.round(16*anchor.getResources().getDisplayMetrics().density);
            if(show && slot!=null) { LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)slot.getLayoutParams(); lp.height=full+Math.round(16*anchor.getResources().getDisplayMetrics().density); slot.setLayoutParams(lp);
                FrameLayout.LayoutParams pp=(FrameLayout.LayoutParams)panel.getLayoutParams();pp.height=full;panel.setLayoutParams(pp); }
            boolean animate=android.animation.ValueAnimator.areAnimatorsEnabled() && panel.isAttachedToWindow();
            boolean sharedFloating=sharedPage(anchor.getContext()) && "voice_fab".equals(anchor.getTag());
            if(sharedFloating) {
                animateFloatingReview(panel,anchor,show,animate,size,full);
                continue;
            }
            if(!show && slot!=null)panel.setBackground(joinedSurface(anchor.getContext(),true,false,(size+Math.round(8*anchor.getResources().getDisplayMetrics().density))/2f));
            if(show) {
                panel.setVisibility(View.VISIBLE); panel.setPivotY(full);
                panel.setScaleY(wasVisible?scale:.2f); panel.setAlpha(wasVisible?alpha:0f);
                if(animate) panel.animate().scaleY(1f).alpha(1f).setDuration(320).setInterpolator(new android.view.animation.PathInterpolator(.2f,0f,0f,1f)).withEndAction(null).start();
                else { panel.setScaleY(1f); panel.setAlpha(1f);if(slot!=null)panel.setBackgroundColor(android.graphics.Color.TRANSPARENT); }
            } else {
                Runnable finish=() -> {
                    if(Boolean.TRUE.equals(reviewPanelStates.get(panel))) return;
                    panel.setVisibility(View.GONE); panel.setScaleY(1f); panel.setAlpha(1f);
                    if(slot!=null) { LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)slot.getLayoutParams(); lp.height=size+Math.round(16*anchor.getResources().getDisplayMetrics().density); slot.setLayoutParams(lp); }
                };
                if(animate && wasVisible) panel.animate().scaleY(.2f).alpha(0f).setDuration(320).setInterpolator(new android.view.animation.PathInterpolator(1f,0f,.8f,1f)).withEndAction(finish).start();
                else finish.run();
            }
        }
    }
    private static void animateFloatingReview(View panel,ImageButton anchor,boolean show,boolean animate,int size,int full) {
        android.animation.ValueAnimator old=panelAnimations.remove(panel); if(old!=null)old.cancel();
        float from=panelProgress.containsKey(panel)?panelProgress.get(panel):(show?0f:1f);
        if(show) { anchor.setAlpha(0f);panel.setVisibility(View.VISIBLE); }
        if(!show) panel.setBackground(joinedSurface(anchor.getContext(),true,false,(size+Math.round(8*anchor.getResources().getDisplayMetrics().density))/2f));
        final boolean down=Boolean.TRUE.equals(panelGrowsDown.get(panel));
        final View yes=panel.findViewWithTag("voice_review_yes"),wave=panel.findViewWithTag("voice_review_wave");
        Runnable finished=() -> {
            if(show && Boolean.TRUE.equals(reviewPanelStates.get(panel))) {
                ViewGroup root=(ViewGroup)anchor.getParent();
                TextView text=root==null?null:root.findViewWithTag("voice_floating_transcript");
                if(text!=null) revealSharedTranscript(text);
            }
            if(!show && !Boolean.TRUE.equals(reviewPanelStates.get(panel))) {
                panel.setVisibility(View.GONE);panel.setClipBounds(null);anchor.setAlpha(1f);
            }
        };
        java.util.function.Consumer<Float> apply=progress -> {
            panelProgress.put(panel,progress);
            float step=size+4f*anchor.getResources().getDisplayMetrics().density;
            float sign=down?-1f:1f;
            if(yes!=null) {yes.setTranslationY(sign*2f*step*(1f-progress));yes.setTranslationZ(2f);}
            if(wave!=null) {wave.setTranslationY(sign*step*(1f-progress));wave.setAlpha(progress);}
            int h=panel.getHeight()>0?panel.getHeight():full,w=panel.getWidth()>0?panel.getWidth():size+Math.round(8*anchor.getResources().getDisplayMetrics().density);
            int visible=Math.min(h,Math.round(size+8*anchor.getResources().getDisplayMetrics().density+(h-size-8*anchor.getResources().getDisplayMetrics().density)*progress));
            panel.setClipBounds(down?new android.graphics.Rect(0,0,w,visible):new android.graphics.Rect(0,h-visible,w,h));
        };
        if(!animate) {apply.accept(show?1f:0f);finished.run();return;}
        android.animation.ValueAnimator animator=android.animation.ValueAnimator.ofFloat(from,show?1f:0f);
        panelAnimations.put(panel,animator);animator.setDuration(320);if(!show)animator.setStartDelay(220);
        animator.setInterpolator(show?new android.view.animation.PathInterpolator(.2f,0f,0f,1f):new android.view.animation.PathInterpolator(1f,0f,.8f,1f));
        animator.addUpdateListener(v -> apply.accept((Float)v.getAnimatedValue()));
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            boolean canceled;
            @Override public void onAnimationCancel(android.animation.Animator a) { canceled=true; }
            @Override public void onAnimationEnd(android.animation.Animator a) { if(panelAnimations.get(panel)==animator)panelAnimations.remove(panel);if(!canceled)finished.run(); }
        });
        apply.accept(from);animator.start();
    }
    // The same projected visible edge is used by the dock and clock tabs even
    // while the transcript is GONE. All coordinates are relative to root.
    static int floatingTranscriptVisibleLeft(FrameLayout root,View button) {
        float density=root.getResources().getDisplayMetrics().density;
        int[] bp=new int[2],rp=new int[2]; button.getLocationOnScreen(bp); root.getLocationOnScreen(rp);
        int size=button.getWidth(), panelWidth=size+Math.round(8*density);
        int right=bp[0]-rp[0]+(size-panelWidth)/2-Math.round(8*density);
        float buttonInset=ClockShadowGeometry.inset(density,size,button.getHeight());
        float textInset=ClockShadowGeometry.inset(density,Math.max(1,right),Math.max(1,size));
        return VoicePanelGeometry.left(root.getWidth(),bp[0]-rp[0],size,buttonInset,textInset,right,Math.round(48*density))+Math.round(textInset);
    }
    /** The recessed field encloses the controls once it has opened. */
    private static android.graphics.drawable.Drawable joinedSurface(Context context,boolean panel,boolean textOnRight,float radius) {
        AppUi ui=new AppUi(context,true);
        if(!panel) return new VoiceInsetSurfaceDrawable(context.getResources().getDisplayMetrics().density,ui.control,ui.dark,textOnRight,radius,true);
        android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();
        shape.setColor(ui.control);shape.setCornerRadius(radius);return shape;
    }
    static void attachTranscript(BottomSwipeActivity a,FrameLayout root,ImageButton button) {
        TextView text=transcriptView(a); text.setTag("voice_floating_transcript"); text.setElevation(0);text.setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        if(sharedPage(a)) { AppUi u=new AppUi(a,true); text.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.createFromAsset(a.getAssets(),"fonts/Nunito.ttf"),android.graphics.Typeface.BOLD)); text.setTextSize(18*voiceScale(a)); text.setGravity(android.view.Gravity.TOP|android.view.Gravity.CENTER_HORIZONTAL); text.setMinHeight(Math.round(76*voiceScale(a)*a.getResources().getDisplayMetrics().density)); text.setPadding(u.dp(a,12),u.dp(a,8),u.dp(a,50),u.dp(a,8)); }
        installRobot(text);root.addView(text,new FrameLayout.LayoutParams(1,-2));
        int initialSize=((FrameLayout.LayoutParams)button.getLayoutParams()).width;
        LinearLayout panel=reviewPanel(a,initialSize,button); panel.setElevation(0);
        panel.setBackground(joinedSurface(a,true,false,(initialSize+Math.round(8*a.getResources().getDisplayMetrics().density))/2f));
        root.addView(panel,new FrameLayout.LayoutParams(-2,-2));
        Runnable position=() -> {
            if(button.getWidth()==0 || root.getWidth()==0) return;
            int size=button.getWidth();
            int[] bp=new int[2], rp=new int[2]; button.getLocationOnScreen(bp); root.getLocationOnScreen(rp);
            float density=a.getResources().getDisplayMetrics().density;
            int gap=Math.round(8*density);
            int panelWidth=size+Math.round(8*a.getResources().getDisplayMetrics().density);
            int panelHeight=size*3+Math.round(16*a.getResources().getDisplayMetrics().density);
            int x=bp[0]-rp[0], y=bp[1]-rp[1];
            VoiceReviewLayout layout=VoiceReviewLayout.calculate(root.getWidth(),root.getHeight(),x,y,size,panelWidth,panelHeight,Math.max(size,text.getHeight()),gap,panelWidth+Math.round(60*density));
            if(!java.util.Objects.equals(panelGrowsDown.get(panel),layout.down)) {
                panelGrowsDown.put(panel,layout.down);
                View yes=panel.findViewWithTag("voice_review_yes"), wave=panel.findViewWithTag("voice_review_wave"), no=panel.findViewWithTag("voice_review_no");
                if(yes!=null && wave!=null && no!=null) {
                    panel.removeAllViews();View[] order=layout.down?new View[]{no,wave,yes}:new View[]{yes,wave,no};
                    for(int i=0;i<order.length;i++) { LinearLayout.LayoutParams c=(LinearLayout.LayoutParams)order[i].getLayoutParams();c.topMargin=i==0?0:Math.round(4*density);panel.addView(order[i],c); }
                }
            }
            FrameLayout.LayoutParams pp=(FrameLayout.LayoutParams)panel.getLayoutParams();
            if(pp.width!=panelWidth || pp.height!=panelHeight || pp.leftMargin!=layout.panelLeft || pp.topMargin!=layout.panelTop) {
                pp.width=panelWidth; pp.height=panelHeight; pp.leftMargin=layout.panelLeft; pp.topMargin=layout.panelTop; panel.setLayoutParams(pp);
            }
            if(layout.textWidth<=0) { text.setVisibility(View.GONE); return; }
            boolean textOnRight=layout.textOnRight;
            int outer=textOnRight?layout.panelLeft-layout.textLeft:layout.textLeft+layout.textWidth-layout.panelLeft-panelWidth;
            int padSmall=Math.round(12*density),padWide=panelWidth+outer+Math.round(12*density),padY=Math.round(8*density);
            if(!java.util.Objects.equals(transcriptOnRight.get(text),textOnRight) || text.getBackground()==null) {
                transcriptOnRight.put(text,textOnRight);
                text.setBackground(joinedSurface(a,false,textOnRight,size/2f));
            }
            float pivot=layout.panelLeft+panelWidth/2f-layout.textLeft;transcriptPivot.put(text,pivot);text.setPivotX(pivot);
            int padLeft=textOnRight?padWide:padSmall,padRight=textOnRight?padSmall:padWide;
            if(text.getPaddingLeft()!=padLeft || text.getPaddingRight()!=padRight || text.getPaddingBottom()!=padY)text.setPadding(padLeft,padY,padRight,padY);
            FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)text.getLayoutParams();
            if(p.width!=layout.textWidth || p.height!=layout.textHeight || p.leftMargin!=layout.textLeft || p.topMargin!=layout.textTop) { p.width=layout.textWidth; p.height=layout.textHeight; p.leftMargin=layout.textLeft; p.topMargin=layout.textTop; text.setLayoutParams(p); }
        };
        root.getViewTreeObserver().addOnGlobalLayoutListener(position::run); root.post(position);
        updateTranscripts(); updateReviewPanels();
    }
    static void addDialogVoiceRow(BottomSwipeActivity a,LinearLayout form) {
        LinearLayout row=new LinearLayout(a); row.setGravity(android.view.Gravity.BOTTOM);
        int size=Math.round(48*a.getResources().getDisplayMetrics().density), pad=Math.round(8*a.getResources().getDisplayMetrics().density);
        TextView text=transcriptView(a); text.setTag("voice_dialog_transcript");text.setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        text.setBackground(joinedSurface(a,false,false,size/2f));text.setPadding(pad,pad,size+3*pad,pad);
        LinearLayout.LayoutParams textParams=new LinearLayout.LayoutParams(0,-1,1);textParams.rightMargin=-(size+2*pad);installRobot(text);row.addView(text,textParams);
        FrameLayout slot=new FrameLayout(a); row.addView(slot,new LinearLayout.LayoutParams(size+2*pad,size+2*pad));
        ImageButton b=button(a,new AppUi(a,true).ink);
        FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(size,size,android.view.Gravity.BOTTOM|android.view.Gravity.LEFT);bp.leftMargin=pad/2;bp.bottomMargin=pad;slot.addView(b,bp);
        LinearLayout panel=reviewPanel(a,size,b);panel.setBackground(joinedSurface(a,true,false,(size+pad)/2f));
        FrameLayout.LayoutParams pp=new FrameLayout.LayoutParams(size+pad,size*3+2*pad,android.view.Gravity.BOTTOM);pp.bottomMargin=pad;slot.addView(panel,pp);
        text.setGravity(android.view.Gravity.TOP|android.view.Gravity.CENTER_HORIZONTAL);
        text.addOnLayoutChangeListener((v,l,t,r,bottom,ol,ot,oright,ob) -> {float pivot=(r-l)-pad-(size+pad)/2f;transcriptPivot.put(text,pivot);v.setPivotX(pivot);});
        reviewDialogFrames.put(panel,new WeakReference<>(slot)); form.addView(row); updateTranscripts(); updateReviewPanels();
    }
    static void showTranscript(String value) {
        BottomSwipeActivity a=active.get();
        if(a==null || !foregroundUnlocked(a)) return;
        transcript=value==null ? "" : value.trim(); if(transcript.length()>VoiceReviewBuffer.LIMIT) transcript=transcript.substring(0,VoiceReviewBuffer.LIMIT)+"…";
        updateTranscripts();
    }
    static void clearTranscript() { transcriptGeneration++; finalVisible=false; transcript=""; updateTranscripts(); }
    static void showFinalTranscript() {
        BottomSwipeActivity a=active.get();
        if(transcript.isEmpty() || a==null || !foregroundUnlocked(a)) { clearTranscript(); return; }
        finalVisible=true; final int generation=++transcriptGeneration; updateTranscripts();
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> { if(generation==transcriptGeneration) clearTranscript(); },2000);
    }
    private static void updateTranscripts() {
        BottomSwipeActivity owner=active.get();
        for(TextView t:transcripts.keySet()) {
            boolean show=owner!=null && t.getContext()==owner && (VoiceService.mode!=VoiceCommands.OFF || finalVisible);
            boolean sharedFloating=sharedPage(t.getContext()) && "voice_floating_transcript".equals(t.getTag());
            t.setText(transcript.isEmpty() ? (sharedFloating?"Berikan Perintah":"berikan perintah") : transcript);
            updateRobotExpression(t,transcript);
            if(sharedFloating) animateSharedTranscript(t,show); else animateTranscript(t,show);
        }
    }
    /** Open after the controls; on close retract text first, then the panel. */
    private static void animateSharedTranscript(TextView text,boolean show) {
        boolean previous=Boolean.TRUE.equals(transcripts.get(text));
        if(previous==show)return;
        transcripts.put(text,show);text.animate().cancel();text.setTranslationY(0f);text.setAlpha(1f);
        text.setImportantForAccessibility(show?View.IMPORTANT_FOR_ACCESSIBILITY_YES:View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        boolean animate=android.animation.ValueAnimator.areAnimatorsEnabled() && text.isAttachedToWindow();
        if(!show) {
            setRobotVisible(text,false);
            if(!animate || text.getVisibility()!=View.VISIBLE) {text.setVisibility(View.GONE);text.setScaleX(1f);return;}
            text.animate().scaleX(0f).setStartDelay(0).setDuration(220)
                .setInterpolator(new android.view.animation.PathInterpolator(1f,0f,.8f,1f)).withEndAction(() -> {
                    if(!Boolean.TRUE.equals(transcripts.get(text))) {text.setVisibility(View.GONE);text.setScaleX(1f);}
                }).start();return;
        }
        text.setVisibility(View.VISIBLE);
        boolean waitForPanel=VoiceService.mode==VoiceCommands.COMBINED && animate;
        text.setScaleX(waitForPanel?0f:1f);
    }
    private static void revealSharedTranscript(TextView text) {
        if(!Boolean.TRUE.equals(transcripts.get(text)) || text.getVisibility()!=View.VISIBLE)return;
        text.setPivotX(transcriptPivot.containsKey(text)?transcriptPivot.get(text):text.getWidth());
        Runnable joined=() -> {
            if(!Boolean.TRUE.equals(transcripts.get(text)))return;
            setRobotVisible(text,VoiceService.mode==VoiceCommands.COMBINED);
            ViewGroup root=(ViewGroup)text.getParent();View panel=root==null?null:root.findViewWithTag("voice_review_panel");
            if(panel!=null && Boolean.TRUE.equals(reviewPanelStates.get(panel)))panel.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        };
        if(!android.animation.ValueAnimator.areAnimatorsEnabled() || !text.isAttachedToWindow()) {text.setScaleX(1f);joined.run();return;}
        text.animate().cancel();text.animate().scaleX(1f).setStartDelay(0).setDuration(320)
            .setInterpolator(new android.view.animation.PathInterpolator(.2f,0f,0f,1f)).withEndAction(joined).start();
    }
    /** Reveal toward the left from the button; close back toward the right. */
    private static void animateTranscript(TextView text,boolean show) {
        boolean previous=Boolean.TRUE.equals(transcripts.get(text));
        int hidden="voice_dialog_transcript".equals(text.getTag()) ? View.INVISIBLE : View.GONE;
        if(previous==show) {
            if(!show && text.getVisibility()!=View.VISIBLE && text.getVisibility()!=hidden) text.setVisibility(hidden);
            return;
        }
        if(!show)setRobotVisible(text,false);
        boolean wasVisible=text.getVisibility()==View.VISIBLE;
        float currentScale=text.getScaleX(), currentAlpha=text.getAlpha();
        transcripts.put(text,show); text.animate().cancel();
        boolean animate=android.animation.ValueAnimator.areAnimatorsEnabled() && text.isAttachedToWindow();
        if(show) {
            text.setVisibility(View.VISIBLE); text.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            if(!animate) { text.setScaleX(1f); text.setAlpha(1f);setRobotVisible(text,VoiceService.mode==VoiceCommands.COMBINED); return; }
            text.setPivotX(transcriptPivot.containsKey(text)?transcriptPivot.get(text):text.getWidth()); text.setScaleX(wasVisible ? currentScale : 0f); text.setAlpha(wasVisible ? currentAlpha : 0f);
            text.post(() -> {
                if(!Boolean.TRUE.equals(transcripts.get(text))) return;
                text.setPivotX(transcriptPivot.containsKey(text)?transcriptPivot.get(text):text.getWidth());
                text.animate().scaleX(1f).alpha(1f).setStartDelay("voice_dialog_transcript".equals(text.getTag()) && VoiceService.mode==VoiceCommands.COMBINED ? 320 : 0).setDuration(320).setInterpolator(new android.view.animation.PathInterpolator(.2f,0f,0f,1f)).withEndAction(() -> {
                    if(Boolean.TRUE.equals(transcripts.get(text)) && VoiceService.mode==VoiceCommands.COMBINED && text.getParent() instanceof ViewGroup) {
                        setRobotVisible(text,true);
                        View panel=((ViewGroup)text.getParent()).findViewWithTag("voice_review_panel");if(panel!=null)panel.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                    }
                }).start();
            });
        } else {
            text.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            if(!animate || text.getVisibility()!=View.VISIBLE) { text.setVisibility(hidden); text.setScaleX(1f); text.setAlpha(1f); return; }
            text.setPivotX(text.getWidth());
            text.animate().scaleX(0f).alpha(0f).setStartDelay(0).setDuration(320).setInterpolator(new android.view.animation.PathInterpolator(1f,0f,.8f,1f)).withEndAction(() -> {
                if(!Boolean.TRUE.equals(transcripts.get(text))) { text.setVisibility(hidden); text.setScaleX(1f); text.setAlpha(1f); }
            }).start();
        }
    }
    static boolean foregroundUnlocked(Context c) {
        BottomSwipeActivity a=active.get();
        android.app.KeyguardManager lock=(android.app.KeyguardManager)c.getSystemService(Context.KEYGUARD_SERVICE);
        if (a==null || a.isFinishing() || a.isDestroyed() || lock==null || lock.isDeviceLocked()) return false;
        Dialog d=dialog.get();
        return a.getWindow().getDecorView().hasWindowFocus() || (d!=null && d.isShowing() && d.getWindow()!=null && d.getWindow().getDecorView().hasWindowFocus());
    }
    private static EditText focusedText(BottomSwipeActivity a) {
        if(a==null || !foregroundUnlocked(a)) return null;
        Dialog d=dialog.get(); View focused;
        if(d!=null && d.isShowing() && d.getWindow()!=null && d.getWindow().getDecorView().hasWindowFocus()) focused=d.getCurrentFocus();
        else if(a.getWindow().getDecorView().hasWindowFocus()) focused=a.getCurrentFocus();
        else return null;
        return textField(focused) && focused.hasFocus() ? (EditText)focused : null;
    }
    // 1: dictation to the original focused field; -1: target lost, do not execute commands.
    static int implicitTypingState(Context c,int mode) {
        BottomSwipeActivity a=active.get();
        if(mode==VoiceCommands.COMBINED) {
            if(!reviewHadTextTarget) return 0;
            EditText target=reviewTextTarget.get();
            return reviewValid(c) && target!=null && focusedText(a)==target ? 1 : -1;
        }
        return focusedText(a)!=null ? 1 : 0;
    }
    static boolean deliverLiteral(Context c,int mode,String value) {
        if(implicitTypingState(c,mode)!=1) return false;
        EditText field=focusedText(active.get());
        if(field==null || value==null || value.isEmpty()) return false;
        Editable text=field.getText(); int start=field.getSelectionStart(),end=field.getSelectionEnd();
        if(start<0 || end<0) return false;
        int lo=Math.min(start,end),hi=Math.max(start,end);
        text.replace(lo,hi,value); return true;
    }
    static Intent destination(Context c,String action) {
        Class<?> target;
        switch (action) {
            case "home": target=MainActivity.class; break;
            case "super": target=SuperAppActivity.class; break;
            case "drawer": target=AppDrawerActivity.class; break;
            case "calendar": case "add_event": target=CalendarActivity.class; break;
            case "weather": target=WeatherActivity.class; break;
            case "timetable": target=TimeTableActivity.class; break;
            case "clock": case "alarm": case "world": case "timer": case "stopwatch": case "add_alarm": target=ClockActivity.class; break;
            default: return null;
        }
        Intent i=new Intent(c,target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (action.equals("alarm") || action.equals("world") || action.equals("timer") || action.equals("stopwatch") || action.equals("add_alarm") || action.equals("add_event")) i.putExtra("voice_action",action);
        return i;
    }
    static boolean deliver(int mode, String phrase) {
        String body=VoiceCommands.body(mode,phrase);
        if (body==null) return true; // unrelated speech is ignored
        String stop=VoiceCommands.command(body);
        if (mode==VoiceCommands.COMMAND && "stop".equals(stop)) { BottomSwipeActivity a=active.get(); if(a!=null) stop(a); return false; }
        BottomSwipeActivity a=active.get();
        if (a==null || a.isFinishing() || a.isDestroyed()) return false;
        Dialog visible=dialog.get();
        boolean dialogFocused=visible!=null && visible.isShowing() && visible.getWindow()!=null && visible.getWindow().getDecorView().hasWindowFocus();
        if (!dialogFocused && !a.getWindow().getDecorView().hasWindowFocus()) return false;
        if (mode==VoiceCommands.TYPING) { insert(a,body); return true; }
        if (dialogFocused) { Toast.makeText(a,"Tutup dialog untuk menjalankan perintah.",Toast.LENGTH_SHORT).show(); return true; }
        if (stop.isEmpty()) { Toast.makeText(a,"Perintah tidak dikenal.",Toast.LENGTH_SHORT).show(); return true; }
        if ("back".equals(stop)) { a.onBackPressed(); return true; }
        if (a.handleVoiceAction(stop)) return true;
        if ("drawer".equals(stop) && a instanceof SuperAppActivity) { PageTransition.openDrawer(a); return true; }
        if ("super".equals(stop) && a instanceof AppDrawerActivity) { ((AppDrawerActivity)a).openSuper(); return true; }
        Intent destination=destination(a,stop);
        if (destination!=null) a.startActivity(destination);
        else Toast.makeText(a,"Perintah ini digunakan di halaman terkait.",Toast.LENGTH_SHORT).show();
        return true;
    }
    private static boolean textField(View v) {
        if (!(v instanceof EditText) || !v.isShown() || !v.isEnabled() || !v.isFocusable()
                || !v.getGlobalVisibleRect(new android.graphics.Rect())) return false;
        EditText e=(EditText)v;
        if (e.getTransformationMethod() instanceof android.text.method.PasswordTransformationMethod) return false;
        int input=e.getInputType(), kind=input & InputType.TYPE_MASK_CLASS;
        int variant=input & InputType.TYPE_MASK_VARIATION;
        return kind==InputType.TYPE_CLASS_TEXT && variant!=InputType.TYPE_TEXT_VARIATION_PASSWORD
                && variant!=InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD && variant!=InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD;
    }
    private static EditText first(View v) {
        if (v==null || !v.isShown()) return null;
        if (textField(v)) return (EditText)v;
        if (v instanceof ViewGroup) { ViewGroup g=(ViewGroup)v; for(int i=0;i<g.getChildCount();i++) { EditText result=first(g.getChildAt(i)); if(result!=null)return result; } }
        return null;
    }
    private static void insert(BottomSwipeActivity a,String value) {
        Dialog d=dialog.get(); View root=null, focused=null;
        if (d!=null && d.isShowing() && d.getWindow()!=null && d.getWindow().getDecorView().hasWindowFocus()) {
            root=d.getWindow().getDecorView(); focused=d.getCurrentFocus();
        } else if (a.getWindow().getDecorView().hasWindowFocus()) {
            root=a.getWindow().getDecorView(); focused=a.getCurrentFocus();
        }
        if (root==null) { Toast.makeText(a,"Buka kolom teks launcher untuk mengetik.",Toast.LENGTH_SHORT).show(); return; }
        // Never redirect dictation away from a focused sensitive/non-text field.
        if (focused instanceof EditText && !textField(focused)) { Toast.makeText(a,"Kolom ini tidak mendukung dikte.",Toast.LENGTH_SHORT).show(); return; }
        EditText field=textField(focused)?(EditText)focused:first(root);
        if(field==null) { Toast.makeText(a,"Tidak ada kolom teks yang tersedia.",Toast.LENGTH_SHORT).show(); return; }
        boolean wasFocused=field.hasFocus(); field.requestFocus();
        if (!wasFocused) field.setSelection(field.length());
        if (value.isEmpty()) return;
        Editable text=field.getText(); int start=field.getSelectionStart(), end=field.getSelectionEnd();
        if(start<0 || end<0) start=end=text.length();
        int lo=Math.min(start,end), hi=Math.max(start,end);
        if (lo>0 && !Character.isWhitespace(text.charAt(lo-1)) && !Character.isWhitespace(value.charAt(0))) value=" "+value;
        text.replace(lo,hi,value);
    }
}
