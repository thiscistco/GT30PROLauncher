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
    private static boolean sharedPage(Context c) { return c instanceof SuperAppActivity || c instanceof AppDrawerActivity; }
    private static WeakReference<BottomSwipeActivity> active=new WeakReference<>(null);
    private static WeakReference<Dialog> dialog=new WeakReference<>(null);
    private static WeakReference<BottomSwipeActivity> dialogOwner=new WeakReference<>(null);
    private static int pendingMode=VoiceCommands.OFF;
    private static int wavePhase;
    private static boolean startingCombined;
    private static WeakReference<BottomSwipeActivity> heldOwner=new WeakReference<>(null);
    private static final WeakHashMap<TextView,Boolean> transcripts=new WeakHashMap<>();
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
    }
    static void pause(BottomSwipeActivity activity) {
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
        int padding=Math.round((largePage?(SHARED_VOICE_SIZE_DP-40f*SharedAppearance.iconScale(a))/2f:12f)*a.getResources().getDisplayMetrics().density);
        b.setPadding(padding,padding,padding,padding);
        if(largePage) b.addOnLayoutChangeListener((v,l,t,r,bottom,ol,ot,oright,ob) -> {
            int side=Math.min(r-l,bottom-t);
            int inset=Math.max(0,Math.round((side-side*(40f/SHARED_VOICE_SIZE_DP)*SharedAppearance.iconScale(a))/2f));
            if(v.getPaddingLeft()!=inset) v.setPadding(inset,inset,inset,inset);
        });
        if (a instanceof FarmEditorActivity) {
            b.setOnClickListener(v -> toggle(a,VoiceCommands.COMMAND));
            b.setOnLongClickListener(v -> { menu(a); return true; });
        } else {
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
    /** One floating control on each launcher-owned page; home retains its original icon. */
    static void attachFloatingButton(BottomSwipeActivity a) {
        if (a instanceof MainActivity) return;
        android.widget.FrameLayout content=a.findViewById(android.R.id.content);
        if (content==null || content.findViewWithTag("voice_fab")!=null) return;
        ImageButton button=button(a,new AppUi(a).ink); button.setTag("voice_fab");
        boolean largePage=sharedPage(a);
        int size=Math.round((largePage?SHARED_VOICE_SIZE_DP:56f)*a.getResources().getDisplayMetrics().density);
        int margin=Math.round(16*a.getResources().getDisplayMetrics().density);
        android.widget.FrameLayout.LayoutParams params=new android.widget.FrameLayout.LayoutParams(size,size,android.view.Gravity.BOTTOM|android.view.Gravity.RIGHT);
        params.rightMargin=margin; params.bottomMargin=margin;
        // A decorative, non-interactive sibling keeps the original voice hit target unchanged.
        View frame=null;
        if(largePage) {
            frame=new View(a); frame.setTag("voice_frame"); frame.setClickable(false); frame.setFocusable(false);
            frame.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            android.graphics.drawable.GradientDrawable outline=new android.graphics.drawable.GradientDrawable();
            outline.setShape(android.graphics.drawable.GradientDrawable.OVAL); outline.setColor(android.graphics.Color.TRANSPARENT);
            outline.setStroke(Math.max(1,Math.round(a.getResources().getDisplayMetrics().density)),new AppUi(a).dark ? 0xff74818d : 0xff89929f);
            frame.setBackground(outline);
        }
        content.addView(button,params);
        if(frame!=null) {
            final View ring=frame;
            content.addView(ring,new FrameLayout.LayoutParams(size,size,android.view.Gravity.TOP|android.view.Gravity.LEFT));
            Runnable positionFrame=() -> {
                if(content.getWidth()<=0 || button.getWidth()<=0 || button.getHeight()<=0) return;
                float inset=ClockShadowGeometry.inset(a.getResources().getDisplayMetrics().density,button.getWidth(),button.getHeight());
                int diameter=VoiceFrameGeometry.frameDiameter(content.getWidth(),button.getWidth(),inset);
                float x=VoiceFrameGeometry.start(button.getLeft(),button.getWidth(),diameter);
                float y=VoiceFrameGeometry.start(button.getTop(),button.getHeight(),diameter);
                int left=(int)Math.floor(x), top=(int)Math.floor(y);
                FrameLayout.LayoutParams fp=(FrameLayout.LayoutParams)ring.getLayoutParams();
                if(fp.width!=diameter || fp.height!=diameter || fp.leftMargin!=left || fp.topMargin!=top) {
                    fp.width=diameter; fp.height=diameter; fp.leftMargin=left; fp.topMargin=top; ring.setLayoutParams(fp);
                }
                ring.setTranslationX(x-left); ring.setTranslationY(y-top);
            };
            button.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,oright,ob) -> positionFrame.run());
            content.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,oright,ob) -> positionFrame.run());
            content.post(positionFrame);
        }
        if (!(a instanceof FarmEditorActivity)) attachTranscript(a,content,button);
        // Match preview CSS pixels to the actual width of the home design, across densities.
        Runnable updatePosition=() -> {
            if(content.getWidth()<=0) return;
            float cssPixel=(content.getWidth()/70.9f)*25.4f/96f;
            int shifted=margin+Math.round(10f*cssPixel);
            android.widget.FrameLayout.LayoutParams p=(android.widget.FrameLayout.LayoutParams)button.getLayoutParams();
            int right=largePage ? PageSwitchGeometry.voiceRight(content.getWidth(),a.getResources().getDisplayMetrics().density) : shifted;
            int bottom=largePage ? PageSwitchGeometry.voiceBottom(content.getWidth(),a.getResources().getDisplayMetrics().density) : shifted;
            if(p.rightMargin!=right || p.bottomMargin!=bottom) { p.rightMargin=right; p.bottomMargin=bottom; button.setLayoutParams(p); }
        };
        content.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,oright,ob) -> { if(r-l!=oright-ol) updatePosition.run(); });
        content.post(updatePosition);
    }
    static void setButtonColor(ImageButton b,int color) { buttons.put(b,color); updateButton(b,color); }
    static void refreshButtons() {
        startingCombined=false; updateTranscripts(); updateReviewPanels();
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
        boolean home=b.getContext() instanceof MainActivity;
        int tint=home ? color : (mode==VoiceCommands.COMMAND || mode==VoiceCommands.COMBINED) ? (lightInk ? 0xFFFFB000 : 0xFF9F3D12)
                : mode==VoiceCommands.TYPING ? (lightInk ? 0xFFFF625A : 0xFFA92A1D) : color;
        b.setColorFilter(tint);
        if(home) {
            // Keep the homescreen icon unchanged.
            android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
            bg.setColor(android.graphics.Color.TRANSPARENT); bg.setCornerRadius(12*b.getResources().getDisplayMetrics().density); b.setBackground(bg);
        } else {
            AppUi ui=new AppUi(b.getContext(),false);
            if(sharedPage(b.getContext())) new AppUi(b.getContext(),true).soft(b,ui.control,false,SHARED_VOICE_SIZE_DP/2f);
            else ui.soft(b,ui.control,false,36);
        }
        b.setSelected(mode!=VoiceCommands.OFF);
        String label=mode!=VoiceCommands.OFF ? "Hentikan suara" : "Aktifkan suara";
        String state=mode==VoiceCommands.TYPING ? ". Mode mengetik aktif" : "";
        b.setContentDescription(label+state+(b.getContext() instanceof FarmEditorActivity ? ". Tekan lama untuk pilihan suara" : ". Ketuk atau tahan, lalu setujui atau batalkan"));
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
    static void start(BottomSwipeActivity a, int mode) {
        if (!a.getSharedPreferences("voice_consent",Context.MODE_PRIVATE).getBoolean("accepted",false)) {
            startingCombined=false;
            voiceDialog(a).setTitle("Aktifkan mikrofon?")
                .setMessage("Mikrofon akan mendengarkan berulang kali, termasuk di latar belakang, sampai dihentikan atau Android menghentikannya. Suara dapat dikirim ke penyedia pengenalan suara perangkat. Notifikasi berisi tombol Hentikan. Dikte hanya di kolom launcher dan aplikasi bawaannya. Pengenalan pemilik belum tersedia: suara orang lain juga dapat menjalankan perintah.")
                .setNegativeButton("Batal",null).setPositiveButton("Lanjutkan",(d,w) -> {
                    a.getSharedPreferences("voice_consent",Context.MODE_PRIVATE).edit().putBoolean("accepted",true).apply(); start(a,mode);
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
            startingCombined=false; Toast.makeText(a,"Aktifkan notifikasi launcher di setelan agar tombol Hentikan tersedia.",Toast.LENGTH_LONG).show(); return;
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
        } catch (RuntimeException e) { startingCombined=false; Toast.makeText(a,"Suara tidak dapat dimulai. Coba saat launcher terbuka.",Toast.LENGTH_LONG).show(); }
    }
    static void permissionResult(BottomSwipeActivity a, int requestCode) {
        if (requestCode!=AUDIO_PERMISSION) return;
        int requested=pendingMode; pendingMode=VoiceCommands.OFF;
        boolean audio=a.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED;
        boolean notification=Build.VERSION.SDK_INT<33 || a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;
        if (requested!=VoiceCommands.OFF && audio && notification) start(a,requested);
        else Toast.makeText(a,"Izin mikrofon dan notifikasi diperlukan. Aktifkan di setelan aplikasi.",Toast.LENGTH_LONG).show();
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
    private static void finishHold(Context c) {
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
        TextView t=new TextView(context); AppUi ui=new AppUi(context);
        t.setTypeface(android.graphics.Typeface.createFromAsset(context.getAssets(),"fonts/Doto.ttf"));
        t.setTextColor(ui.ink); t.setTextSize(13); t.setPadding(ui.dp(context,12),ui.dp(context,8),ui.dp(context,12),ui.dp(context,8));
        t.setMaxLines(1500); t.setMovementMethod(new android.text.method.ScrollingMovementMethod()); ui.soft(t,ui.control,false,12);
        t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES); t.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        t.setVisibility(View.GONE); transcripts.put(t,Boolean.FALSE);
        t.addOnLayoutChangeListener((v,l,top,r,b,ol,ot,oright,ob) -> v.setPivotX(r-l));
        return t;
    }
    private static LinearLayout reviewPanel(BottomSwipeActivity a,int size,ImageButton anchor) {
        AppUi ui=new AppUi(a); float density=a.getResources().getDisplayMetrics().density;
        int pad=ui.dp(a,4), gap=ui.dp(a,4), iconPadding=sharedPage(a)?Math.round((size-40f*SharedAppearance.iconScale(a)*density)/2f):ui.dp(a,14);
        LinearLayout panel=new LinearLayout(a); panel.setTag("voice_review_panel"); panel.setOrientation(LinearLayout.VERTICAL); panel.setGravity(android.view.Gravity.CENTER);
        panel.setPadding(pad,pad,pad,pad); panel.setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        float corner=sharedPage(a)?(size/density)/2f:36f;
        panel.setBackground(new ClockSurfaceDrawable(density,ui.control,ui.dark,false,false,36));
        ImageButton yes=new ImageButton(a); yes.setImageResource(sharedPage(a) ? R.drawable.ic_voice_review_save_rounded : R.drawable.ic_voice_review_save); yes.setColorFilter(ui.dark?0xFF9BCDA8:0xFF466D51);
        yes.setPadding(iconPadding,iconPadding,iconPadding,iconPadding); if(sharedPage(a)) ui.soft(yes,ui.control,false,corner); else ui.soft(yes,ui.control,false,36);
        yes.setContentDescription("Setujui dan selesaikan suara"); yes.setOnClickListener(v -> approve(a));
        panel.addView(yes,new LinearLayout.LayoutParams(size,size));
        ImageView wave=new ImageView(a); wave.setBackgroundColor(android.graphics.Color.TRANSPARENT); wave.setImageDrawable(new VoiceWaveDrawable(a,sharedPage(a))); wave.setColorFilter(ui.ink);
        wave.setPadding(iconPadding,iconPadding,iconPadding,iconPadding); wave.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO); reviewWaves.put(wave,Boolean.TRUE);
        LinearLayout.LayoutParams mid=new LinearLayout.LayoutParams(size,size); mid.topMargin=gap; panel.addView(wave,mid);
        ImageButton no=new ImageButton(a); no.setImageResource(sharedPage(a) ? R.drawable.ic_voice_review_cancel_rounded : R.drawable.ic_voice_review_cancel); no.setColorFilter(ui.dark?0xFFE7A5A5:0xFF9A5151);
        no.setPadding(iconPadding,iconPadding,iconPadding,iconPadding); if(sharedPage(a)) ui.soft(no,ui.control,false,corner); else ui.soft(no,ui.control,false,36);
        no.setContentDescription("Batalkan dan selesaikan suara"); no.setOnClickListener(v -> stop(a));
        LinearLayout.LayoutParams bottom=new LinearLayout.LayoutParams(size,size); bottom.topMargin=gap; panel.addView(no,bottom);
        panel.setVisibility(View.GONE); reviewPanels.put(panel,new WeakReference<>(anchor)); return panel;
    }
    private static void setVoiceFrameAlpha(ImageButton anchor,float alpha) {
        if(!sharedPage(anchor.getContext()) || !"voice_fab".equals(anchor.getTag())) return;
        ViewGroup root=(ViewGroup)anchor.getParent();
        View frame=root==null?null:root.findViewWithTag("voice_frame");
        if(frame!=null) frame.setAlpha(alpha);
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
            if(show && slot!=null) { LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)slot.getLayoutParams(); lp.height=full; slot.setLayoutParams(lp); }
            boolean animate=android.animation.ValueAnimator.areAnimatorsEnabled() && panel.isAttachedToWindow();
            boolean sharedFloating=sharedPage(anchor.getContext()) && "voice_fab".equals(anchor.getTag());
            if(sharedFloating) {
                // The check starts exactly at the voice glyph and moves upward with the panel.
                float offset=full-size-Math.round(4*anchor.getResources().getDisplayMetrics().density);
                float current=panel.getTranslationY();
                if(show) {
                    anchor.setAlpha(0f); setVoiceFrameAlpha(anchor,0f); panel.setVisibility(View.VISIBLE); panel.setScaleY(1f); panel.setAlpha(1f);
                    panel.setTranslationY(wasVisible?current:offset);
                    if(animate) panel.animate().translationY(0f).setDuration(320).setInterpolator(new android.view.animation.PathInterpolator(.2f,0f,0f,1f)).withEndAction(null).start();
                    else panel.setTranslationY(0f);
                } else {
                    Runnable finish=() -> { if(!Boolean.TRUE.equals(reviewPanelStates.get(panel))) { panel.setVisibility(View.GONE); panel.setTranslationY(0f); anchor.setAlpha(1f); setVoiceFrameAlpha(anchor,1f); } };
                    if(animate && wasVisible) panel.animate().translationY(offset).setDuration(320).setInterpolator(new android.view.animation.PathInterpolator(1f,0f,.8f,1f)).withEndAction(finish).start();
                    else finish.run();
                }
                continue;
            }
            if(show) {
                panel.setVisibility(View.VISIBLE); panel.setPivotY(full);
                panel.setScaleY(wasVisible?scale:.2f); panel.setAlpha(wasVisible?alpha:0f);
                if(animate) panel.animate().scaleY(1f).alpha(1f).setDuration(320).setInterpolator(new android.view.animation.PathInterpolator(.2f,0f,0f,1f)).withEndAction(null).start();
                else { panel.setScaleY(1f); panel.setAlpha(1f); }
            } else {
                Runnable finish=() -> {
                    if(Boolean.TRUE.equals(reviewPanelStates.get(panel))) return;
                    panel.setVisibility(View.GONE); panel.setScaleY(1f); panel.setAlpha(1f);
                    if(slot!=null) { LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)slot.getLayoutParams(); lp.height=size; slot.setLayoutParams(lp); }
                };
                if(animate && wasVisible) panel.animate().scaleY(.2f).alpha(0f).setDuration(320).setInterpolator(new android.view.animation.PathInterpolator(1f,0f,.8f,1f)).withEndAction(finish).start();
                else finish.run();
            }
        }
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
    static void attachTranscript(BottomSwipeActivity a,FrameLayout root,ImageButton button) {
        TextView text=transcriptView(a); text.setTag("voice_floating_transcript"); text.setElevation(8*a.getResources().getDisplayMetrics().density);
        if(sharedPage(a)) { AppUi u=new AppUi(a); text.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.createFromAsset(a.getAssets(),"fonts/Nunito.ttf"),android.graphics.Typeface.BOLD)); text.setTextSize(18*SharedAppearance.fontScale(a)); text.setGravity(android.view.Gravity.CENTER); text.setMinHeight(u.dp(a,76)); text.setPadding(u.dp(a,12),u.dp(a,8),u.dp(a,50),u.dp(a,8)); u.soft(text,u.control,false,38); }
        root.addView(text,new FrameLayout.LayoutParams(1,-2));
        int size=((FrameLayout.LayoutParams)button.getLayoutParams()).width;
        LinearLayout panel=reviewPanel(a,size,button); panel.setElevation(10*a.getResources().getDisplayMetrics().density);
        root.addView(panel,new FrameLayout.LayoutParams(-2,-2));
        Runnable position=() -> {
            if(button.getWidth()==0 || root.getWidth()==0) return;
            int[] bp=new int[2], rp=new int[2]; button.getLocationOnScreen(bp); root.getLocationOnScreen(rp);
            float density=a.getResources().getDisplayMetrics().density;
            int gap=Math.round(8*density);
            int panelWidth=size+Math.round(8*a.getResources().getDisplayMetrics().density);
            int panelHeight=size*3+Math.round(16*a.getResources().getDisplayMetrics().density);
            int panelLeft=bp[0]-rp[0]+(button.getWidth()-panelWidth)/2;
            int panelTop=Math.max(0,bp[1]-rp[1]+button.getHeight()-panelHeight);
            FrameLayout.LayoutParams pp=(FrameLayout.LayoutParams)panel.getLayoutParams();
            if(pp.width!=panelWidth || pp.height!=panelHeight || pp.leftMargin!=panelLeft || pp.topMargin!=panelTop) {
                pp.width=panelWidth; pp.height=panelHeight; pp.leftMargin=panelLeft; pp.topMargin=panelTop; panel.setLayoutParams(pp);
            }
            int right=sharedPage(a) && VoiceService.mode==VoiceCommands.COMBINED ? panelLeft+panelWidth/2 : (VoiceService.mode==VoiceCommands.COMBINED ? panelLeft : bp[0]-rp[0])-gap;
            // Align visible edges, accounting for the soft drawable's shadow inset.
            // The centered homescreen control cannot satisfy symmetry without
            // collapsing the text, so clamp to keep a usable, non-overlapping box.
            float buttonInset=a instanceof MainActivity ? 0 : ClockShadowGeometry.inset(density,button.getWidth(),button.getHeight());
            float textInset=ClockShadowGeometry.inset(density,Math.max(1,text.getWidth()),Math.max(size,text.getHeight()));
            int left=VoicePanelGeometry.left(root.getWidth(),bp[0]-rp[0],button.getWidth(),buttonInset,textInset,right,Math.round(48*density));
            int width=right-left;
            if(width<=0) { text.setVisibility(View.GONE); return; }
            int maxHeight=Math.max(size,root.getHeight()-gap*2); if(text.getMaxHeight()!=maxHeight) text.setMaxHeight(maxHeight);
            FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)text.getLayoutParams();
            int y=Math.max(0,bp[1]-rp[1]+button.getHeight()-text.getHeight());
            if(p.width!=width || p.leftMargin!=left || p.topMargin!=y) { p.width=width; p.leftMargin=left; p.topMargin=y; text.setLayoutParams(p); }
        };
        root.getViewTreeObserver().addOnGlobalLayoutListener(position::run); root.post(position);
        updateTranscripts(); updateReviewPanels();
    }
    static void addDialogVoiceRow(BottomSwipeActivity a,LinearLayout form) {
        LinearLayout row=new LinearLayout(a); row.setGravity(android.view.Gravity.BOTTOM);
        TextView text=transcriptView(a); text.setTag("voice_dialog_transcript"); row.addView(text,new LinearLayout.LayoutParams(0,-2,1));
        int size=Math.round(48*a.getResources().getDisplayMetrics().density), pad=Math.round(8*a.getResources().getDisplayMetrics().density);
        FrameLayout slot=new FrameLayout(a); row.addView(slot,new LinearLayout.LayoutParams(size+pad,size));
        ImageButton b=button(a,new AppUi(a).ink);
        slot.addView(b,new FrameLayout.LayoutParams(size,size,android.view.Gravity.BOTTOM|android.view.Gravity.CENTER_HORIZONTAL));
        LinearLayout panel=reviewPanel(a,size,b); slot.addView(panel,new FrameLayout.LayoutParams(size+pad,-1,android.view.Gravity.BOTTOM));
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
            if(sharedFloating) animateSharedTranscript(t,show); else animateTranscript(t,show);
        }
    }
    /** Keep the attached command field moving with the cancel button on shared pages. */
    private static void animateSharedTranscript(TextView text,boolean show) {
        boolean previous=Boolean.TRUE.equals(transcripts.get(text));
        if(previous==show) return;
        boolean visible=text.getVisibility()==View.VISIBLE; float current=text.getTranslationY();
        transcripts.put(text,show); text.animate().cancel();
        float offset=(2f*SHARED_VOICE_SIZE_DP+12f)*text.getResources().getDisplayMetrics().density;
        boolean animate=android.animation.ValueAnimator.areAnimatorsEnabled() && text.isAttachedToWindow();
        if(show) {
            text.setVisibility(View.VISIBLE); text.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);text.setAlpha(1f);
            text.setTranslationY(visible?current:offset);
            if(animate)text.animate().translationY(0f).setDuration(320).setInterpolator(new android.view.animation.PathInterpolator(.2f,0f,0f,1f)).withEndAction(null).start();
            else text.setTranslationY(0f);
        } else {
            text.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            Runnable finish=() -> {if(!Boolean.TRUE.equals(transcripts.get(text))) {text.setVisibility(View.GONE);text.setTranslationY(0f);}};
            if(animate && visible)text.animate().translationY(offset).setDuration(320).setInterpolator(new android.view.animation.PathInterpolator(1f,0f,.8f,1f)).withEndAction(finish).start();
            else finish.run();
        }
    }
    /** Reveal toward the left from the button; close back toward the right. */
    private static void animateTranscript(TextView text,boolean show) {
        boolean previous=Boolean.TRUE.equals(transcripts.get(text));
        int hidden="voice_dialog_transcript".equals(text.getTag()) ? View.INVISIBLE : View.GONE;
        if(previous==show) {
            if(!show && text.getVisibility()!=View.VISIBLE && text.getVisibility()!=hidden) text.setVisibility(hidden);
            return;
        }
        boolean wasVisible=text.getVisibility()==View.VISIBLE;
        float currentScale=text.getScaleX(), currentAlpha=text.getAlpha();
        transcripts.put(text,show); text.animate().cancel();
        boolean animate=android.animation.ValueAnimator.areAnimatorsEnabled() && text.isAttachedToWindow();
        if(show) {
            text.setVisibility(View.VISIBLE); text.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            if(!animate) { text.setScaleX(1f); text.setAlpha(1f); return; }
            text.setPivotX(text.getWidth()); text.setScaleX(wasVisible ? currentScale : 0f); text.setAlpha(wasVisible ? currentAlpha : 0f);
            text.post(() -> {
                if(!Boolean.TRUE.equals(transcripts.get(text))) return;
                text.setPivotX(text.getWidth());
                text.animate().scaleX(1f).alpha(1f).setDuration(320).setInterpolator(new android.view.animation.PathInterpolator(.2f,0f,0f,1f)).withEndAction(null).start();
            });
        } else {
            text.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            if(!animate || text.getVisibility()!=View.VISIBLE) { text.setVisibility(hidden); text.setScaleX(1f); text.setAlpha(1f); return; }
            text.setPivotX(text.getWidth());
            text.animate().scaleX(0f).alpha(0f).setDuration(320).setInterpolator(new android.view.animation.PathInterpolator(1f,0f,.8f,1f)).withEndAction(() -> {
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
