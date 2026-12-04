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
    private static final WeakHashMap<ImageButton,Runnable> movementCancels=new WeakHashMap<>();
    private static final WeakHashMap<View,Float> panelProgress=new WeakHashMap<>();
    private static final WeakHashMap<View,WeakReference<VoiceReviewTrackView>> reviewTracks=new WeakHashMap<>();
    private static final WeakHashMap<View,Integer> panelGenerations=new WeakHashMap<>();
    private static final WeakHashMap<View,android.animation.ValueAnimator> panelAnimations=new WeakHashMap<>();
    private static final WeakHashMap<View,Boolean> reviewPanelStates=new WeakHashMap<>();
    private static final WeakHashMap<View,WeakReference<ImageButton>> reviewPanels=new WeakHashMap<>();
    private static final WeakHashMap<View,WeakReference<TextView>> reviewTexts=new WeakHashMap<>();
    private static final WeakHashMap<TextView,WeakReference<EditText>> mouthEditors=new WeakHashMap<>();
    private static final WeakHashMap<TextView,WeakReference<TextView>> mouthPreviews=new WeakHashMap<>();
    private static WeakReference<EditText> manualEditor=new WeakReference<>(null);
    private static WeakReference<TextView> manualSurface=new WeakReference<>(null);
    private static boolean manualEditing,manualChatEditing;
    private static String targetSnapshot;
    private static int targetStart,targetEnd;
    private static WeakReference<android.view.Window> manualWindow=new WeakReference<>(null);
    private static int previousSoftInputMode;
    private static boolean reviewHadUnsupportedTarget;
    private static final WeakHashMap<TextView,WeakReference<FrameLayout>> dialogVoiceSlots=new WeakHashMap<>();
    private static WeakReference<BottomSwipeActivity> reviewOwner=new WeakReference<>(null);
    private static WeakReference<Dialog> reviewDialog=new WeakReference<>(null);
    private static boolean reviewStartedInDialog;
    private static WeakReference<EditText> reviewTextTarget=new WeakReference<>(null);
    private static boolean reviewHadTextTarget;
    private static String transcript="";
    private static boolean mouthTyping,discardingInput,transcriptReply;
    private static WeakReference<BottomSwipeActivity> outputOwner=new WeakReference<>(null);
    private static String outputText;
    private static Runnable outputDismiss;
    private static boolean outputGrowth;
    private static int greetingGeneration;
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
        if(outputOwner.get()==activity)finishOutput(activity);
        if(active.get()==activity)clearGreeting();
        if (reviewOwner.get()==activity && (VoiceService.mode==VoiceCommands.COMBINED || startingCombined)) stop(activity);
        if (active.get()==activity) { active.clear(); clearTranscript(); resetWave(); }
    }
    static void watchDialog(BottomSwipeActivity activity, Dialog value) {
        installOutsideCancel(activity,value.getWindow());
        dialogOwner=new WeakReference<>(activity); dialog=new WeakReference<>(value);
        value.setOnKeyListener((d, code, event) -> activity.handleVoiceVolumeKey(event));
    }
    static ImageButton button(BottomSwipeActivity a, int color) {
        ImageButton b=new ImageButton(a);
        b.setImageDrawable(new VoiceWaveDrawable(a,sharedPage(a)));
        b.setScaleType(ImageView.ScaleType.FIT_CENTER);
        boolean largePage=sharedPage(a);
        int padding=largePage ? VoiceButtonStyle.voiceIconInset(Math.round(SHARED_VOICE_SIZE_DP*voiceScale(a)*a.getResources().getDisplayMetrics().density)) : Math.round(12f*a.getResources().getDisplayMetrics().density);
        b.setPadding(padding,padding,padding,padding);
        if(largePage) b.addOnLayoutChangeListener((v,l,t,r,bottom,ol,ot,oright,ob) -> {
            int side=Math.min(r-l,bottom-t);
            int inset=VoiceButtonStyle.voiceIconInset(side);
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
        installOutsideCancel(a,a.getWindow());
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
            panel.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            for(int i=0;i<panel.getChildCount();i++) {
                View child=panel.getChildAt(i); LinearLayout.LayoutParams cp=(LinearLayout.LayoutParams)child.getLayoutParams();
                cp.width=size; cp.height=size; child.setLayoutParams(cp); child.setPadding(inset,inset,inset,inset);
                if(child instanceof ImageButton) VoiceButtonStyle.apply(child,ui);
            }
        }
        TextView text=root.findViewWithTag("voice_floating_transcript");
        if(text!=null) {
            text.setTextSize(18*voiceScale(a)); text.setMinHeight(size);
            WeakReference<EditText> er=mouthEditors.get(text);EditText editor=er==null?null:er.get();if(editor!=null)editor.setTextSize(18*voiceScale(a));
            WeakReference<TextView> pr=mouthPreviews.get(text);TextView preview=pr==null?null:pr.get();if(preview!=null)preview.setTextSize(18*voiceScale(a));
        }
    }
    private static void clipMouthText(View view){
        view.setOutlineProvider(new android.view.ViewOutlineProvider(){
            @Override public void getOutline(View v,android.graphics.Outline outline){
                float radius=Math.min(12f*v.getResources().getDisplayMetrics().density,v.getHeight()/2f);
                outline.setRoundRect(0,0,v.getWidth(),v.getHeight(),radius);
            }
        });view.setClipToOutline(true);
    }
    private static void applyMouthInputColor(EditText editor,boolean dark){
        int color=VoiceFaceColors.inputText();editor.setTextColor(color);
        if(android.os.Build.VERSION.SDK_INT>=29){android.graphics.drawable.GradientDrawable cursor=new android.graphics.drawable.GradientDrawable();
            cursor.setColor(color);cursor.setSize(Math.max(1,Math.round(editor.getResources().getDisplayMetrics().density*2)),1);editor.setTextCursorDrawable(cursor);}
    }
    private static void applyTranscriptColor(TextView text){
        boolean hidden=manualEditing && manualSurface.get()==text;
        View panel=panelForText(text);VoiceReviewTrackView track=panel==null?null:reviewTrack(panel);
        boolean preview=track!=null && track.hasInputPreview();
        boolean answer=(outputOwner.get()!=null && outputOwner.get()==active.get() || transcriptReply) && text.getContext()==active.get();
        boolean dark=new AppUi(text.getContext(),true).dark;
        text.setTextColor(hidden || preview?android.graphics.Color.TRANSPARENT:(answer?VoiceFaceColors.reply(dark):VoiceFaceColors.inputText()));
        if(!hidden && !preview && !answer)text.setShadowLayer(1.5f*text.getResources().getDisplayMetrics().density,0,0,android.graphics.Color.BLACK);
        else text.setShadowLayer(0,0,0,android.graphics.Color.TRANSPARENT);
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
            panel.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            VoiceReviewTrackView track=reviewTrack(panel);if(track!=null)track.refreshTheme();
            ImageButton yes=panel.findViewWithTag("voice_review_yes"),no=panel.findViewWithTag("voice_review_no");
            if(yes!=null) {yes.setColorFilter(VoiceFaceColors.input(ui.dark));VoiceButtonStyle.apply(yes,ui);}
            if(no!=null) {no.setColorFilter(VoiceFaceColors.reply(ui.dark));VoiceButtonStyle.apply(no,ui);}
        }
        if(text!=null) {applyTranscriptColor(text);text.setBackground(joinedSurface(activity,false,false,size/2f));
            WeakReference<EditText> er=mouthEditors.get(text);EditText editor=er==null?null:er.get();if(editor!=null)applyMouthInputColor(editor,ui.dark);
            WeakReference<TextView> pr=mouthPreviews.get(text);TextView preview=pr==null?null:pr.get();if(preview!=null)preview.setTextColor(VoiceFaceColors.inputText());}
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
        for (ImageButton b : buttons.keySet()) {
            if (b.getContext()==foreground && b.isShown() && b.getWindowVisibility()==View.VISIBLE && b.getDrawable() instanceof VoiceWaveDrawable)
                ((VoiceWaveDrawable)b.getDrawable()).setLevel(rms,phase);
        }
    }
    static void voicePitch(float pitch){forActiveTracks(t -> t.setInputPitch(pitch));}
    static void resetPitch(){forActiveTracks(VoiceReviewTrackView::resetInputPitch);}
    static void resetWave() {
        for (ImageButton b : buttons.keySet()) if (b.getDrawable() instanceof VoiceWaveDrawable) ((VoiceWaveDrawable)b.getDrawable()).reset();
    }
    private static void updateButton(ImageButton b,int color) {
        int mode=VoiceService.mode;
        boolean lightInk=android.graphics.Color.red(color)+android.graphics.Color.green(color)+android.graphics.Color.blue(color)>420;
        int tint=(mode==VoiceCommands.COMMAND || mode==VoiceCommands.COMBINED) ? (lightInk ? 0xFFFFB000 : 0xFF9F3D12)
                : mode==VoiceCommands.TYPING ? (lightInk ? 0xFFFF625A : 0xFFA92A1D) : color;
        b.setColorFilter(tint);
        AppUi ui=new AppUi(b.getContext(),true);
        VoiceButtonStyle.applyVoice(b,ui);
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
        if(outputOwner.get()==a)finishOutput(a);
        if(a instanceof VoiceOverlayActivity && ((VoiceOverlayActivity)a).holdWasReleased()) { startingCombined=false;a.finish();return; }
        if (!a.getSharedPreferences("voice_consent",Context.MODE_PRIVATE).getBoolean("accepted",false)) {
            startingCombined=false;
            voiceDialog(a).setTitle("Aktifkan mikrofon?")
                .setMessage("Mikrofon akan mendengarkan berulang kali, termasuk di latar belakang, sampai dihentikan atau Android menghentikannya. Suara dapat dikirim ke penyedia pengenalan suara perangkat. Notifikasi berisi tombol Hentikan. Dikte hanya di kolom launcher dan aplikasi bawaannya. Pengenalan pemilik belum tersedia: suara orang lain juga dapat menjalankan perintah.")
                .setNegativeButton("Batal",(d,w) -> { if(a instanceof LocalChatActivity)((LocalChatActivity)a).cancelVoiceChat();if(a instanceof VoiceOverlayActivity)a.finish(); }).setOnCancelListener(d -> { if(a instanceof LocalChatActivity)((LocalChatActivity)a).cancelVoiceChat();if(a instanceof VoiceOverlayActivity)a.finish(); }).setPositiveButton("Lanjutkan",(d,w) -> {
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
            startingCombined=false; if(a instanceof LocalChatActivity)((LocalChatActivity)a).cancelVoiceChat();Toast.makeText(a,"Aktifkan notifikasi launcher di setelan agar tombol Hentikan tersedia.",Toast.LENGTH_LONG).show(); if(a instanceof VoiceOverlayActivity)a.finish(); return;
        }
        if(mode==VoiceCommands.COMBINED) {
            reviewOwner=new WeakReference<>(a); Dialog visible=dialog.get();
            reviewStartedInDialog=visible!=null && visible.isShowing() && visible.getWindow()!=null && visible.getWindow().getDecorView().hasWindowFocus();
            reviewDialog=new WeakReference<>(reviewStartedInDialog ? visible : null);
            EditText field=focusedText(a); reviewHadTextTarget=field!=null; reviewTextTarget=new WeakReference<>(field);
            View focused=reviewStartedInDialog?visible.getCurrentFocus():a.getCurrentFocus();
            reviewHadUnsupportedTarget=field==null && focused instanceof EditText;
        }
        try {
            Intent i=new Intent(a,VoiceService.class).setAction(VoiceService.ACTION_START).putExtra("mode",mode);
            a.startForegroundService(i);
        } catch (RuntimeException e) { startingCombined=false; if(a instanceof LocalChatActivity)((LocalChatActivity)a).cancelVoiceChat();Toast.makeText(a,"Suara tidak dapat dimulai. Coba saat launcher terbuka.",Toast.LENGTH_LONG).show(); if(a instanceof VoiceOverlayActivity)a.finish(); }
    }
    static void permissionResult(BottomSwipeActivity a, int requestCode) {
        if (requestCode!=AUDIO_PERMISSION) return;
        int requested=pendingMode; pendingMode=VoiceCommands.OFF;
        boolean audio=a.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED;
        boolean notification=Build.VERSION.SDK_INT<33 || a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;
        if (requested!=VoiceCommands.OFF && audio && notification) {
            if(a instanceof VoiceOverlayActivity) ((VoiceOverlayActivity)a).resumeAuthorizedStart(); else startWhenFocused(a,requested);
        }
        else { if(a instanceof LocalChatActivity)((LocalChatActivity)a).cancelVoiceChat();Toast.makeText(a,"Izin mikrofon dan notifikasi diperlukan. Aktifkan di setelan aplikasi.",Toast.LENGTH_LONG).show(); if(a instanceof VoiceOverlayActivity)a.finish(); }
    }
    static void stop(Context c) { if(active.get() instanceof LocalChatActivity)((LocalChatActivity)active.get()).cancelVoiceChat();BottomSwipeActivity output=outputOwner.get();if(output!=null)finishOutput(output);closeManualEditor();reviewHadUnsupportedTarget=false; startingCombined=false; heldOwner.clear(); reviewOwner.clear(); reviewDialog.clear(); reviewStartedInDialog=false; reviewHadTextTarget=false; reviewTextTarget.clear(); clearTranscript(); c.stopService(new Intent(c,VoiceService.class)); }
    private static final WeakHashMap<android.view.Window,Boolean> outsideWindows=new WeakHashMap<>();
    /** Consume outside gestures while the voice panel is open; only a tap cancels. */
    private static void installOutsideCancel(BottomSwipeActivity owner,android.view.Window window){
        if(window==null || outsideWindows.containsKey(window))return;
        android.view.Window.Callback original=window.getCallback();if(original==null)return;
        final class OutsideGesture {
            final VoiceOutsideTap tap=new VoiceOutsideTap();View panel;int generation;
            boolean handle(MotionEvent e){
                int action=e.getActionMasked();
                if(action==MotionEvent.ACTION_DOWN){
                    tap.clear();panel=visibleVoicePanel(owner,window);
                    if(panel==null || insideVoicePanel(panel,e.getRawX(),e.getRawY()))return false;
                    tap.begin(e.getRawX(),e.getRawY(),e.getPointerId(0),ViewConfiguration.get(owner).getScaledTouchSlop());
                    generation=panelGenerations.containsKey(panel)?panelGenerations.get(panel):0;return true;
                }
                if(!tap.captured())return false;
                tap.observe(e.getRawX(),e.getRawY(),action==MotionEvent.ACTION_POINTER_DOWN || action==MotionEvent.ACTION_POINTER_UP || e.getPointerCount()!=1);
                if(action==MotionEvent.ACTION_UP){
                    View current=visibleVoicePanel(owner,window);
                    int currentGeneration=panelGenerations.containsKey(panel)?panelGenerations.get(panel):0;
                    if(tap.finish(e.getRawX(),e.getRawY(),e.getPointerId(0),current==panel && generation==currentGeneration,insideVoicePanel(panel,e.getRawX(),e.getRawY()))) {
                        if(outputOwner.get()==owner)finishOutput(owner);else stop(owner);
                    }
                    panel=null;
                } else if(action==MotionEvent.ACTION_CANCEL){tap.clear();panel=null;}
                return true;
            }
        }
        OutsideGesture gestures=new OutsideGesture();
        android.view.Window.Callback callback=(android.view.Window.Callback)java.lang.reflect.Proxy.newProxyInstance(
            android.view.Window.Callback.class.getClassLoader(),new Class<?>[]{android.view.Window.Callback.class},(proxy,method,args)->{
                if("dispatchTouchEvent".equals(method.getName()) && args!=null && args.length==1 && args[0] instanceof MotionEvent){
                    MotionEvent event=(MotionEvent)args[0];View current=visibleVoicePanel(owner,window);
                    VoiceReviewTrackView track=current==null?null:reviewTrack(current);
                    if(track!=null){int action=event.getActionMasked();if(action==MotionEvent.ACTION_DOWN)track.setTouchActive(true);
                        else if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL)track.setTouchActive(false);}
                    if(gestures.handle(event))return true;
                }
                if("dispatchKeyEvent".equals(method.getName()) && args!=null && args.length==1 && args[0] instanceof android.view.KeyEvent
                    && ((android.view.KeyEvent)args[0]).getAction()==android.view.KeyEvent.ACTION_DOWN){
                    View current=visibleVoicePanel(owner,window);VoiceReviewTrackView track=current==null?null:reviewTrack(current);if(track!=null)track.noteInteraction();
                }
                try {return method.invoke(original,args);}catch(java.lang.reflect.InvocationTargetException failure){throw failure.getCause();}
            });
        window.setCallback(callback);outsideWindows.put(window,true);
    }
    private static View visibleVoicePanel(BottomSwipeActivity owner,android.view.Window window){
        if(active.get()!=owner || (reviewOwner.get()!=owner && outputOwner.get()!=owner))return null;
        for(View panel:reviewPanels.keySet()) {
            if(panel.getContext()!=owner || !panel.isShown() || !Boolean.TRUE.equals(reviewPanelStates.get(panel)))continue;
            if(panel.getWindowToken()==window.getDecorView().getWindowToken())return panel;
        }
        return null;
    }
    private static boolean insideView(View view,float x,float y){
        if(view==null || !view.isShown() || view.getScaleX()<=0 || view.getScaleY()<=0)return false;
        int[] pos=new int[2];view.getLocationOnScreen(pos);
        return x>=pos[0] && x<pos[0]+view.getWidth()*view.getScaleX() && y>=pos[1] && y<pos[1]+view.getHeight()*view.getScaleY();
    }
    private static boolean insideVoicePanel(View panel,float x,float y){
        WeakReference<TextView> ref=reviewTexts.get(panel);TextView text=ref==null?null:ref.get();
        WeakReference<EditText> e=text==null?null:mouthEditors.get(text);EditText editor=e==null?null:e.get();
        return insideView(text,x,y) || insideView(panel,x,y) || insideView(editor,x,y);
    }
    static void cancelReviewForDialog(BottomSwipeActivity a,Dialog d) {
        if(reviewOwner.get()==a && reviewStartedInDialog && reviewDialog.get()==d) stop(a);
    }
    static boolean reviewValid(Context c) {
        BottomSwipeActivity a=reviewOwner.get(); if(a==null || active.get()!=a || !foregroundUnlocked(c)) return false;
        Dialog d=reviewDialog.get();
        if(reviewStartedInDialog) return d!=null && d==dialog.get() && d.isShowing() && d.getWindow()!=null && d.getWindow().getDecorView().hasWindowFocus();
        return a.getWindow().getDecorView().hasWindowFocus();
    }
    static boolean localChatVoiceReview(Context c){
        BottomSwipeActivity owner=reviewOwner.get();return owner instanceof LocalChatActivity && ((LocalChatActivity)owner).voiceChatRequested() && reviewValid(c);
    }
    static void finishLocalChatVoice(Context c,String prompt){
        BottomSwipeActivity owner=reviewOwner.get();
        if(!(owner instanceof LocalChatActivity))return;
        LocalChatActivity chat=(LocalChatActivity)owner;
        if(prompt!=null && active.get()==owner && chat.voiceChatRequested() && foregroundUnlocked(c))chat.submitFromVoice(prompt);
        else chat.cancelVoiceChat();
    }
    static boolean openLocalChat(Context c,String prompt) {
        BottomSwipeActivity owner=reviewOwner.get();
        if(owner==null || prompt==null || prompt.trim().isEmpty() || !reviewValid(c))return false;
        try {owner.startActivity(new Intent(owner,LocalChatActivity.class).putExtra(LocalChatActivity.EXTRA_PROMPT,prompt));return true;}
        catch(RuntimeException e){return false;}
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
        t.addOnLayoutChangeListener((v,l,top,r,b,ol,ot,oright,ob) -> v.setPivotY(b-top));
        return t;
    }
    private static LinearLayout reviewPanel(BottomSwipeActivity a,int size,ImageButton anchor) {
        AppUi ui=new AppUi(a,true); float density=a.getResources().getDisplayMetrics().density;
        int pad=ui.dp(a,4), gap=ui.dp(a,4), iconPadding=sharedPage(a)?Math.round((size-40f*voiceScale(a)*density)/2f):ui.dp(a,14);
        LinearLayout panel=new LinearLayout(a); panel.setTag("voice_review_panel"); panel.setOrientation(LinearLayout.HORIZONTAL);panel.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);panel.setClipChildren(false);panel.setClipToPadding(false); panel.setGravity(android.view.Gravity.CENTER);
        panel.setPadding(pad,pad,pad,pad); panel.setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        panel.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        VoiceReviewEyeButton no=new VoiceReviewEyeButton(a); no.setTag("voice_review_no"); no.setImageResource(R.drawable.ic_voice_review_eye); no.setColorFilter(VoiceFaceColors.reply(ui.dark));
        no.setPadding(iconPadding,iconPadding,iconPadding,iconPadding); VoiceButtonStyle.apply(no,ui);
        no.setContentDescription("Batalkan dan selesaikan suara"); no.setTooltipText("Batalkan suara"); no.setOnClickListener(v -> {if(outputOwner.get()==a)finishOutput(a);else stop(a);});
        panel.addView(no,new LinearLayout.LayoutParams(size,size));
        VoiceReviewEyeButton yes=new VoiceReviewEyeButton(a); yes.setTag("voice_review_yes"); yes.setImageResource(R.drawable.ic_voice_review_eye); yes.setColorFilter(VoiceFaceColors.input(ui.dark));
        yes.setPadding(iconPadding,iconPadding,iconPadding,iconPadding); VoiceButtonStyle.apply(yes,ui);
        yes.setContentDescription("Setujui dan selesaikan suara"); yes.setTooltipText("Setujui suara"); yes.setOnClickListener(v -> {if(manualChatEditing && outputOwner.get()==a)approveChatEditor(a);else if(outputOwner.get()==a)finishOutput(a);else approve(a);});
        LinearLayout.LayoutParams last=new LinearLayout.LayoutParams(size,size); last.leftMargin=gap; panel.addView(yes,last);
        panel.setVisibility(View.GONE); reviewPanels.put(panel,new WeakReference<>(anchor)); return panel;
    }
    private static void updateReviewPanels() {
        BottomSwipeActivity owner=outputOwner.get()!=null?outputOwner.get():reviewOwner.get();
        for(View panel:reviewPanels.keySet()) {
            WeakReference<ImageButton> anchorRef=reviewPanels.get(panel); ImageButton anchor=anchorRef==null?null:anchorRef.get();
            if(anchor==null)continue;
            boolean show=owner!=null && panel.getContext()==owner && (outputOwner.get()==owner || VoiceService.mode==VoiceCommands.COMBINED);
            View no=panel.findViewWithTag("voice_review_no"),yes=panel.findViewWithTag("voice_review_yes");
            boolean answer=show && outputOwner.get()==owner;
            if(no!=null){no.setContentDescription(answer?"Tutup jawaban dan hentikan suara":"Batalkan dan selesaikan suara");no.setTooltipText(answer?"Tutup jawaban":"Batalkan suara");}
            if(yes!=null){yes.setContentDescription(answer?(manualChatEditing?"Kirim pertanyaan chat":"Tutup jawaban dan hentikan suara"):"Setujui dan selesaikan suara");yes.setTooltipText(answer?(manualChatEditing?"Kirim pertanyaan":"Tutup jawaban"):"Setujui suara");}
            boolean changed=Boolean.TRUE.equals(reviewPanelStates.get(panel))!=show;
            if(!changed)continue;
            reviewPanelStates.put(panel,show);
            boolean restoreFocus=!show && panel.hasFocus() && anchor.isShown();
            panel.setImportantForAccessibility(show?View.IMPORTANT_FOR_ACCESSIBILITY_AUTO:View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            panel.setEnabled(show);
            if(panel instanceof ViewGroup) {
                ViewGroup group=(ViewGroup)panel;
                for(int i=0;i<group.getChildCount();i++)group.getChildAt(i).setEnabled(show);
            }
            anchor.setImportantForAccessibility(show?View.IMPORTANT_FOR_ACCESSIBILITY_NO:View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
            if(restoreFocus)anchor.requestFocus();
            boolean animate=android.animation.ValueAnimator.areAnimatorsEnabled() && panel.isAttachedToWindow();
            animateFloatingReview(panel,anchor,show,animate);
        }
    }
    /** Children converge on the anchor and expand horizontally; closing reverses after text. */
    private static void animateFloatingReview(View panel,ImageButton anchor,boolean show,boolean animate) {
        android.animation.ValueAnimator old=panelAnimations.remove(panel);if(old!=null)old.cancel();
        final int generation=panelGenerations.containsKey(panel)?panelGenerations.get(panel)+1:1;panelGenerations.put(panel,generation);
        float from=panelProgress.containsKey(panel)?panelProgress.get(panel):(show?0f:1f);
        View yes=panel.findViewWithTag("voice_review_yes"),no=panel.findViewWithTag("voice_review_no");
        VoiceReviewTrackView idleTrack=reviewTrack(panel);if(idleTrack!=null)idleTrack.setIdleEnabled(false);
        for(View eye:new View[]{no,yes})if(eye instanceof VoiceReviewEyeButton)
            ((VoiceReviewEyeButton)eye).setIdleBlinkEnabled(show && animate);
        if(show) {anchor.setAlpha(0f);panel.setVisibility(View.VISIBLE);panel.setAlpha(0f);
            VoiceReviewTrackView track=reviewTrack(panel);if(track!=null){track.setVisibility(View.VISIBLE);track.invalidate();}
            if(animate && yes!=null){yes.setEnabled(false);yes.setClickable(false);}
        }
        Runnable start=() -> {
            if(!java.util.Objects.equals(panelGenerations.get(panel),generation) || Boolean.TRUE.equals(reviewPanelStates.get(panel))!=show)return;
            panel.setAlpha(1f);
            final float ax=anchor.getLeft()+anchor.getWidth()/2f-panel.getLeft();
            // Keep both controls at the anchor's height throughout the slide.
            if(show){panel.setTranslationY(reviewStartY(panel,anchor));invalidateReviewTrack(panel);}
            Runnable finished=() -> {
                if(show && Boolean.TRUE.equals(reviewPanelStates.get(panel))) {
                    if(yes!=null){yes.setEnabled(true);yes.setClickable(true);}
                    WeakReference<TextView> ref=reviewTexts.get(panel);TextView text=ref==null?null:ref.get();
                    if(text!=null)revealSharedTranscript(text);
                    VoiceReviewTrackView activeTrack=reviewTrack(panel);if(activeTrack!=null)activeTrack.setIdleEnabled(true);
                } else if(!show && !Boolean.TRUE.equals(reviewPanelStates.get(panel))) {
                    panel.setVisibility(View.GONE);anchor.setAlpha(1f);
                    VoiceReviewTrackView track=reviewTrack(panel);if(track!=null)track.setVisibility(View.GONE);
                    WeakReference<TextView> ref=reviewTexts.get(panel);TextView text=ref==null?null:ref.get();
                    if(text!=null)adjustDialogVoiceSlot(text);
                }
            };
            java.util.function.Consumer<Float> apply=progress -> {
                panelProgress.put(panel,progress);
                for(View child:new View[]{yes,no})if(child!=null) {
                    child.setTranslationX((ax-(child.getLeft()+child.getWidth()/2f))*(1f-progress));
                    child.setTranslationY(0f);
                }
                if(no!=null)no.setTranslationZ(2f);
                invalidateReviewTrack(panel);
            };
            if(!animate){apply.accept(show?1f:0f);finished.run();return;}
            android.animation.ValueAnimator animator=android.animation.ValueAnimator.ofFloat(from,show?1f:0f);
            panelAnimations.put(panel,animator);animator.setDuration(320);if(!show)animator.setStartDelay(220);
            animator.setInterpolator(show?new android.view.animation.PathInterpolator(.2f,0f,0f,1f):new android.view.animation.PathInterpolator(1f,0f,.8f,1f));
            animator.addUpdateListener(v -> apply.accept((Float)v.getAnimatedValue()));
            animator.addListener(new android.animation.AnimatorListenerAdapter() {
                boolean canceled;
                @Override public void onAnimationCancel(android.animation.Animator a){canceled=true;}
                @Override public void onAnimationEnd(android.animation.Animator a){if(panelAnimations.get(panel)==animator)panelAnimations.remove(panel);if(!canceled)finished.run();}
            });
            apply.accept(from);animator.start();
        };
        // Layout must be complete before reading child coordinates, including a
        // newly visible panel. A generation token rejects interrupted callbacks.
        if(panel.isAttachedToWindow()) {
            android.view.ViewTreeObserver observer=panel.getViewTreeObserver();
            observer.addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
                @Override public boolean onPreDraw() {
                    if(observer.isAlive())observer.removeOnPreDrawListener(this);
                    start.run();return true;
                }
            });
            panel.invalidate();
        } else start.run();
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
    static TextView attachTranscript(BottomSwipeActivity a,FrameLayout root,ImageButton button) {
        TextView text=transcriptView(a);text.setTag("voice_floating_transcript");text.setElevation(0);text.setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        AppUi u=new AppUi(a,true);text.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.createFromAsset(a.getAssets(),"fonts/Nunito.ttf"),android.graphics.Typeface.BOLD));
        text.setTextSize(18*voiceScale(a));text.setGravity(android.view.Gravity.TOP|android.view.Gravity.CENTER_HORIZONTAL);
        text.setBackground(joinedSurface(a,false,false,38f*voiceScale(a)*a.getResources().getDisplayMetrics().density));
        root.addView(text,new FrameLayout.LayoutParams(1,1));
        int initialSize=((FrameLayout.LayoutParams)button.getLayoutParams()).width;
        LinearLayout panel=reviewPanel(a,initialSize,button);panel.setElevation(0);panel.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        VoiceReviewTrackView track=new VoiceReviewTrackView(a,panel,text);track.setVisibility(View.GONE);
        root.addView(track,new FrameLayout.LayoutParams(-1,-1));reviewTracks.put(panel,new WeakReference<>(track));
        TextView mouthPreview=new TextView(a);mouthPreview.setTag("voice_mouth_input_preview");
        mouthPreview.setTextColor(VoiceFaceColors.inputText());mouthPreview.setTextSize(18*voiceScale(a));
        mouthPreview.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.createFromAsset(a.getAssets(),"fonts/Nunito.ttf"),android.graphics.Typeface.BOLD));
        mouthPreview.setIncludeFontPadding(false);mouthPreview.setGravity(android.view.Gravity.TOP|android.view.Gravity.START);
        mouthPreview.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY);mouthPreview.setJustificationMode(android.text.Layout.JUSTIFICATION_MODE_INTER_WORD);
        mouthPreview.setMovementMethod(new android.text.method.ScrollingMovementMethod());mouthPreview.setVerticalScrollBarEnabled(true);
        mouthPreview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);mouthPreview.setVisibility(View.GONE);clipMouthText(mouthPreview);
        root.addView(mouthPreview,new FrameLayout.LayoutParams(0,0));mouthPreviews.put(text,new WeakReference<>(mouthPreview));
        EditText editor=new EditText(new android.view.ContextThemeWrapper(a,u.dark?R.style.VoiceMouthEditorDarkTheme:R.style.VoiceMouthEditorTheme));editor.setTag("voice_mouth_editor");applyMouthInputColor(editor,u.dark);clipMouthText(editor);
        editor.setBackgroundColor(android.graphics.Color.TRANSPARENT);editor.setTextSize(18*voiceScale(a));
        editor.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.createFromAsset(a.getAssets(),"fonts/Nunito.ttf"),android.graphics.Typeface.BOLD));
        editor.setIncludeFontPadding(false);
        editor.setGravity(android.view.Gravity.TOP|android.view.Gravity.START);
        editor.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY);
        editor.setJustificationMode(android.text.Layout.JUSTIFICATION_MODE_INTER_WORD);
        editor.setPadding(0,0,0,0);
        editor.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        editor.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.createFromAsset(a.getAssets(),"fonts/Nunito.ttf"),android.graphics.Typeface.BOLD));
        editor.setSingleLine(false);editor.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(VoiceReviewBuffer.LIMIT)});
        editor.setContentDescription("Teks di dalam mulut suara");editor.setVisibility(View.GONE);
        root.addView(editor,new FrameLayout.LayoutParams(0,0));mouthEditors.put(text,new WeakReference<>(editor));
        // The panel below the current outer mouth is a discard target only during editing.
        final float[] mouthBottom={Float.POSITIVE_INFINITY};
        final float[] down={0f,0f};final boolean[] tracking={false};
        final int touchSlop=android.view.ViewConfiguration.get(a).getScaledTouchSlop();
        text.setOnTouchListener((view,event) -> {
            int action=event.getActionMasked();
            float x=text.getLeft()+event.getX(),y=text.getTop()+event.getY();
            boolean below=VoiceMouthHitGeometry.below(x,y,text.getLeft(),text.getTop(),text.getRight(),text.getBottom(),mouthBottom[0]);
            if(action==android.view.MotionEvent.ACTION_DOWN){
                tracking[0]=canDiscardInput(a,editor) && below;
                if(tracking[0]){down[0]=event.getX();down[1]=event.getY();}return tracking[0];
            }
            if(!tracking[0])return false;
            if(action==android.view.MotionEvent.ACTION_CANCEL || event.getPointerCount()!=1){tracking[0]=false;return true;}
            if(!VoiceMouthHitGeometry.tap(event.getX()-down[0],event.getY()-down[1],touchSlop)){tracking[0]=false;return true;}
            if(action==android.view.MotionEvent.ACTION_UP){tracking[0]=false;if(below)cancelInput(a,editor);return true;}
            return true;
        });
        editor.setOnKeyListener((v,key,event) -> {
            if(key==android.view.KeyEvent.KEYCODE_ESCAPE && event.getAction()==android.view.KeyEvent.ACTION_UP && manualEditing && manualEditor.get()==editor){cancelInput(a,editor);return true;}
            return false;
        });
        editor.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(host,info);
                info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(R.id.voice_cancel_mouth_edit,"Batalkan input teks"));
            }
            @Override public boolean performAccessibilityAction(View host,int action,android.os.Bundle args){
                if(action==R.id.voice_cancel_mouth_edit && manualEditing && manualEditor.get()==editor){cancelInput(a,editor);return true;}
                return super.performAccessibilityAction(host,action,args);
            }
        });
        text.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(host,info);
                if(canDiscardInput(a,editor))info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(R.id.voice_cancel_mouth_edit,"Batalkan input teks"));
            }
            @Override public boolean performAccessibilityAction(View host,int action,android.os.Bundle args){
                if(action==R.id.voice_cancel_mouth_edit && canDiscardInput(a,editor)){cancelInput(a,editor);return true;}
                return super.performAccessibilityAction(host,action,args);
            }
        });
        text.setOnClickListener(v -> openManualEditor(a,text,editor,track));
        editor.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence value,int start,int count,int after){}
            public void onTextChanged(CharSequence value,int start,int before,int count){
                if(!manualEditing || manualEditor.get()!=editor)return;
                transcript=value.toString();if(manualChatEditing)outputText=transcript;mouthTyping=true;text.setText(transcript);track.setMouthText(transcript);clearGreeting();
            }
            public void afterTextChanged(Editable value){}
        });
        root.addView(panel,new FrameLayout.LayoutParams(-2,-2));reviewTexts.put(panel,new WeakReference<>(text));
        Runnable position=() -> {
            if(button.getWidth()==0 || root.getWidth()==0 || root.getHeight()==0)return;
            float density=a.getResources().getDisplayMetrics().density;
            int anchorSize=button.getWidth();
            int gap=Math.max(1,Math.round(4*density*voiceScale(a)));
            // Outer margin is 2.5 mm; the established control inset remains 5 mm.
            int screenMargin=Math.round(root.getWidth()*(2.5f/70.66972f));
            int controlMargin=Math.round(root.getWidth()*(5f/70.66972f));
            int size=Math.max(1,Math.min(anchorSize,Math.max(1,(root.getWidth()-2*screenMargin-2*controlMargin-gap)/2)));
            int panelWidth=2*size+3*gap,panelHeight=size+2*gap;
            if(panel.getPaddingLeft()!=gap || panel.getPaddingTop()!=gap || panel.getPaddingRight()!=gap || panel.getPaddingBottom()!=gap)panel.setPadding(gap,gap,gap,gap);
            int[] bp=new int[2],rp=new int[2];button.getLocationOnScreen(bp);root.getLocationOnScreen(rp);
            int x=bp[0]-rp[0],y=bp[1]-rp[1];
            int visualInset=Math.round(Math.min(7*density,size*.18f));
            float frameInset=Math.min(3*density,size*.08f);
            float mouthReserve=VoiceReviewFaceGeometry.reserve(size,screenMargin,gap,frameInset);
            int usableHeight=root.getHeight();
            if(manualEditing && manualSurface.get()==text){
                android.graphics.Rect visible=new android.graphics.Rect();root.getWindowVisibleDisplayFrame(visible);
                usableHeight=VoiceReviewViewport.height(usableHeight,rp[1],visible.bottom);
            }
            String displayed=manualEditing && manualSurface.get()==text?editor.getText().toString():text.getText().toString();
            int measureWidth=Math.max(1,root.getWidth()-2*screenMargin-2*controlMargin);
            android.text.StaticLayout measured=android.text.StaticLayout.Builder.obtain(displayed,0,displayed.length(),mouthPreview.getPaint(),measureWidth).build();
            int requestedContent=Math.max(Math.round(120*density+mouthReserve),measured.getHeight()+Math.round(5*screenMargin+mouthReserve));
            VoiceReviewLayout layout=VoiceReviewLayout.calculate(root.getWidth(),usableHeight,x,y,anchorSize,panelWidth,panelHeight,size,gap,requestedContent,visualInset,screenMargin,controlMargin);
            for(int i=0;i<panel.getChildCount();i++) {
                View child=panel.getChildAt(i);LinearLayout.LayoutParams cp=(LinearLayout.LayoutParams)child.getLayoutParams();
                int margin=i==0?0:layout.controlGap;
                if(cp.width!=size || cp.height!=size || cp.leftMargin!=margin || cp.topMargin!=0) {
                    cp.width=size;cp.height=size;cp.leftMargin=margin;cp.topMargin=0;child.setLayoutParams(cp);
                }
                int inset=Math.max(0,Math.round((size-size*(40f/SHARED_VOICE_SIZE_DP))/2f));
                if(child.getPaddingLeft()!=inset)child.setPadding(inset,inset,inset,inset);
            }
            FrameLayout.LayoutParams pp=(FrameLayout.LayoutParams)panel.getLayoutParams();
            if(pp.width!=layout.panelWidth || pp.height!=panelHeight || pp.leftMargin!=layout.panelLeft || pp.topMargin!=layout.panelTop) {
                pp.width=layout.panelWidth;pp.height=panelHeight;pp.leftMargin=layout.panelLeft;pp.topMargin=layout.panelTop;panel.setLayoutParams(pp);
            }
            int small=Math.round(12*density),vpad=Math.round(8*density);
            // The controls end at the top of the revealed frame; reserve text below.
            int top=panelHeight+(layout.textTop+layout.textHeight-layout.panelTop-panelHeight)+vpad;
            if(layout.down)top=layout.panelTop-layout.textTop+panelHeight+vpad;
            top+=Math.round(mouthReserve);
            float lift=Math.min(0f,layout.textTop+(layout.textTop+layout.textHeight-layout.panelTop-panelHeight)-layout.panelTop);
            float nx=layout.panelLeft+gap+size/2f, yx=nx+size+layout.controlGap;
            VoiceReviewFaceGeometry mouth=VoiceReviewFaceGeometry.calculate(nx,yx,layout.panelTop+lift+panelHeight,size,screenMargin,gap,frameInset);
            float mouthMax=Math.abs(yx-nx)+size-2*frameInset;
            mouth=track.isEditing()?VoiceReviewFaceGeometry.expandInput(mouth,mouthMax,layout.textTop+layout.textHeight,2*screenMargin,track.mouthProgress())
                :VoiceReviewFaceGeometry.expand(mouth,mouthMax,layout.textTop+layout.textHeight,2*screenMargin,text.getLineHeight(),vpad,track.mouthProgress());
            VoiceMouthPlacement actual=track.currentMouth();
            mouthBottom[0]=actual==null?Float.POSITIVE_INFINITY:actual.top+actual.height;
            int textInset=Math.max(0,Math.round(root.getWidth()/70.66972f));
            boolean positioned=actual!=null && actual.innerWidth()>0 && actual.innerHeight()>0 && text.getScaleY()>=.99f;
            for(TextView field:new TextView[]{mouthPreview,editor}){
                if(field.getPaddingLeft()!=textInset || field.getPaddingTop()!=textInset || field.getPaddingRight()!=textInset || field.getPaddingBottom()!=textInset)
                    field.setPadding(textInset,textInset,textInset,textInset);
                if(actual!=null){FrameLayout.LayoutParams fp=(FrameLayout.LayoutParams)field.getLayoutParams();
                    int ew=actual.innerWidth(),eh=actual.innerHeight(),ex=actual.innerLeft(),ey=actual.innerTop();
                    if(fp.width!=ew || fp.height!=eh || fp.leftMargin!=ex || fp.topMargin!=ey){fp.width=ew;fp.height=eh;fp.leftMargin=ex;fp.topMargin=ey;field.setLayoutParams(fp);}
                }
            }
            editor.setAlpha(positioned?1f:0f);
            mouthPreview.setVisibility(positioned && track.showsInputPreview() && Boolean.TRUE.equals(transcripts.get(text))?View.VISIBLE:View.GONE);
            top=Math.max(top,Math.round(mouth.top+mouth.height+vpad-layout.textTop));
            int bottom=vpad;
            if(text.getPaddingLeft()!=small || text.getPaddingTop()!=top || text.getPaddingRight()!=small || text.getPaddingBottom()!=bottom)text.setPadding(small,top,small,bottom);
            FrameLayout.LayoutParams tp=(FrameLayout.LayoutParams)text.getLayoutParams();
            if(tp.width!=layout.textWidth || tp.height!=layout.textHeight || tp.leftMargin!=layout.textLeft || tp.topMargin!=layout.textTop) {
                tp.width=layout.textWidth;tp.height=layout.textHeight;tp.leftMargin=layout.textLeft;tp.topMargin=layout.textTop;text.setLayoutParams(tp);
            }
            invalidateReviewTrack(panel);
        };
        track.setMouthChanged(position);
        root.getViewTreeObserver().addOnGlobalLayoutListener(position::run);root.post(position);
        updateTranscripts();updateReviewPanels();return text;
    }
    static void addDialogVoiceRow(BottomSwipeActivity a,LinearLayout form) {
        float density=a.getResources().getDisplayMetrics().density;
        int desired=Math.round(SHARED_VOICE_SIZE_DP*voiceScale(a)*density),gap=Math.max(1,Math.round(4*voiceScale(a)*density));
        FrameLayout slot=new FrameLayout(a);
        form.addView(slot,new LinearLayout.LayoutParams(-1,desired+2*gap));
        ImageButton button=button(a,new AppUi(a,true).ink);
        FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(desired,desired,android.view.Gravity.RIGHT|android.view.Gravity.BOTTOM);
        bp.rightMargin=gap;bp.bottomMargin=gap;slot.addView(button,bp);
        TextView text=attachTranscript(a,slot,button);
        dialogVoiceSlots.put(text,new WeakReference<>(slot));
        slot.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,oright,ob) -> {
            int available=r-l;if(available<=0)return;
            int size=Math.max(1,Math.min(desired,Math.max(1,(available-4*gap)/3)));
            FrameLayout.LayoutParams params=(FrameLayout.LayoutParams)button.getLayoutParams();
            if(params.width!=size || params.height!=size){params.width=size;params.height=size;button.setLayoutParams(params);}
            adjustDialogVoiceSlot(text);
        });
        adjustDialogVoiceSlot(text);
    }
    private static void adjustDialogVoiceSlot(TextView text) {
        WeakReference<FrameLayout> ref=dialogVoiceSlots.get(text);FrameLayout slot=ref==null?null:ref.get();
        if(slot==null || slot.getChildCount()==0)return;
        View anchor=slot.getChildAt(0);FrameLayout.LayoutParams bp=(FrameLayout.LayoutParams)anchor.getLayoutParams();
        View panel=panelForText(text);
        float density=slot.getResources().getDisplayMetrics().density;
        int gap=Math.max(1,Math.round(4*density*voiceScale(slot.getContext())));
        int margin=Math.round(slot.getWidth()*(2.5f/70.66972f));
        float inset=Math.min(3*density,bp.width*.08f);
        int content=Boolean.TRUE.equals(transcripts.get(text)) || text.getVisibility()==View.VISIBLE || (panel!=null && panel.getVisibility()==View.VISIBLE)
            ? Math.round(120*density+VoiceReviewFaceGeometry.reserve(bp.width,margin,gap,inset)) : 0;
        ViewGroup.LayoutParams p=slot.getLayoutParams();int height=bp.height+2*bp.bottomMargin+content;
        if(p!=null && p.height!=height){p.height=height;slot.setLayoutParams(p);}
    }
    private static View panelForText(TextView text) {
        for(java.util.Map.Entry<View,WeakReference<TextView>> entry:reviewTexts.entrySet())
            if(entry.getValue()!=null && entry.getValue().get()==text)return entry.getKey();
        return null;
    }
    private static VoiceReviewTrackView reviewTrack(View panel) {
        WeakReference<VoiceReviewTrackView> ref=reviewTracks.get(panel);return ref==null?null:ref.get();
    }
    private static void invalidateReviewTrack(View panel) {VoiceReviewTrackView track=reviewTrack(panel);if(track!=null)track.invalidate();}
    private static void invalidateTextTrack(TextView text) {View panel=panelForText(text);if(panel!=null){VoiceReviewTrackView track=reviewTrack(panel);if(track!=null){track.syncMouthPosition();track.invalidate();}}}
    private static float reviewStartY(View panel,ImageButton anchor) {
        View child=panel.findViewWithTag("voice_review_no");
        if(anchor==null || child==null)return 0f;
        return VoiceReviewTrackGeometry.stageTranslationY(anchor.getTop(),anchor.getHeight(),panel.getTop(),child.getTop(),child.getHeight());
    }
    private static void moveReviewWithText(TextView text,boolean open,boolean animate) {
        View panel=panelForText(text);if(panel==null)return;
        WeakReference<ImageButton> ref=reviewPanels.get(panel);ImageButton anchor=ref==null?null:ref.get();
        panel.animate().cancel();float target=reviewStartY(panel,anchor);
        if(open) {
            int[] parentLocation=new int[2];
            if(!(text.getParent() instanceof View) || text.getParent()!=panel.getParent())return;
            ((View)text.getParent()).getLocationOnScreen(parentLocation);
            float textTop=parentLocation[1]+text.getTop(),baseTop=parentLocation[1]+panel.getTop();
            float bottomGap=textTop+text.getHeight()-(baseTop+panel.getHeight());
            target=Math.min(0f,textTop+bottomGap-baseTop);
        }
        if(!animate){panel.setTranslationY(target);invalidateReviewTrack(panel);return;}
        panel.animate().translationY(target).setUpdateListener(animation -> invalidateReviewTrack(panel)).setStartDelay(0).setDuration(open?320:220)
            .setInterpolator(open?new android.view.animation.PathInterpolator(.2f,0f,0f,1f):new android.view.animation.PathInterpolator(1f,0f,.8f,1f)).start();
    }
    private static void forActiveTracks(java.util.function.Consumer<VoiceReviewTrackView> action){
        BottomSwipeActivity a=active.get();if(a==null)return;
        for(java.util.Map.Entry<View,WeakReference<VoiceReviewTrackView>> entry:reviewTracks.entrySet()) {
            VoiceReviewTrackView track=entry.getValue()==null?null:entry.getValue().get();
            if(entry.getKey().getContext()==a && track!=null)action.accept(track);
        }
    }
    static void clearGreeting(){greetingGeneration++;forActiveTracks(t -> t.setGreeting(false));}
    static void showGreeting(){
        final int generation=++greetingGeneration;forActiveTracks(t -> t.setGreeting(true));
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {if(generation==greetingGeneration)clearGreeting();},2500);
    }
    static void userSpeaking(boolean value){forActiveTracks(t -> t.setUserSpeaking(value));}
    static void noteVoiceInteraction(){forActiveTracks(VoiceReviewTrackView::noteInteraction);}
    static void beginMouthSpeech(String value){clearGreeting();forActiveTracks(t -> t.beginSpeech(value));}
    static void mouthSpeechRange(int start,int end){forActiveTracks(t -> t.speechRange(start,end));}
    static void endMouthSpeech(){forActiveTracks(VoiceReviewTrackView::endSpeech);}
    static boolean hasOutput(BottomSwipeActivity owner){return outputOwner.get()==owner && active.get()==owner && foregroundUnlocked(owner);}
    static boolean showOutput(BottomSwipeActivity owner,String text,Runnable dismiss){
        if(active.get()!=owner || !foregroundUnlocked(owner) || VoiceService.mode!=VoiceCommands.OFF)return false;
        outputOwner=new WeakReference<>(owner);outputText=text;outputDismiss=dismiss;outputGrowth=true;updateTranscripts();updateReviewPanels();return true;
    }
    static boolean showCommandOutput(String text,Runnable dismiss){
        BottomSwipeActivity owner=active.get();
        if(owner==null || !foregroundUnlocked(owner) || VoiceService.mode==VoiceCommands.COMBINED)return false;
        outputOwner=new WeakReference<>(owner);outputText=text;outputDismiss=dismiss;outputGrowth=false;updateTranscripts();updateReviewPanels();return true;
    }
    static void clearCommandOutput(){BottomSwipeActivity owner=outputOwner.get();if(owner!=null && !outputGrowth)clearOutput(owner,false);}
    static void finishOutput(BottomSwipeActivity owner){clearOutput(owner,true);}
    private static void clearOutput(BottomSwipeActivity owner,boolean notify){
        if(outputOwner.get()!=owner)return;if(manualChatEditing)closeManualEditor();outputOwner.clear();outputText=null;outputGrowth=false;Runnable dismiss=outputDismiss;outputDismiss=null;
        endMouthSpeech();updateTranscripts();updateReviewPanels();if(notify && dismiss!=null)dismiss.run();
    }
    private static void openManualEditor(BottomSwipeActivity owner,TextView surface,EditText editor,VoiceReviewTrackView track){
        if(manualEditing){if(manualEditor.get()==editor)editor.requestFocus();return;}
        boolean chat=outputOwner.get()==owner && owner instanceof LocalChatActivity;
        if(active.get()!=owner || !foregroundUnlocked(owner) || surface.getScaleY()<.99f)return;
        if(chat){((LocalChatActivity)owner).prepareFaceInput();transcript="";outputText="";surface.setText("");}
        else {
            if(reviewOwner.get()!=owner || VoiceService.mode!=VoiceCommands.COMBINED || !reviewValid(owner))return;
            if(reviewHadUnsupportedTarget){Toast.makeText(owner,"Kolom asal tidak mendukung dikte.",Toast.LENGTH_SHORT).show();return;}
            EditText target=reviewTextTarget.get();
            if(reviewHadTextTarget && (target==null || focusedText(owner)!=target)){Toast.makeText(owner,"Kolom asal tidak lagi aktif.",Toast.LENGTH_SHORT).show();return;}
            if(target!=null){targetSnapshot=target.getText().toString();targetStart=target.getSelectionStart();targetEnd=target.getSelectionEnd();}
        }
        discardingInput=false;manualEditing=true;manualChatEditing=chat;manualEditor=new WeakReference<>(editor);manualSurface=new WeakReference<>(surface);
        Dialog review=!chat && reviewStartedInDialog?reviewDialog.get():null;
        android.view.Window window=review!=null?review.getWindow():owner.getWindow();
        if(window!=null){manualWindow=new WeakReference<>(window);previousSoftInputMode=window.getAttributes().softInputMode;
            window.setSoftInputMode((previousSoftInputMode & ~android.view.WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST)|android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);}
        clearGreeting();endMouthSpeech();editor.setText(transcript);editor.setSelection(editor.length());
        surface.setTextColor(android.graphics.Color.TRANSPARENT);track.setEditing(true);track.setMouthText(transcript);
        editor.setAlpha(0f);editor.setVisibility(View.VISIBLE);track.syncMouthPosition();editor.requestFocus();
        if(!chat)try {owner.startService(new Intent(owner,VoiceService.class).setAction(VoiceService.ACTION_EDIT));}
        catch(RuntimeException ex){closeManualEditor();stop(owner);Toast.makeText(owner,"Tidak dapat menjeda mikrofon.",Toast.LENGTH_SHORT).show();return;}
        if(chat)updateReviewPanels();
        android.view.inputmethod.InputMethodManager imm=(android.view.inputmethod.InputMethodManager)owner.getSystemService(Context.INPUT_METHOD_SERVICE);
        if(imm!=null)editor.post(() -> {if(manualEditing && manualEditor.get()==editor)imm.showSoftInput(editor,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);});
    }
    private static void approveChatEditor(BottomSwipeActivity owner){
        EditText editor=manualEditor.get();
        if(!manualChatEditing || editor==null || !foregroundUnlocked(owner))return;
        String prompt=editor.getText().toString().trim();
        if(prompt.isEmpty()){Toast.makeText(owner,"Tulis pertanyaan terlebih dahulu.",Toast.LENGTH_SHORT).show();return;}
        if(prompt.length()>1200){Toast.makeText(owner,"Pertanyaan terlalu panjang (maksimum 1200 karakter).",Toast.LENGTH_SHORT).show();return;}
        closeManualEditor();finishOutput(owner);((LocalChatActivity)owner).submitFromFace(prompt);
    }
    private static boolean canDiscardInput(BottomSwipeActivity owner,EditText editor){
        if(manualEditing)return manualEditor.get()==editor;
        return outputOwner.get()!=owner && reviewOwner.get()==owner && VoiceService.mode==VoiceCommands.COMBINED && mouthTyping && !transcript.isEmpty();
    }
    private static void cancelInput(BottomSwipeActivity owner,EditText editor){
        if(!canDiscardInput(owner,editor))return;
        boolean chat=manualChatEditing;discardingInput=!chat;
        closeManualEditor();transcript="";mouthTyping=false;transcriptReply=false;finalVisible=false;transcriptGeneration++;
        if(chat && outputOwner.get()==owner)outputText="";
        clearGreeting();endMouthSpeech();updateTranscripts();updateReviewPanels();
        if(!chat)try {owner.startService(new Intent(owner,VoiceService.class).setAction(VoiceService.ACTION_DISCARD_INPUT));}
        catch(RuntimeException ex){stop(owner);}
        Toast.makeText(owner,"Input dibatalkan; mikrofon tetap berhenti.",Toast.LENGTH_SHORT).show();
    }
    static boolean manualEditing(){return manualEditing && !manualChatEditing;}
    static String manualText(Context c){
        EditText editor=manualEditor.get();
        return manualEditing && editor!=null && editor.isShown() && reviewValid(c) ? editor.getText().toString() : null;
    }
    static void endManualEditing(){closeManualEditor();}
    private static void closeManualEditor(){
        if(!manualEditing)return;manualEditing=false;manualChatEditing=false;
        EditText editor=manualEditor.get();TextView surface=manualSurface.get();manualEditor.clear();manualSurface.clear();targetSnapshot=null;
        if(editor!=null){android.view.inputmethod.InputMethodManager imm=(android.view.inputmethod.InputMethodManager)editor.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if(imm!=null)imm.hideSoftInputFromWindow(editor.getWindowToken(),0);editor.clearFocus();editor.setText("");editor.setVisibility(View.GONE);}
        android.view.Window window=manualWindow.get();manualWindow.clear();if(window!=null)window.setSoftInputMode(previousSoftInputMode);
        if(surface!=null){applyTranscriptColor(surface);View panel=panelForText(surface);VoiceReviewTrackView track=panel==null?null:reviewTrack(panel);if(track!=null)track.setEditing(false);}
    }
    static void showTranscript(String value) { showTranscript(value,false); }
    static void showTranscript(String value,boolean typing) { updateTranscript(value,typing,false); }
    static void showReplyTranscript(String value) { updateTranscript(value,false,true); }
    private static void updateTranscript(String value,boolean typing,boolean reply) {
        BottomSwipeActivity a=active.get();
        if(a==null || !foregroundUnlocked(a) || manualEditing || discardingInput) return;
        mouthTyping=typing;transcriptReply=reply;if(value!=null && !value.trim().isEmpty())clearGreeting();
        transcript=value==null ? "" : value.trim(); if(transcript.length()>VoiceReviewBuffer.LIMIT) transcript=transcript.substring(0,VoiceReviewBuffer.LIMIT)+"…";
        updateTranscripts();
    }
    static void clearTranscript() { closeManualEditor();discardingInput=false;transcriptGeneration++; finalVisible=false; transcript=""; mouthTyping=false;transcriptReply=false; updateTranscripts(); }
    static void showFinalTranscript() {
        BottomSwipeActivity a=active.get();
        if(transcript.isEmpty() || a==null || !foregroundUnlocked(a)) { clearTranscript(); return; }
        finalVisible=true; final int generation=++transcriptGeneration; updateTranscripts();
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> { if(generation==transcriptGeneration) clearTranscript(); },2000);
    }
    private static void updateTranscripts() {
        BottomSwipeActivity owner=active.get();
        for(TextView t:transcripts.keySet()) {
            boolean output=outputOwner.get()!=null && outputOwner.get()==owner;
            boolean show=owner!=null && t.getContext()==owner && (VoiceService.mode!=VoiceCommands.OFF || finalVisible || output);
            t.setText(output?outputText:transcript);
            View panel=panelForText(t);VoiceReviewTrackView track=panel==null?null:reviewTrack(panel);
            String shown=output?outputText:transcript;
            boolean inputInMouth=show && shown!=null && !shown.isEmpty() && !(manualEditing && manualSurface.get()==t);
            WeakReference<TextView> pr=mouthPreviews.get(t);TextView preview=pr==null?null:pr.get();if(preview!=null){preview.setText(inputInMouth?shown:"");preview.setTextColor(output || transcriptReply?VoiceFaceColors.reply(new AppUi(t.getContext(),true).dark):VoiceFaceColors.inputText());}
            if(track!=null){
                track.setInputPreview(inputInMouth);
                track.setExpression(show && output?VoiceExpression.fromReply(outputText):VoiceExpression.Kind.NEUTRAL);
                track.setMouthText(show?shown:"");
            }
            applyTranscriptColor(t);animateSharedTranscript(t,show);invalidateTextTrack(t);
        }
    }
    /** Panel rises from its bottom after the row opens; it closes before the row. */
    private static void animateSharedTranscript(TextView text,boolean show) {
        boolean previous=Boolean.TRUE.equals(transcripts.get(text));if(previous==show)return;
        transcripts.put(text,show);text.animate().cancel();text.setTranslationY(0f);text.setAlpha(1f);text.setScaleX(1f);
        text.setImportantForAccessibility(show?View.IMPORTANT_FOR_ACCESSIBILITY_YES:View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        boolean animate=android.animation.ValueAnimator.areAnimatorsEnabled() && text.isAttachedToWindow();
        if(!show) {
            moveReviewWithText(text,false,animate);
            if(!animate || text.getVisibility()!=View.VISIBLE){text.setVisibility(View.GONE);text.setScaleY(1f);adjustDialogVoiceSlot(text);return;}
            text.setPivotY(text.getHeight());
            text.animate().scaleY(0f).setUpdateListener(animation -> invalidateTextTrack(text)).setStartDelay(0).setDuration(220)
                .setInterpolator(new android.view.animation.PathInterpolator(1f,0f,.8f,1f)).withEndAction(() -> {
                    if(!Boolean.TRUE.equals(transcripts.get(text))){text.setVisibility(View.GONE);text.setScaleY(1f);adjustDialogVoiceSlot(text);}
                }).start();return;
        }
        text.setVisibility(View.VISIBLE);adjustDialogVoiceSlot(text);
        boolean waitForPanel=(VoiceService.mode==VoiceCommands.COMBINED || outputOwner.get()!=null) && animate;
        text.setPivotY(text.getHeight());text.setScaleY(waitForPanel?0f:1f);
    }
    private static void revealSharedTranscript(TextView text) {
        if(!Boolean.TRUE.equals(transcripts.get(text)) || text.getVisibility()!=View.VISIBLE)return;
        text.setPivotY(text.getHeight());
        boolean animate=android.animation.ValueAnimator.areAnimatorsEnabled() && text.isAttachedToWindow();
        moveReviewWithText(text,true,animate);
        if(!animate){text.setScaleY(1f);invalidateTextTrack(text);return;}
        text.animate().cancel();text.animate().scaleY(1f).setUpdateListener(animation -> invalidateTextTrack(text)).setStartDelay(0).setDuration(320)
            .setInterpolator(new android.view.animation.PathInterpolator(.2f,0f,0f,1f)).start();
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
            if(manualEditing) {
                EditText editor=manualEditor.get();
                return reviewValid(c) && editor!=null && editor.hasFocus() && textField(target) && targetSnapshot!=null
                    && targetSnapshot.contentEquals(target.getText()) && targetStart>=0 && targetEnd>=0
                    && targetStart<=target.length() && targetEnd<=target.length() ? 1 : -1;
            }
            return reviewValid(c) && target!=null && focusedText(a)==target ? 1 : -1;
        }
        return focusedText(a)!=null ? 1 : 0;
    }
    static boolean deliverLiteral(Context c,int mode,String value) {
        if(implicitTypingState(c,mode)!=1) return false;
        EditText field=manualEditing && mode==VoiceCommands.COMBINED ? reviewTextTarget.get() : focusedText(active.get());
        if(field==null || value==null || value.isEmpty()) return false;
        Editable text=field.getText(); int start=manualEditing?targetStart:field.getSelectionStart(),end=manualEditing?targetEnd:field.getSelectionEnd();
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
        if (!(v instanceof EditText) || "voice_mouth_editor".equals(v.getTag()) || !v.isShown() || !v.isEnabled() || !v.isFocusable()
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
        if (focused instanceof EditText && focused!=manualEditor.get() && !textField(focused)) { Toast.makeText(a,"Kolom ini tidak mendukung dikte.",Toast.LENGTH_SHORT).show(); return; }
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
