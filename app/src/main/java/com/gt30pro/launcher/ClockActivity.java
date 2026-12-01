package com.gt30pro.launcher;

import android.Manifest;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.Calendar;
import java.util.ArrayList;

/** Jam bawaan: alarm, waktu dunia, timer dan stopwatch. */
public class ClockActivity extends SwipeBackActivity {
    @Override protected boolean supportsBottomSwipe() { return true; }
    private int AMBER, MUTED;
    private AppUi ui;
    private AlarmTimeWheel timerHours, timerMinutes, timerSeconds;
    private String[] timerDraft = {"", "", ""};
    private static final String[] TAB_NAMES = {"Jam Dunia", "Alarm", "Timer", "Stopwatch"};
    private static final int[] TAB_IDS = {1,0,2,3};
    private static final int[] TAB_ICONS = {R.drawable.ic_module_clock, R.drawable.ic_clock_alarm, R.drawable.ic_clock_timer, R.drawable.ic_clock_stopwatch};
    private static final String[] CITIES = {"Jakarta", "Makassar", "Jayapura", "Singapore", "Tokyo", "Seoul", "Dubai", "London", "Paris", "New York", "Los Angeles", "Sydney"};
    // Keep the original city indices for existing saved selections. Overseas order is
    // approximate great-circle distance from Jakarta; Indonesian cities come first.
    private static final int[] CITY_ORDER = {0,1,2,3,5,11,4,6,8,7,10,9};
    private static final String[] ZONES = {"Asia/Jakarta", "Asia/Makassar", "Asia/Jayapura", "Asia/Singapore", "Asia/Tokyo", "Asia/Seoul", "Asia/Dubai", "Europe/London", "Europe/Paris", "America/New_York", "America/Los_Angeles", "Australia/Sydney"};
    private static final String[] DAYS = {"Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab"};
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Typeface doto;
    private LinearLayout content, tabs, header;
    private FrameLayout headerActionSlot;
    private HorizontalScrollView tabsScroll;
    private FrameLayout stage;
    private ClockHudView hud;
    private ScrollView panelScroll;
    private View alignedFab;
    private long lastHudSecond = -1, lastHudTimerSecond = -1, lastHudStopwatchMs = -1;
    private boolean lastHudWasTimer, lastHudPaused;
    private TextView headerLabel;
    private LinearLayout timerPresets;
    private HorizontalScrollView stopwatchActions;
    private float hudSwipeX, hudSwipeY;
    private boolean hudSwipeCandidate;
    private ImageButton timerPlay;
    private String timerButtonLabel = "";
    private FrameLayout rootContainer, alarmInfoOverlay;
    private LinearLayout pageContainer;
    private View alarmInfoAnchor, alarmInfoVoice;
    private LinearLayout worldList;
    private CityScrollIndicator alarmListIndicator;
    private FrameLayout cityChooser;
    private ImageButton worldChooseButton;
    private TextView[] cityChooserTimes;
    private long lastCitySecond=-1;
    private int tab = 1;
    private String editingSound = Settings.System.DEFAULT_ALARM_ALERT_URI.toString();
    private ImageButton soundButton;
    private LinearLayout alarmEditor;
    private FrameLayout alarmOverlay;
    private ScrollView alarmEditorScroll;
    private ImageButton alarmAddButton, alarmCloseButton;
    private long swAccumulated, swStarted;
    private boolean swRunning;
    private JSONArray laps = new JSONArray();
    private long lastWorldSecond = -1, lastAlarmSecond = -1;
    private final ArrayList<AlarmRow> alarmRows = new ArrayList<>();
    private static final class AlarmRow {
        final int id; final TextView countdown; final Switch enabled; boolean updating;
        AlarmRow(int id, TextView countdown, Switch enabled) { this.id=id; this.countdown=countdown; this.enabled=enabled; }
    }
    private boolean awaitingExactPermission;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            updateLive();
            handler.postDelayed(this, 50);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        doto = Typeface.createFromAsset(getAssets(), "fonts/Doto.ttf");
        restoreStopwatch();
        ui = new AppUi(this); AMBER=ui.ink; MUTED=ui.muted; ui.window(this);
        if (state != null) {
            int savedTab=state.getInt("clock_tab",1); tab=savedTab>=0 && savedTab<=3 ? savedTab : 1;
            String[] saved=state.getStringArray("timer_draft"); if (saved != null && saved.length == 3) timerDraft=saved;
        }
        FrameLayout root = new FrameLayout(this); root.setBackgroundColor(ui.canvas);
        LinearLayout page = new LinearLayout(this); pageContainer=page; page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(24), dp(20), dp(16)); root.addView(page, new FrameLayout.LayoutParams(-1, -1));
        AppUi.pageInsets(root,page,16);
        header=ui.header(this, doto, "Jam Dunia");
        soft(header.getChildAt(0),ui.control,false,false);
        header.getChildAt(0).setOnClickListener(v -> { hideTimerKeyboard(); finish(); });
        headerLabel=(TextView)header.getChildAt(1);
        headerLabel.setGravity(Gravity.CENTER_VERTICAL);
        headerLabel.getLayoutParams().height=dp(48);
        headerActionSlot=new FrameLayout(this);
        header.addView(headerActionSlot,new LinearLayout.LayoutParams(dp(48),dp(48)));
        page.addView(header);
        stage = new FrameLayout(this); LinearLayout.LayoutParams stageParams=new LinearLayout.LayoutParams(-1,0,1); stageParams.bottomMargin=dp(24); page.addView(stage,stageParams);
        hud = new ClockHudView(this,ui,doto); stage.addView(hud,new FrameLayout.LayoutParams(-1,-1));
        hud.setOnTouchListener(this::handleHudSwipe);
        panelScroll = new ScrollView(this); panelScroll.setFillViewport(false);
        FrameLayout.LayoutParams panelParams=new FrameLayout.LayoutParams(-1,-1); panelParams.leftMargin=dp(8); panelParams.rightMargin=dp(8); panelParams.bottomMargin=dp(16);
        stage.addView(panelScroll,panelParams);
        panelScroll.setVerticalScrollBarEnabled(false);
        alarmListIndicator=new CityScrollIndicator(this,panelScroll,ui); alarmListIndicator.setVisibility(View.GONE);
        stage.addView(alarmListIndicator,new FrameLayout.LayoutParams(dp(24),-1,Gravity.END));
        content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(0, dp(8), 0, dp(20)); panelScroll.addView(content);
        stage.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,oright,ob) -> { positionTabs(); stage.post(this::alignBottomControls); });
        tabsScroll = new HorizontalScrollView(clockScrollContext()); tabsScroll.setHorizontalScrollBarEnabled(true); tabsScroll.setScrollbarFadingEnabled(false); tabsScroll.setFillViewport(true); styleClockHorizontalScroll(tabsScroll);
        tabs = new LinearLayout(this); tabs.setOrientation(LinearLayout.HORIZONTAL); tabs.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        tabsScroll.addView(tabs,new FrameLayout.LayoutParams(-1,-1));
        tabsScroll.setBackgroundColor(Color.TRANSPARENT);
        LinearLayout.LayoutParams barParams=new LinearLayout.LayoutParams(-1,dp(64)); barParams.leftMargin=dp(8); barParams.rightMargin=dp(72);
        page.addView(tabsScroll,barParams);
        tabsScroll.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,oright,ob) -> tabsScroll.post(() -> { alignBottomControls(); ensureActiveTabVisible(); }));
        setContentView(root);
        showTab(tab);
        String action=getIntent().getStringExtra("voice_action");
        if (action!=null) { getIntent().removeExtra("voice_action"); handleVoiceAction(action); }
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent); setIntent(intent);
        String action=intent.getStringExtra("voice_action");
        if(action!=null) { intent.removeExtra("voice_action"); handleVoiceAction(action); }
    }
    @Override protected boolean handleVoiceAction(String action) {
        if ("alarm".equals(action)) { showTab(0); return true; }
        if ("world".equals(action)) { showTab(1); return true; }
        if ("timer".equals(action)) { showTab(2); return true; }
        if ("stopwatch".equals(action)) { showTab(3); return true; }
        if ("add_alarm".equals(action)) { showTab(0); editAlarm(null); return true; }
        if ("start_stopwatch".equals(action)) { if(!swRunning){swStarted=SystemClock.elapsedRealtime();swRunning=true;saveStopwatch();markHomeClockStarted("stopwatch");} showTab(3); return true; }
        if ("pause_stopwatch".equals(action)) { if(swRunning){swAccumulated=elapsed();swRunning=false;saveStopwatch();} showTab(3); return true; }
        if ("lap".equals(action)) { if(swRunning){laps.put(elapsed());saveStopwatch();} showTab(3); return true; }
        return false;
    }
    /** HUD swipes do not discard an open editor or interfere with right-edge back. */
    private boolean handleHudSwipe(View view, android.view.MotionEvent event) {
        int action=event.getActionMasked();
        if(action==android.view.MotionEvent.ACTION_DOWN) {
            if(cityChooser!=null || (alarmOverlay!=null && alarmOverlay.getVisibility()==View.VISIBLE) || alarmInfoOverlay!=null) return false;
            hudSwipeX=event.getX(); hudSwipeY=event.getY(); hudSwipeCandidate=true; return true;
        }
        if(action==android.view.MotionEvent.ACTION_POINTER_DOWN || action==android.view.MotionEvent.ACTION_CANCEL) { hudSwipeCandidate=false; return true; }
        if(action==android.view.MotionEvent.ACTION_UP) {
            if(hudSwipeCandidate) {
                int target=ClockFeatureSwipe.target(tab,event.getX()-hudSwipeX,event.getY()-hudSwipeY,dp(64));
                if(target!=tab) showTab(target);
            }
            hudSwipeCandidate=false;
        }
        return true;
    }
    private void positionTabs() {
        if (stage.getHeight() <= 0) return;
        float density=getResources().getDisplayMetrics().density;
        int top=Math.round(ClockHudView.frameGap(stage.getWidth(),stage.getHeight(),density)
                + ClockHudView.dialSize(stage.getWidth(),stage.getHeight(),density,true) + dp(4));
        int inset=ClockLayout.contentInset(stage.getWidth(),ClockHudView.dialSize(stage.getWidth(),stage.getHeight(),density,true),density,ClockHudView.frameGap(stage.getWidth(),stage.getHeight(),density));
        // Match the visible header plate and the Super App settings plate.
        LinearLayout.LayoutParams actionParams=(LinearLayout.LayoutParams)headerActionSlot.getLayoutParams();
        int actionMargin=ClockLayout.headerActionMargin(ClockHudView.horizontalFrameGap(stage.getWidth(),density),density,dp(48),0);
        if(actionParams.rightMargin!=actionMargin) { actionParams.rightMargin=actionMargin; headerActionSlot.setLayoutParams(actionParams); }
        FrameLayout.LayoutParams panelParams=(FrameLayout.LayoutParams) panelScroll.getLayoutParams();
        int baseTop=Math.max(0,Math.min(stage.getHeight(),top));
        int panelTop=Math.max(0,Math.min(stage.getHeight(),baseTop+((tab==2 || tab==3)?dp(60):0)));
        if(stopwatchActions!=null) {
            FrameLayout.LayoutParams fixed=(FrameLayout.LayoutParams)stopwatchActions.getLayoutParams();
            if(fixed.topMargin!=baseTop+dp(8) || fixed.leftMargin!=inset || fixed.rightMargin!=inset) {
                fixed.topMargin=baseTop+dp(8); fixed.leftMargin=inset; fixed.rightMargin=inset; stopwatchActions.setLayoutParams(fixed);
            }
        }
        if (panelParams.topMargin != panelTop || panelParams.leftMargin != inset || panelParams.rightMargin != inset) {
            panelParams.topMargin=panelTop; panelParams.leftMargin=inset; panelParams.rightMargin=inset; panelScroll.setLayoutParams(panelParams);
        }
        FrameLayout.LayoutParams indicatorParams=(FrameLayout.LayoutParams)alarmListIndicator.getLayoutParams();
        int indicatorRight=Math.max(0,inset-dp(24));
        if(indicatorParams.topMargin!=panelTop || indicatorParams.rightMargin!=indicatorRight || indicatorParams.bottomMargin!=panelParams.bottomMargin) { indicatorParams.topMargin=panelTop; indicatorParams.rightMargin=indicatorRight; indicatorParams.bottomMargin=panelParams.bottomMargin; alarmListIndicator.setLayoutParams(indicatorParams); }
        if(cityChooser!=null) {
            int margin=ClockLayout.overlayInset(inset,density);
            int bottom=ClockLayout.overlayBottomInset(stage.getHeight(),panelTop,ClockHudView.dialSize(stage.getWidth(),stage.getHeight(),density,true),density);
            FrameLayout.LayoutParams chooserParams=(FrameLayout.LayoutParams)cityChooser.getLayoutParams();
            if(chooserParams.leftMargin!=margin || chooserParams.rightMargin!=margin || chooserParams.topMargin!=panelTop || chooserParams.bottomMargin!=bottom) { chooserParams.setMargins(margin,panelTop,margin,bottom); cityChooser.setLayoutParams(chooserParams); }
        }
        if(alarmOverlay!=null) {
            int margin=ClockLayout.overlayInset(inset,density);
            int bottom=ClockLayout.overlayBottomInset(stage.getHeight(),panelTop,ClockHudView.dialSize(stage.getWidth(),stage.getHeight(),density,true),density);
            FrameLayout.LayoutParams editorParams=(FrameLayout.LayoutParams)alarmOverlay.getLayoutParams();
            if(editorParams.leftMargin!=margin || editorParams.rightMargin!=margin || editorParams.topMargin!=panelTop || editorParams.bottomMargin!=bottom) { editorParams.setMargins(margin,panelTop,margin,bottom); alarmOverlay.setLayoutParams(editorParams); }
        }
    }
    /** Align the navigation with the HUD and the standard FAB center. */
    private void alignBottomControls() {
        View container=findViewById(android.R.id.content); View fab=container==null?null:container.findViewWithTag("voice_fab");
        if(fab==null) return;
        if(alignedFab!=fab) {
            alignedFab=fab;
            fab.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,oright,ob)->tabsScroll.post(this::alignBottomControls));
        }
        if(fab.getHeight()==0 || stage.getHeight()==0 || tabsScroll.getHeight()==0) return;
        int[] fabPos=new int[2],barPos=new int[2],stagePos=new int[2];
        fab.getLocationInWindow(fabPos); tabsScroll.getLocationInWindow(barPos); stage.getLocationInWindow(stagePos);
        float target=ClockLayout.alignedTranslation(tabsScroll.getTranslationY(),fabPos[1],fab.getHeight(),barPos[1],tabsScroll.getHeight());
        if(Math.abs(target-tabsScroll.getTranslationY())>.5f) tabsScroll.setTranslationY(target);
        LinearLayout.LayoutParams params=(LinearLayout.LayoutParams)stage.getLayoutParams();
        float frameGap=ClockHudView.frameGap(stage.getWidth(),stage.getHeight(),getResources().getDisplayMetrics().density);
        float density=getResources().getDisplayMetrics().density;
        // The first visible feature plate follows the voice textbox's visible edge.
        FrameLayout root=(FrameLayout)container; int[] rootPos=new int[2]; root.getLocationInWindow(rootPos);
        int navLeft=Math.max(0,rootPos[0]+VoiceController.floatingTranscriptVisibleLeft(root,fab)-stagePos[0]-dp(4));
        int navRight=ClockLayout.navigationRightMargin(stage.getWidth(),navLeft,stagePos[0]+stage.getWidth(),fabPos[0],dp(16));
        LinearLayout.LayoutParams nav=(LinearLayout.LayoutParams)tabsScroll.getLayoutParams();
        if(nav.leftMargin!=navLeft || nav.rightMargin!=navRight) { nav.leftMargin=navLeft; nav.rightMargin=navRight; tabsScroll.setLayoutParams(nav); }
        int maxMargin=Math.max(dp(24),stage.getHeight()+params.bottomMargin-dp(96));
        int required=ClockLayout.frameMargin(stagePos[1],stage.getHeight(),params.bottomMargin,frameGap,fabPos[1],dp(12),dp(24),maxMargin);
        if(params.bottomMargin!=required) { params.bottomMargin=required; stage.setLayoutParams(params); }
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        saveTimerDraft(); state.putInt("clock_tab",tab); state.putStringArray("timer_draft",timerDraft); super.onSaveInstanceState(state);
    }
    private void saveTimerDraft() {
        if (timerHours != null) timerDraft = new String[]{String.valueOf(timerHours.getValue()), String.valueOf(timerMinutes.getValue()), String.valueOf(timerSeconds.getValue())};
    }
    private TextView text(String value, int size, int color) {
        TextView v = new TextView(this); v.setText(value); v.setTextSize(size); v.setTextColor(color);
        v.setTypeface(doto); v.setFontVariationSettings("'wght' 800"); return v;
    }
    private ClockSurfaceDrawable bg(int color, boolean recessed, boolean outline) {
        return new ClockSurfaceDrawable(getResources().getDisplayMetrics().density,color,ui.dark,recessed,outline,12f,null,true,!outline);
    }
    private void soft(View view,int color,boolean recessed,boolean outline) {
        StateListDrawable states=new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed},bg(color,true,outline));
        states.addState(new int[]{},bg(color,recessed,outline));
        view.setBackgroundTintList(null); AppUi.shadowLayer(view,true); view.setBackground(states);
    }
    private void timeIcon(ImageButton button) {
        android.graphics.drawable.Drawable original=button.getDrawable();
        if(original!=null && original.getConstantState()!=null) {
            button.clearColorFilter(); button.setImageDrawable(new ClockIconDrawable(original,ui.dark,ui.ink,getResources().getDisplayMetrics().density));
        }
    }
    private AlertDialog.Builder clockDialog() {
        return new AlertDialog.Builder(this,ui.dark ? R.style.LauncherDialogDark : R.style.LauncherDialogLight) {
            @Override public AlertDialog show() {
                AlertDialog dialog=super.show();
                if(dialog.getWindow()!=null) {
                    dialog.getWindow().getDecorView().setLayerType(View.LAYER_TYPE_SOFTWARE,null);
                    dialog.getWindow().setBackgroundDrawable(bg(ui.card,false,true));
                }
                TextView message=dialog.findViewById(android.R.id.message); if(message!=null) { message.setTypeface(doto); message.setTextColor(ui.ink); }
                int titleId=getResources().getIdentifier("alertTitle","id","android");
                View title=titleId==0 ? null : dialog.findViewById(titleId);
                if(title instanceof TextView) { ((TextView)title).setTypeface(doto); ((TextView)title).setTextColor(ui.ink); }
                for(int which:new int[]{AlertDialog.BUTTON_POSITIVE,AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_NEUTRAL}) {
                    TextView action=dialog.getButton(which); if(action!=null) { action.setTypeface(doto); action.setTextColor(ui.ink); soft(action,ui.control,false,false); }
                }
                VoiceController.watchDialog(ClockActivity.this,dialog); return dialog;
            }
        };
    }
    private void ensureActiveTabVisible() {
        for(int i=0;i<tabs.getChildCount();i++) {
            View item=tabs.getChildAt(i); if(!item.isSelected()) continue;
            int start=item.getLeft(), end=item.getRight(), scroll=tabsScroll.getScrollX(), width=tabsScroll.getWidth();
            if(end>scroll+width) tabsScroll.scrollTo(end-width,0); else if(start<scroll) tabsScroll.scrollTo(start,0);
            break;
        }
    }
    private void styleSwitch(Switch value) {
        ColorStateList tint = new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{ui.selected, ui.muted});
        value.setTextColor(ui.ink); value.setTypeface(doto); value.setThumbTintList(tint); value.setTrackTintList(tint); soft(value,ui.control,true,false);
    }
    private void addSpace(LinearLayout box, int dp) { android.view.View v = new android.view.View(this); box.addView(v, new LinearLayout.LayoutParams(1, dp(dp))); }
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private void hideTimerKeyboard() {
        View focused=getCurrentFocus();
        if(focused instanceof EditText && tab==2) {
            android.view.inputmethod.InputMethodManager keyboard=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
            if(keyboard!=null) keyboard.hideSoftInputFromWindow(focused.getWindowToken(),0);
            focused.clearFocus();
        }
    }
    private void showTab(int selected) {
        hideTimerKeyboard(); closeAlarmInfo(false);
        if(stopwatchActions!=null) { stage.removeView(stopwatchActions); stopwatchActions=null; }
        if(cityChooser!=null) closeCityChooser(false);
        if(alarmOverlay!=null) { stage.removeView(alarmOverlay); alarmOverlay=null; alarmEditorScroll=null; alarmCloseButton=null; }
        panelScroll.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        saveTimerDraft(); timerHours = null; timerMinutes = null; timerSeconds = null;
        hud.setEditorOpen(true);
        tab = selected; lastHudSecond=-1; lastHudStopwatchMs=-1; hud.setLineMarker(selected==0 || selected==1 || selected==2); hud.setTimerFinish(0); hud.setNextAlarm(0); tabs.removeAllViews(); content.removeAllViews(); alarmRows.clear(); lastAlarmSecond=-1; alarmEditor=null; soundButton=null; timerPresets = null; timerPlay = null; timerButtonLabel = ""; worldList = null;
        for(int i=0;i<TAB_IDS.length;i++) if(TAB_IDS[i]==selected) { headerLabel.setText(TAB_NAMES[i]); break; }
        // Maintain separate touch targets and a modest extra gap between plates.
        for (int i = 0; i < TAB_NAMES.length; i++) {
            final int index = TAB_IDS[i], slot=i; boolean active=index==selected;
            FrameLayout item=new FrameLayout(this); item.setFocusable(true);
            View plate=new View(this); plate.setDuplicateParentStateEnabled(true); plate.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            soft(plate,ui.control,active,false);
            item.addView(plate,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.CENTER));
            ImageView tabIcon=new ImageView(this); tabIcon.setImageResource(TAB_ICONS[i]); tabIcon.setColorFilter(ui.ink);
            tabIcon.setScaleType(ImageView.ScaleType.FIT_CENTER); tabIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            FrameLayout.LayoutParams iconSlot=new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.CENTER); item.addView(tabIcon,iconSlot);
            item.setOnFocusChangeListener((v,focused) -> {
                android.graphics.drawable.Drawable focus=null;
                if(focused && !active && !v.isInTouchMode()) focus=new SoftFocusDrawable(ui.dark ? Color.WHITE : ui.ink,dp(2),getResources().getDisplayMetrics().density);
                v.setForeground(focus==null ? null : new android.graphics.drawable.InsetDrawable(focus,dp(4)));
            });
            item.setContentDescription(TAB_NAMES[i]+(active?", dipilih":""));
            item.setTooltipText(TAB_NAMES[i]); item.setSelected(active);
            item.setOnClickListener(v -> { showTab(index); tabs.getChildAt(slot).requestFocus(); });
            LinearLayout.LayoutParams tabParams=new LinearLayout.LayoutParams(dp(56),dp(56));
            if(i>0) tabParams.leftMargin=dp(3);
            tabs.addView(item,tabParams);
            if(active) tabs.post(() -> { if(tab==selected && item.getParent()==tabs) ensureActiveTabVisible(); });
        }
        if(selected==1) tabsScroll.post(() -> { if(tab==1) tabsScroll.scrollTo(0,0); });
        headerActionSlot.removeAllViews(); headerActionSlot.setVisibility(View.VISIBLE);
        alarmAddButton=null; worldChooseButton=null;
        panelScroll.setVisibility(View.VISIBLE); alarmListIndicator.setVisibility(View.VISIBLE); panelScroll.scrollTo(0,0); positionTabs();
        if (selected == 0) showAlarms(); else if (selected == 1) showWorld(); else if (selected == 2) showTimer(); else if (selected == 3) showStopwatch();
        updateLive();
    }
    @Override public void onBackPressed() { if(alarmInfoOverlay!=null) { closeAlarmInfo(true); } else if(cityChooser!=null) { closeCityChooser(true); } else if ((tab == 0 || tab == 2) && alarmEditor != null && alarmEditor.getVisibility() == View.VISIBLE) { closeAlarmEditor(); } else if (tab != 1) showTab(1); else super.onBackPressed(); }
    private void requestAlerts() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 41);
        else if (Build.VERSION.SDK_INT >= 24 && !((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).areNotificationsEnabled())
            Toast.makeText(this, "Aktifkan notifikasi launcher agar alarm dan timer berbunyi", Toast.LENGTH_LONG).show();
    }
    private boolean ensureExact() {
        if (ClockAlarms.canSchedule(this)) { requestAlerts(); return true; }
        clockDialog().setTitle("Izin alarm tepat waktu")
                .setMessage("Aktifkan izin alarm & pengingat agar alarm dan timer dapat berbunyi tepat waktu. Setelah kembali, ulangi tindakan jika diperlukan.")
                .setPositiveButton("Buka setelan", (d, w) -> {
                    awaitingExactPermission = true;
                    try { startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName()))); }
                    catch (Exception e) { awaitingExactPermission = false; Toast.makeText(this, "Buka izin alarm di setelan aplikasi", Toast.LENGTH_LONG).show(); }
                }).setNegativeButton("Nanti", null).show();
        return false;
    }
    private void showAlarms() {
        ImageButton add=alarmOption(R.drawable.ic_calendar_add,"Tambah alarm",() -> editAlarm(null));
        compactFeatureButton(add); alarmAddButton=add;
        headerActionSlot.addView(add,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.CENTER));

        setupClockEditor("alarm");
        JSONArray all = ClockAlarms.read(this);
        if (all.length() == 0) content.addView(text("Belum ada alarm. Tambahkan pengingat pertama.", 13, MUTED));
        for (int i = 0; i < all.length(); i++) {
            JSONObject a = all.optJSONObject(i); if (a == null) continue;
            // One recessed, city-sized frame; only its contents scroll on a narrow HUD.
            FrameLayout box=new FrameLayout(this); box.setMinimumHeight(dp(64)); soft(box,ui.card,true,true);
            HorizontalScrollView cardScroll=new HorizontalScrollView(clockScrollContext()); cardScroll.setFillViewport(true); styleClockHorizontalScroll(cardScroll);
            FrameLayout.LayoutParams cardParams=new FrameLayout.LayoutParams(-1,dp(48),Gravity.CENTER_VERTICAL); cardParams.leftMargin=dp(20); cardParams.rightMargin=dp(20); box.addView(cardScroll,cardParams);
            LinearLayout row=new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL); row.setMinimumWidth(dp(200)); cardScroll.addView(row);
            LinearLayout details=new LinearLayout(this); details.setOrientation(LinearLayout.VERTICAL);
            TextView label = text(String.format(Locale.US, "%02d:%02d", a.optInt("hour"), a.optInt("minute")), 17, AMBER);
            label.setContentDescription("Ubah alarm " + label.getText());
            // Focus ring stays on the text; the surrounding city-style card is the only plate.
            label.setOnFocusChangeListener((v,focused) -> {
                GradientDrawable ring=null;
                if(focused && !v.isInTouchMode()) { ring=new GradientDrawable(); ring.setColor(Color.TRANSPARENT); ring.setCornerRadius(dp(4)); ring.setStroke(dp(2),ui.ink); }
                v.setForeground(ring);
            });
            label.setOnTouchListener((v,e) -> { int action=e.getActionMasked(); if(action==MotionEvent.ACTION_DOWN) box.setPressed(true); else if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL) box.setPressed(false); return false; });
            label.setOnClickListener(v -> editAlarm(a));
            LinearLayout timeRow=new LinearLayout(this); timeRow.setGravity(Gravity.CENTER_VERTICAL); timeRow.addView(label);

            String alarmSound=a.optString("sound",Settings.System.DEFAULT_ALARM_ALERT_URI.toString());
            ImageView soundIcon=new ImageView(this); soundIcon.setImageResource(R.drawable.ic_alarm_sound); soundIcon.setColorFilter(ui.muted); soundIcon.setAlpha(alarmSound.isEmpty() ? .4f : 1f); soundIcon.setContentDescription("Nada alarm: " + soundName(alarmSound));
            LinearLayout.LayoutParams soundInfoParams=new LinearLayout.LayoutParams(dp(16),dp(16)); soundInfoParams.leftMargin=dp(8); timeRow.addView(soundIcon,soundInfoParams);
            ImageView vibrationIcon=new ImageView(this); vibrationIcon.setImageResource(R.drawable.ic_alarm_vibrate); vibrationIcon.setColorFilter(ui.muted); vibrationIcon.setAlpha(a.optBoolean("vibrate",true) ? 1f : .4f); vibrationIcon.setContentDescription(a.optBoolean("vibrate",true) ? "Getar aktif" : "Getar tidak aktif");
            LinearLayout.LayoutParams iconParams=new LinearLayout.LayoutParams(dp(16),dp(16)); iconParams.leftMargin=dp(4); timeRow.addView(vibrationIcon,iconParams); details.addView(timeRow);
            LinearLayout meta=new LinearLayout(this); meta.setGravity(Gravity.CENTER_VERTICAL);
            TextView countdown=text("",11,MUTED); countdown.setSingleLine(true); countdown.setEllipsize(TextUtils.TruncateAt.END);
            meta.addView(countdown,new LinearLayout.LayoutParams(0,-2,1));
            TextView daysText=text(Integer.bitCount(a.optInt("days") & 127)+" hari",11,MUTED); daysText.setSingleLine(true); daysText.setEllipsize(TextUtils.TruncateAt.END);
            daysText.setPadding(dp(4),0,0,0); daysText.setContentDescription("Keterangan alarm " + label.getText());
            daysText.setOnClickListener(v -> showAlarmInfo(a.optInt("id"),v)); meta.addView(daysText,new LinearLayout.LayoutParams(0,-2,1));
            details.addView(meta); row.addView(details,new LinearLayout.LayoutParams(0,-2,1));
            Switch enabled = new Switch(this); styleSwitch(enabled);
            int[][] switchStates={new int[]{android.R.attr.state_checked},new int[]{}};
            enabled.setThumbTintList(new ColorStateList(switchStates,new int[]{ui.selectedText,ui.dark ? ui.card : ui.ink}));
            enabled.setTrackTintList(new ColorStateList(switchStates,new int[]{ui.selected,ui.border}));
            enabled.setContentDescription("Alarm " + label.getText()); enabled.setChecked(a.optBoolean("enabled"));
            AlarmRow alarmRow=new AlarmRow(a.optInt("id"),countdown,enabled); alarmRows.add(alarmRow);
            enabled.setOnCheckedChangeListener((v, checked) -> {
                if (alarmRow.updating) return;
                if (checked && !ensureExact()) { v.setChecked(false); return; }
                try {
                    a.put("enabled", checked); ClockAlarms.put(this, a);
                    if (checked) ClockAlarms.schedule(this, a);
                    else {
                        ClockAlarms.cancel(this, a.optInt("id"));
                        ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).cancel(1000000 + a.optInt("id"));
                    }
                } catch (JSONException ignored) { }
                lastAlarmSecond=-1; lastHudSecond=-1; updateAlarmCountdowns(); updateLive();
            }); row.addView(enabled,new LinearLayout.LayoutParams(dp(48),dp(48)));
            ImageButton remove=alarmOption(R.drawable.ic_alarm_delete,"Hapus alarm " + label.getText(),() -> deleteAlarm(a));
            // Keep a 48dp touch target while matching the switch track's compact height.
            android.graphics.drawable.Drawable removePlate=remove.getBackground();
            remove.setBackground(new android.graphics.drawable.InsetDrawable(removePlate,dp(12),dp(12),dp(12),dp(12)));
            remove.setPadding(dp(16),dp(16),dp(16),dp(16));
            row.addView(remove,new LinearLayout.LayoutParams(dp(48),dp(48)));
            content.addView(box,new LinearLayout.LayoutParams(-1,-2)); addSpace(content,8);
        }
    }
    private void showAlarmInfo(int id, View anchor) {
        JSONObject alarm=ClockAlarms.find(this,id); if(alarm==null) return;
        long now=System.currentTimeMillis(), when=alarm.optBoolean("enabled",false) ? ClockAlarms.nextTime(alarm,now) : 0;
        long snooze=ClockAlarms.prefs(this).getLong("snooze_"+id,0);
        if(snooze>now && (when==0 || snooze<when)) when=snooze;
        String remaining=when==0 ? "Alarm tidak aktif" : (!ClockAlarms.canSchedule(this) ? "Izin alarm diperlukan" : ClockTime.countdown(when,now));
        String[] fullDays={"Minggu","Senin","Selasa","Rabu","Kamis","Jumat","Sabtu"};
        StringBuilder selectedDays=new StringBuilder(); int mask=alarm.optInt("days");
        for(int day:new int[]{1,2,3,4,5,6,0}) if((mask & (1<<day))!=0) { if(selectedDays.length()>0) selectedDays.append(", "); selectedDays.append(fullDays[day]); }
        String days=selectedDays.length()==0 ? "Tidak berulang" : selectedDays.toString();
        closeAlarmInfo(false); alarmInfoAnchor=anchor;
        rootContainer=findViewById(android.R.id.content);
        FrameLayout overlay=new FrameLayout(this); alarmInfoOverlay=overlay;
        alarmInfoVoice=rootContainer.findViewWithTag("voice_fab");
        if(alarmInfoVoice!=null) alarmInfoVoice.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        overlay.setOnClickListener(v -> closeAlarmInfo(true));
        rootContainer.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
        pageContainer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        int[] rootPosition=new int[2], panelPosition=new int[2]; rootContainer.getLocationInWindow(rootPosition); panelScroll.getLocationInWindow(panelPosition);
        FrameLayout area=new FrameLayout(this); area.setOnClickListener(v -> closeAlarmInfo(true));
        FrameLayout.LayoutParams areaParams=new FrameLayout.LayoutParams(panelScroll.getWidth(),panelScroll.getHeight());
        areaParams.leftMargin=panelPosition[0]-rootPosition[0]; areaParams.topMargin=panelPosition[1]-rootPosition[1]; overlay.addView(area,areaParams);
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(8),dp(4),dp(8),dp(8)); soft(box,ui.card,false,true); box.setClickable(true);
        FrameLayout.LayoutParams boxParams=new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER); boxParams.leftMargin=dp(8); boxParams.rightMargin=dp(8); area.addView(box,boxParams);
        LinearLayout heading=new LinearLayout(this); heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=text("Keterangan",16,ui.ink); title.setSingleLine(true); title.setEllipsize(TextUtils.TruncateAt.END);
        heading.addView(title,new LinearLayout.LayoutParams(0,dp(48),1));
        ImageButton close=alarmOption(R.drawable.ic_calendar_cancel,"Tutup keterangan",() -> closeAlarmInfo(true)); compactFeatureButton(close); heading.addView(close,new LinearLayout.LayoutParams(dp(48),dp(48))); box.addView(heading);
        ScrollView infoScroll=new ScrollView(this); infoScroll.setFillViewport(false);
        TextView message=text("Jangka waktu sampai alarm berbunyi: " + remaining + "\n\nPengulangan: " + days,14,ui.ink); message.setPadding(dp(4),dp(4),dp(4),dp(4)); infoScroll.addView(message);
        box.addView(infoScroll,new LinearLayout.LayoutParams(-1,Math.max(0,Math.min(dp(140),panelScroll.getHeight()-dp(72)))));
        close.requestFocus();
    }
    private void closeAlarmInfo(boolean restoreFocus) {
        if(alarmInfoOverlay==null) return;
        rootContainer.removeView(alarmInfoOverlay); alarmInfoOverlay=null;
        pageContainer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        if(alarmInfoVoice!=null) alarmInfoVoice.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO); alarmInfoVoice=null;
        if(restoreFocus && alarmInfoAnchor!=null && alarmInfoAnchor.isAttachedToWindow()) alarmInfoAnchor.requestFocus();
        alarmInfoAnchor=null;
    }
    private void deleteAlarm(JSONObject alarm) {
        clockDialog().setMessage("Hapus alarm ini?").setPositiveButton("Hapus", (d,w) -> {
            ClockAlarms.remove(this,alarm.optInt("id"));
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).cancel(1000000+alarm.optInt("id"));
            showTab(0);
        }).setNegativeButton("Batal",null).show();
    }
    private void updateAlarmCountdowns() {
        long now=System.currentTimeMillis();
        for (AlarmRow row : alarmRows) {
            JSONObject a=ClockAlarms.find(this,row.id);
            if (a == null) { row.countdown.setText("Alarm dihapus"); continue; }
            boolean enabled=a.optBoolean("enabled",false);
            if (row.enabled.isChecked()!=enabled) { row.updating=true; row.enabled.setChecked(enabled); row.updating=false; }
            long snooze=ClockAlarms.prefs(this).getLong("snooze_"+row.id,0);
            long when=enabled ? ClockAlarms.nextTime(a,now) : 0;
            if (snooze>now && (when==0 || snooze<when)) when=snooze;
            String value=when==0 ? "—" : (!ClockAlarms.canSchedule(this) ? "Izin alarm diperlukan" : ClockTime.countdown(when,now));
            row.countdown.setText(value);
        }
    }
    private ImageButton alarmOption(int icon, String description, Runnable action) {
        ImageButton v=new ImageButton(this); v.setImageResource(icon); v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        v.setPadding(dp(12),dp(12),dp(12),dp(12)); soft(v,ui.control,false,false); v.setColorFilter(ui.ink);
        v.setContentDescription(description); v.setTooltipText(description); v.setOnClickListener(w -> action.run()); return v;
    }
    /** Match the back button's visible plate and artwork within the same 48dp target. */
    private void compactFeatureButton(ImageButton button) {
        compactSurface(button); button.setPadding(dp(12),dp(12),dp(12),dp(12));
    }
    private void compactSurface(View button) { compactSurface(button,0); }
    private void compactSurface(View button,int inset) {
        StateListDrawable states=new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed},new android.graphics.drawable.InsetDrawable(bg(ui.control,true,false),inset));
        states.addState(new int[]{android.R.attr.state_selected},new android.graphics.drawable.InsetDrawable(bg(ui.control,true,false),inset));
        states.addState(new int[]{},new android.graphics.drawable.InsetDrawable(bg(ui.control,false,false),inset));
        // The platform ImageButton style can add a second elevation shadow around
        // the 48dp hit area. The drawable is the only visible plate/shadow.
        button.setStateListAnimator(null); button.setElevation(0f); button.setTranslationZ(0f);
        button.setBackgroundTintList(null); button.setBackground(states); button.setForeground(null);
        button.setOnFocusChangeListener((v,focused) -> {
            android.graphics.drawable.Drawable focus=null;
            if(focused && !v.isInTouchMode()) focus=new SoftFocusDrawable(ui.ink,dp(2),getResources().getDisplayMetrics().density);
            // Draw the focus ring on the compact plate rather than a second outer frame.
            v.setForeground(focus==null ? null : new android.graphics.drawable.InsetDrawable(focus,inset+dp(4)));
        });
    }
    private void updateSoundDescription() {
        if (soundButton==null) return;
        String description=editingSound.isEmpty() ? "Nada alarm tidak aktif, hening" : "Nada alarm aktif";
        soundButton.setContentDescription(description); soundButton.setTooltipText(description);
        soundButton.setSelected(!editingSound.isEmpty()); soundButton.setColorFilter(ui.ink);
    }
    private android.content.Context clockScrollContext() {
        return new android.view.ContextThemeWrapper(this,ui.dark ? R.style.ClockScrollDark : R.style.ClockScrollLight);
    }
    // Match the city chooser's flat track and raised thumb on constrained rows.
    private void styleClockHorizontalScroll(HorizontalScrollView scroll) {
        scroll.setHorizontalScrollBarEnabled(true); scroll.setScrollbarFadingEnabled(false);
        if(Build.VERSION.SDK_INT>=29) {
            GradientDrawable track=new GradientDrawable(); track.setColor(ui.dark ? 0xFF343434 : 0xFFC9C9C9); track.setCornerRadius(dp(8));
            scroll.setHorizontalScrollbarTrackDrawable(track);
            scroll.setHorizontalScrollbarThumbDrawable(new ClockSurfaceDrawable(getResources().getDisplayMetrics().density,ui.control,ui.dark,false,true,12f,null,true));
            scroll.setScrollBarSize(dp(10));
        }
    }
    private void setupClockEditor(String kind) {
        // Same stage bounds as the city chooser; editor remains scrollable on small screens.
        alarmOverlay=new FrameLayout(this); soft(alarmOverlay,ui.card,false,true); alarmOverlay.setClickable(true); alarmOverlay.setVisibility(View.GONE);
        float density=getResources().getDisplayMetrics().density;
        float frameGap=ClockHudView.frameGap(stage.getWidth(),stage.getHeight(),density);
        int inset=ClockLayout.contentInset(stage.getWidth(),ClockHudView.dialSize(stage.getWidth(),stage.getHeight(),density,true),density,frameGap);
        int margin=ClockLayout.overlayInset(inset,density);
        FrameLayout.LayoutParams overlayParams=new FrameLayout.LayoutParams(-1,-1);
        int chooserTop=((FrameLayout.LayoutParams)panelScroll.getLayoutParams()).topMargin;
        int bottom=ClockLayout.overlayBottomInset(stage.getHeight(),chooserTop,ClockHudView.dialSize(stage.getWidth(),stage.getHeight(),density,true),density);
        overlayParams.setMargins(margin,chooserTop,margin,bottom); stage.addView(alarmOverlay,overlayParams);
        // At rest or at scroll end, 4dp scroll margin + 4dp content padding
        // equals the close button's 8dp margin; both plates have the same inset.
        alarmEditorScroll=new ScrollView(this); alarmEditorScroll.setFillViewport(true); alarmEditorScroll.setVerticalScrollBarEnabled(false);
        FrameLayout.LayoutParams editorScrollParams=new FrameLayout.LayoutParams(-1,-1); editorScrollParams.setMargins(dp(8),dp(64),dp(8),dp(4)); alarmOverlay.addView(alarmEditorScroll,editorScrollParams);
        CityScrollIndicator editorIndicator=new CityScrollIndicator(this,alarmEditorScroll,ui);
        FrameLayout.LayoutParams editorIndicatorParams=new FrameLayout.LayoutParams(dp(24),-1,Gravity.END); editorIndicatorParams.setMargins(0,dp(64),dp(8),dp(4)); alarmOverlay.addView(editorIndicator,editorIndicatorParams);
        alarmEditor=new LinearLayout(this); alarmEditor.setOrientation(LinearLayout.VERTICAL); alarmEditor.setVisibility(View.GONE); alarmEditorScroll.addView(alarmEditor);
        TextView editorTitle=text("Pengaturan " + kind,16,ui.ink); editorTitle.setTag("clock_editor_title"); editorTitle.setGravity(Gravity.CENTER_VERTICAL); editorTitle.setSingleLine(true); editorTitle.setEllipsize(TextUtils.TruncateAt.END);
        FrameLayout.LayoutParams titleParams=new FrameLayout.LayoutParams(-1,dp(48),Gravity.TOP); titleParams.leftMargin=dp(20); titleParams.rightMargin=dp(64); titleParams.topMargin=dp(8); alarmOverlay.addView(editorTitle,titleParams);
        alarmCloseButton=alarmOption(R.drawable.ic_calendar_cancel,"Tutup pengaturan " + kind,this::closeAlarmEditor); compactFeatureButton(alarmCloseButton);
        FrameLayout.LayoutParams closeParams=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.END); closeParams.topMargin=dp(8); closeParams.rightMargin=dp(8); alarmOverlay.addView(alarmCloseButton,closeParams);
    }
    private void editAlarm(JSONObject existing) {
        if (alarmEditor==null) return;
        final int[] hour = {existing == null ? 7 : existing.optInt("hour",7)};
        final int[] minute = {existing == null ? 0 : existing.optInt("minute",0)};
        final int[] days = {existing == null ? 0 : existing.optInt("days",0)};
        final boolean[] vibrate = {existing == null || existing.optBoolean("vibrate",true)};
        editingSound = existing == null ? Settings.System.DEFAULT_ALARM_ALERT_URI.toString() : existing.optString("sound", Settings.System.DEFAULT_ALARM_ALERT_URI.toString());
        alarmEditor.removeAllViews(); alarmEditor.setPadding(dp(8),dp(8),dp(8),dp(4)); alarmEditor.setBackground(null); alarmEditor.setVisibility(View.VISIBLE); alarmOverlay.setVisibility(View.VISIBLE);
        panelScroll.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        hud.setEditorOpen(true); positionTabs(); alarmEditorScroll.scrollTo(0,0); alarmCloseButton.requestFocus();
        View priorDelete=alarmOverlay.findViewWithTag("clock_editor_delete"); if(priorDelete!=null) alarmOverlay.removeView(priorDelete);
        View title=alarmOverlay.findViewWithTag("clock_editor_title"); FrameLayout.LayoutParams titleLayout=(FrameLayout.LayoutParams)title.getLayoutParams(); titleLayout.rightMargin=dp(existing==null ? 64 : 112); title.setLayoutParams(titleLayout);
        if(existing!=null) {
            ImageButton delete=alarmOption(R.drawable.ic_alarm_delete,"Hapus alarm",() -> deleteAlarm(existing)); compactFeatureButton(delete); delete.setTag("clock_editor_delete");
            FrameLayout.LayoutParams deleteLayout=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.END); deleteLayout.topMargin=dp(8); deleteLayout.rightMargin=dp(56); alarmOverlay.addView(delete,deleteLayout);
        }
        soundButton=alarmOption(R.drawable.ic_alarm_sound,"Nada alarm",() -> {
            editingSound=editingSound.isEmpty() ? Settings.System.DEFAULT_ALARM_ALERT_URI.toString() : "";
            updateSoundDescription();
        }); compactFeatureButton(soundButton);
        soundButton.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host,info); info.setCheckable(true); info.setChecked(!editingSound.isEmpty());
            }
        });
        updateSoundDescription();
        ImageButton vibration=alarmOption(R.drawable.ic_alarm_vibrate,"Getar",() -> {}); compactFeatureButton(vibration);
        Runnable updateVibrate=() -> { vibration.setSelected(vibrate[0]); vibration.setColorFilter(ui.ink); vibration.setContentDescription("Getar " + (vibrate[0] ? "aktif" : "tidak aktif")); vibration.setTooltipText("Getar " + (vibrate[0] ? "aktif" : "tidak aktif")); };
        vibration.setOnClickListener(v -> { vibrate[0]=!vibrate[0]; updateVibrate.run(); }); updateVibrate.run();
        FrameLayout wheelFrame=new FrameLayout(this);
        View selectionBand=new View(this); soft(selectionBand,ui.control,true,true);
        // The visible inset plate surrounds the entire 80dp wheel, including its clipped neighbors.
        wheelFrame.addView(selectionBand,new FrameLayout.LayoutParams(-1,dp(88),Gravity.CENTER));
        LinearLayout wheels=new LinearLayout(this); wheels.setGravity(Gravity.CENTER);
        AlarmTimeWheel hours=new AlarmTimeWheel(this,23,hour[0],"Jam",ui.ink,doto), minutes=new AlarmTimeWheel(this,59,minute[0],"Menit",ui.ink,doto);
        wheels.addView(hours,new LinearLayout.LayoutParams(0,dp(80),1));
        TextView separator=text(":",24,AMBER); separator.setGravity(Gravity.CENTER); wheels.addView(separator,new LinearLayout.LayoutParams(dp(24),dp(48)));
        wheels.addView(minutes,new LinearLayout.LayoutParams(0,dp(80),1));
        wheelFrame.addView(wheels,new FrameLayout.LayoutParams(-1,dp(80),Gravity.CENTER)); alarmEditor.addView(wheelFrame); addSpace(alarmEditor,8);
        LinearLayout dayRow=new LinearLayout(this); dayRow.setOrientation(LinearLayout.HORIZONTAL); dayRow.setGravity(Gravity.CENTER);
        final int[] order={1,2,3,4,5,6,0};
        for (int day : order) {
            // Match the action plate when space permits; retain seven equal tap slots.
            FrameLayout daySlot=new FrameLayout(this); daySlot.setFocusable(true);
            daySlot.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host,info); info.setCheckable(true); info.setChecked((days[0] & (1<<day))!=0);
                }
            });
            TextView chip=text(DAYS[day],11,ui.ink); chip.setGravity(Gravity.CENTER); chip.setSingleLine(true);
            chip.setAutoSizeTextTypeUniformWithConfiguration(7,11,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            chip.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO); chip.setDuplicateParentStateEnabled(true); compactSurface(chip);
            daySlot.addView(chip,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.CENTER));
            daySlot.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> {
                int width=Math.min(dp(48),Math.max(0,r-l));
                if(chip.getLayoutParams().width!=width || chip.getLayoutParams().height!=width) {
                    chip.getLayoutParams().width=width; chip.getLayoutParams().height=width;
                    compactSurface(chip); chip.requestLayout();
                }
            });
            Runnable refresh=() -> { boolean selected=(days[0] & (1<<day))!=0; daySlot.setSelected(selected); daySlot.setContentDescription(DAYS[day] + (selected ? ", dipilih" : ", tidak dipilih")); };
            daySlot.setOnClickListener(v -> { days[0]^=1<<day; refresh.run(); });
            daySlot.setOnFocusChangeListener((v,focused) -> {
                android.graphics.drawable.Drawable focus=null;
                if(focused && !v.isInTouchMode()) focus=new SoftFocusDrawable(ui.ink,dp(2),getResources().getDisplayMetrics().density);
                int width=chip.getLayoutParams().width;
                int inner=Math.round(ClockShadowGeometry.inset(getResources().getDisplayMetrics().density,width,width));
                chip.setForeground(focus==null ? null : new android.graphics.drawable.InsetDrawable(focus,inner));
            });
            refresh.run();
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,dp(48),1); dayRow.addView(daySlot,params);
        }
        // Bring the actions slightly closer while keeping their recessed/raised shadows separate.
        alarmEditor.addView(dayRow,new LinearLayout.LayoutParams(-1,dp(48))); addSpace(alarmEditor,4);
        LinearLayout actions=new LinearLayout(this); actions.setGravity(Gravity.CENTER_VERTICAL); actions.setMinimumWidth(dp(192));
        actions.addView(soundButton,new LinearLayout.LayoutParams(dp(48),dp(48)));
        actions.addView(vibration,new LinearLayout.LayoutParams(dp(48),dp(48)));
        actions.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
        ImageButton cancelAlarm=alarmOption(R.drawable.ic_calendar_cancel,"Batal",() -> closeAlarmEditor()); compactFeatureButton(cancelAlarm);
        actions.addView(cancelAlarm,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout.LayoutParams saveParams=new LinearLayout.LayoutParams(dp(48),dp(48));
        ImageButton saveAlarm=alarmOption(R.drawable.ic_calendar_save,"Simpan alarm",() -> {
            boolean enabled=existing == null || existing.optBoolean("enabled",false);
            if (enabled && !ensureExact()) return;
            try {
                JSONObject a = existing == null ? new JSONObject() : existing;
                if (existing == null) a.put("id", ClockAlarms.nextId(this));
                ClockAlarms.cancel(this,a.optInt("id"));
                ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).cancel(1000000 + a.optInt("id"));
                a.put("hour",hours.getValue()); a.put("minute",minutes.getValue()); a.put("days",days[0]); a.put("sound",editingSound); a.put("vibrate",vibrate[0]); a.put("enabled",enabled);
                ClockAlarms.put(this,a);
                if (enabled && !ClockAlarms.schedule(this,a)) Toast.makeText(this,"Alarm belum terjadwal. Periksa izin alarm.",Toast.LENGTH_LONG).show();
                showTab(0);
            } catch (JSONException ignored) { }
        }); compactFeatureButton(saveAlarm); actions.addView(saveAlarm,saveParams);
        // Only the actions scroll horizontally on an exceptionally narrow editor;
        // the seven day slots stay together within the visible editor width.
        alarmEditor.addView(new View(this),new LinearLayout.LayoutParams(1,0,1));
        HorizontalScrollView actionScroll=new HorizontalScrollView(clockScrollContext()); actionScroll.setFillViewport(true); styleClockHorizontalScroll(actionScroll);
        actionScroll.addView(actions); alarmEditor.addView(actionScroll);
    }
    private void closeAlarmEditor() {
        hideTimerKeyboard();
        if (alarmEditor != null) alarmEditor.setVisibility(View.GONE);
        if (alarmOverlay != null) alarmOverlay.setVisibility(View.GONE);
        if (tab==2 && stopwatchActions!=null) stopwatchActions.setVisibility(View.VISIBLE);
        panelScroll.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        if(alarmAddButton!=null) alarmAddButton.requestFocus();
        soundButton=null; hud.setEditorOpen(true); positionTabs();
    }
    private String soundName(String value) {
        if (value.isEmpty()) return "Hening";
        try { Ringtone r = RingtoneManager.getRingtone(this,Uri.parse(value)); return r == null ? "Nada alarm" : r.getTitle(this); }
        catch (Exception e) { return "Nada alarm"; }
    }
    private boolean[] selectedCities() {
        String saved = ClockAlarms.prefs(this).getString("cities", "0,3,4,7");
        return WorldCities.parse(saved,CITIES.length);
    }
    private void showWorld() {
        ImageButton choose=alarmOption(R.drawable.ic_clock_world,"Pilih kota untuk jam dunia",this::chooseWorldCities);
        worldChooseButton=choose; choose.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        compactFeatureButton(choose);
        headerActionSlot.addView(choose,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.CENTER));
        worldList = new LinearLayout(this); worldList.setOrientation(LinearLayout.VERTICAL); content.addView(worldList); lastWorldSecond=-1; updateWorld();
    }
    private void closeCityChooser(boolean restoreFocus) {
        if(cityChooser==null) return;
        stage.removeView(cityChooser); cityChooser=null; cityChooserTimes=null;
        if(restoreFocus && worldChooseButton!=null) worldChooseButton.requestFocus();
    }
    private void updateCityChooserTimes() {
        if(cityChooserTimes==null) return;
        Date now=new Date();
        for(int index : CITY_ORDER) if(cityChooserTimes[index]!=null) {
            SimpleDateFormat format=new SimpleDateFormat("HH:mm",new Locale("id","ID"));
            format.setTimeZone(TimeZone.getTimeZone(ZONES[index]));
            String value=format.format(now); cityChooserTimes[index].setText(value);
            cityChooserTimes[index].setContentDescription("Waktu " + CITIES[index] + " " + value);
        }
    }
    private void chooseWorldCities() {
        if(cityChooser!=null) return;
        boolean[] chosen=selectedCities(); cityChooserTimes=new TextView[CITIES.length]; lastCitySecond=-1;
        FrameLayout overlay=new FrameLayout(this); cityChooser=overlay; overlay.setClickable(true); soft(overlay,ui.card,false,true);
        FrameLayout.LayoutParams overlayParams=new FrameLayout.LayoutParams(-1,-1);
        float density=getResources().getDisplayMetrics().density;
        float frameGap=ClockHudView.frameGap(stage.getWidth(),stage.getHeight(),density);
        int inset=ClockLayout.contentInset(stage.getWidth(),ClockHudView.dialSize(stage.getWidth(),stage.getHeight(),density,true),density,frameGap);
        int margin=ClockLayout.overlayInset(inset,density);
        int chooserTop=((FrameLayout.LayoutParams)panelScroll.getLayoutParams()).topMargin;
        int bottom=ClockLayout.overlayBottomInset(stage.getHeight(),chooserTop,ClockHudView.dialSize(stage.getWidth(),stage.getHeight(),density,true),density);
        overlayParams.setMargins(margin,chooserTop,margin,bottom); stage.addView(overlay,overlayParams);
        // Flat scroll container, slightly below the fixed header; only city rows are recessed.
        FrameLayout well=new FrameLayout(this); well.setBackground(ui.surface(this,ui.card));
        FrameLayout.LayoutParams scrollParams=new FrameLayout.LayoutParams(-1,-1); scrollParams.topMargin=dp(64); scrollParams.bottomMargin=dp(8); scrollParams.leftMargin=dp(8); scrollParams.rightMargin=dp(8);
        overlay.addView(well,scrollParams);
        ScrollView vertical=new ScrollView(this); vertical.setFillViewport(true); vertical.setVerticalScrollBarEnabled(false);
        FrameLayout.LayoutParams listParams=new FrameLayout.LayoutParams(-1,-1); listParams.setMargins(dp(6),dp(6),dp(28),dp(6)); well.addView(vertical,listParams);
        CityScrollIndicator indicator=new CityScrollIndicator(this,vertical,ui);
        FrameLayout.LayoutParams indicatorParams=new FrameLayout.LayoutParams(dp(24),-1,Gravity.END); indicatorParams.setMargins(0,dp(6),dp(4),dp(6)); well.addView(indicator,indicatorParams);
        LinearLayout list=new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); list.setPadding(dp(4),0,dp(4),dp(8));
        for (int index : CITY_ORDER) {
            LinearLayout row=new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL); row.setMinimumHeight(dp(64)); row.setPadding(dp(12),dp(8),dp(12),dp(8)); soft(row,ui.card,true,true);
            TextView city=text(CITIES[index],16,AMBER); city.setGravity(Gravity.CENTER_VERTICAL); city.setPadding(0,0,dp(8),0);
            row.addView(city,new LinearLayout.LayoutParams(0,-2,1));
            TextView time=text("",15,ui.ink); time.setGravity(Gravity.CENTER); time.setSingleLine(true); time.setAutoSizeTextTypeUniformWithConfiguration(10,15,1,android.util.TypedValue.COMPLEX_UNIT_SP); cityChooserTimes[index]=time;
            LinearLayout.LayoutParams timeParams=new LinearLayout.LayoutParams(dp(44),dp(48)); timeParams.rightMargin=dp(2); row.addView(time,timeParams);
            Switch toggle=new Switch(this); styleSwitch(toggle); toggle.setBackgroundColor(Color.TRANSPARENT);
            int[][] states={new int[]{android.R.attr.state_checked},new int[]{}};
            toggle.setThumbTintList(new ColorStateList(states,new int[]{ui.selectedText,ui.dark ? ui.card : ui.ink}));
            toggle.setTrackTintList(new ColorStateList(states,new int[]{ui.selected,ui.border}));
            toggle.setContentDescription(CITIES[index]); toggle.setChecked(chosen[index]);
            toggle.setOnCheckedChangeListener((v,on) -> chosen[index]=on); row.addView(toggle,new LinearLayout.LayoutParams(-2,dp(48)));
            LinearLayout.LayoutParams cityRow=new LinearLayout.LayoutParams(-1,-2); cityRow.bottomMargin=dp(4); list.addView(row,cityRow);
        }
        LinearLayout actions=new LinearLayout(this); actions.setGravity(Gravity.CENTER_VERTICAL);
        TextView cancel=text("Batal",14,ui.ink); cancel.setGravity(Gravity.CENTER); soft(cancel,ui.control,false,false); cancel.setOnClickListener(v->closeCityChooser(true));
        TextView save=text("Simpan",14,ui.ink); save.setGravity(Gravity.CENTER); soft(save,ui.control,false,false);
        save.setOnClickListener(v->{
            ClockAlarms.prefs(this).edit().putString("cities",WorldCities.serialize(chosen)).apply(); closeCityChooser(false); showTab(1);
        });
        actions.addView(cancel,new LinearLayout.LayoutParams(0,dp(48),1)); actions.addView(save,new LinearLayout.LayoutParams(0,dp(48),1)); list.addView(actions);
        vertical.addView(list);
        // Fixed overlay above the scrolling switches: it never scrolls away or obscures a row.
        TextView title=text("Pilih kota",16,ui.ink); title.setGravity(Gravity.CENTER_VERTICAL); title.setSingleLine(true); title.setEllipsize(TextUtils.TruncateAt.END);
        FrameLayout.LayoutParams titleParams=new FrameLayout.LayoutParams(-1,dp(48),Gravity.TOP); titleParams.leftMargin=dp(20); titleParams.rightMargin=dp(64); titleParams.topMargin=dp(8); overlay.addView(title,titleParams);
        ImageButton close=alarmOption(R.drawable.ic_calendar_cancel,"Tutup pilihan kota",()->closeCityChooser(true)); compactFeatureButton(close);
        FrameLayout.LayoutParams closeParams=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.END); closeParams.topMargin=dp(8); closeParams.rightMargin=dp(8); overlay.addView(close,closeParams); close.requestFocus();
        updateCityChooserTimes();
    }
    private void updateWorld() {
        if (worldList == null) return; worldList.removeAllViews(); boolean[] chosen=selectedCities(); Date now=new Date(); boolean any=false;
        for(int i : CITY_ORDER) if(chosen[i]) {
            any=true; TimeZone zone=TimeZone.getTimeZone(ZONES[i]);
            SimpleDateFormat timeFormat=new SimpleDateFormat("HH:mm",new Locale("id","ID")); timeFormat.setTimeZone(zone);
            SimpleDateFormat dateFormat=new SimpleDateFormat("EEE, d MMM",new Locale("id","ID")); dateFormat.setTimeZone(zone);
            LinearLayout row=new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(dp(20),dp(10),dp(20),dp(10)); row.setMinimumHeight(dp(64)); soft(row,ui.card,true,true);
            TextView city=text(CITIES[i],17,AMBER); city.setPadding(0,0,dp(8),0); city.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(city,new LinearLayout.LayoutParams(0,-2,1));
            LinearLayout right=new LinearLayout(this); right.setOrientation(LinearLayout.VERTICAL); right.setGravity(Gravity.END);
            TextView time=text(timeFormat.format(now),17,AMBER); time.setGravity(Gravity.END); time.setSingleLine(true); right.addView(time,new LinearLayout.LayoutParams(-1,-2));
            TextView date=text(dateFormat.format(now),12,MUTED); date.setGravity(Gravity.END); right.addView(date,new LinearLayout.LayoutParams(-1,-2));
            row.addView(right,new LinearLayout.LayoutParams(-2,-2));
            worldList.addView(row,new LinearLayout.LayoutParams(-1,-2)); addSpace(worldList,8);
        }
        if(!any) worldList.addView(text("Pilih kota untuk ditampilkan.",13,MUTED));
    }
    private int draftValue(String value,int max) {
        try { return Math.max(0,Math.min(max,Integer.parseInt(value))); } catch (Exception ignored) { return 0; }
    }
    private void addTimeAction(LinearLayout row,ImageButton button) {
        compactFeatureButton(button); timeIcon(button);
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(dp(48),dp(48));
        if(row.getChildCount()>0) params.leftMargin=dp(8);
        row.addView(button,params);
    }
    private void showTimer() {
        ImageButton add=alarmOption(R.drawable.ic_calendar_add,"Tambah timer",this::editTimer);
        compactFeatureButton(add); alarmAddButton=add; headerActionSlot.addView(add,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.CENTER));
        setupClockEditor("timer");
        HorizontalScrollView actionsScroll=new HorizontalScrollView(clockScrollContext()); actionsScroll.setFillViewport(true); styleClockHorizontalScroll(actionsScroll);
        stopwatchActions=actionsScroll; stage.addView(actionsScroll,new FrameLayout.LayoutParams(-1,dp(48))); positionTabs();
        LinearLayout timerRow=new LinearLayout(this); timerRow.setGravity(Gravity.CENTER); timerRow.setMinimumWidth(dp(104)); actionsScroll.addView(timerRow);
        timerPlay=alarmOption(R.drawable.ic_clock_action_play,"Mulai timer",this::toggleTimer); addTimeAction(timerRow,timerPlay);
        addTimeAction(timerRow,alarmOption(R.drawable.ic_clock_action_stop,"Batalkan timer",()->confirmClockAction("Hentikan timer ini?","Hentikan",()->{ClockAlarms.cancelTimer(this); ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).cancel(2000000); updateLive();})));
        timerPresets=new LinearLayout(this); timerPresets.setOrientation(LinearLayout.VERTICAL); content.addView(timerPresets); renderTimerPresets();
    }
    // Migrate v0.1.268's numeric durations without dropping existing user presets.
    private JSONArray readTimerPresets() {
        JSONArray result=new JSONArray(); boolean migrated=false;
        try {
            JSONArray raw=new JSONArray(ClockAlarms.prefs(this).getString("timer_presets","[]"));
            for(int i=0;i<raw.length();i++) {
                JSONObject item=raw.optJSONObject(i);
                if(item==null && raw.optLong(i)>0) {
                    item=new JSONObject().put("id",java.util.UUID.randomUUID().toString()).put("name","Timer").put("seconds",raw.optLong(i)); migrated=true;
                }
                if(item!=null && item.optLong("seconds")>0 && item.optLong("seconds")<=3599999L && !item.optString("id").isEmpty()) result.put(item);
            }
            if(migrated) ClockAlarms.prefs(this).edit().putString("timer_presets",result.toString()).apply();
        } catch(JSONException ignored) { }
        return result;
    }
    private String formatTimerDuration(long seconds) { return String.format(Locale.US,"%02d:%02d:%02d",seconds/3600,(seconds/60)%60,seconds%60); }
    private void editTimer() { editTimer(null); }
    private void editTimer(JSONObject existing) {
        if(alarmEditor==null) return;
        if(existing!=null && timerBusy() && existing.optString("id").equals(ClockAlarms.prefs(this).getString("timer_selected",""))) { Toast.makeText(this,"Hentikan timer sebelum mengubahnya",Toast.LENGTH_SHORT).show(); return; }
        long initial=existing==null ? 0 : existing.optLong("seconds");
        alarmEditor.removeAllViews(); alarmEditor.setPadding(dp(8),dp(8),dp(8),dp(4)); alarmEditor.setBackground(null); alarmEditor.setVisibility(View.VISIBLE); alarmOverlay.setVisibility(View.VISIBLE); if(stopwatchActions!=null) stopwatchActions.setVisibility(View.GONE);
        panelScroll.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS); alarmEditorScroll.scrollTo(0,0); alarmCloseButton.requestFocus();
        EditText name=new EditText(this); name.setSingleLine(true); name.setHint("Nama timer"); name.setContentDescription("Nama timer"); name.setTextColor(ui.ink); name.setHintTextColor(ui.muted); name.setTextSize(16); name.setPadding(dp(16),0,dp(16),0); name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(60)}); soft(name,ui.control,true,true); if(existing!=null) name.setText(existing.optString("name","Timer")); alarmEditor.addView(name,new LinearLayout.LayoutParams(-1,dp(56)));
        addSpace(alarmEditor,8);
        FrameLayout frame=new FrameLayout(this); View band=new View(this); soft(band,ui.control,true,true); frame.addView(band,new FrameLayout.LayoutParams(-1,dp(88),Gravity.CENTER));
        LinearLayout wheels=new LinearLayout(this); wheels.setGravity(Gravity.CENTER);
        timerHours=new AlarmTimeWheel(this,999,(int)(initial/3600),"Jam timer",ui.ink,doto);
        timerMinutes=new AlarmTimeWheel(this,59,(int)((initial/60)%60),"Menit timer",ui.ink,doto);
        timerSeconds=new AlarmTimeWheel(this,59,(int)(initial%60),"Detik timer",ui.ink,doto);
        wheels.addView(timerHours,new LinearLayout.LayoutParams(0,dp(80),1));
        TextView firstSeparator=text(":",24,AMBER); firstSeparator.setGravity(Gravity.CENTER); wheels.addView(firstSeparator,new LinearLayout.LayoutParams(dp(16),dp(48)));
        wheels.addView(timerMinutes,new LinearLayout.LayoutParams(0,dp(80),1));
        TextView secondSeparator=text(":",24,AMBER); secondSeparator.setGravity(Gravity.CENTER); wheels.addView(secondSeparator,new LinearLayout.LayoutParams(dp(16),dp(48)));
        wheels.addView(timerSeconds,new LinearLayout.LayoutParams(0,dp(80),1));
        frame.addView(wheels,new FrameLayout.LayoutParams(-1,dp(80),Gravity.CENTER));
        HorizontalScrollView wheelScroll=new HorizontalScrollView(clockScrollContext()); wheelScroll.setFillViewport(true); styleClockHorizontalScroll(wheelScroll);
        frame.setMinimumWidth(dp(216)); wheelScroll.addView(frame); alarmEditor.addView(wheelScroll); addSpace(alarmEditor,8);
        LinearLayout actions=new LinearLayout(this); actions.setGravity(Gravity.END);
        ImageButton cancel=alarmOption(R.drawable.ic_calendar_cancel,"Batal",this::closeAlarmEditor); compactFeatureButton(cancel); actions.addView(cancel,new LinearLayout.LayoutParams(dp(48),dp(48)));
        ImageButton save=alarmOption(R.drawable.ic_calendar_save,"Simpan timer",()->{
            long seconds=timerHours.getValue()*3600L+timerMinutes.getValue()*60L+timerSeconds.getValue();
            if(seconds<=0) { Toast.makeText(this,"Pilih durasi timer",Toast.LENGTH_SHORT).show(); return; }
            try {
                String label=name.getText().toString().trim(); if(label.isEmpty()) label="Timer";
                JSONArray saved=readTimerPresets();
                if(existing==null) saved.put(new JSONObject().put("id",java.util.UUID.randomUUID().toString()).put("name",label).put("seconds",seconds));
                else { for(int i=0;i<saved.length();i++) { JSONObject item=saved.optJSONObject(i); if(item!=null && item.optString("id").equals(existing.optString("id"))) { item.put("name",label); item.put("seconds",seconds); break; } } }
                ClockAlarms.prefs(this).edit().putString("timer_presets",saved.toString()).apply(); closeAlarmEditor(); renderTimerPresets();
            } catch(JSONException ignored) { Toast.makeText(this,"Timer tidak dapat disimpan",Toast.LENGTH_SHORT).show(); }
        }); compactFeatureButton(save); LinearLayout.LayoutParams saveParams=new LinearLayout.LayoutParams(dp(48),dp(48)); saveParams.leftMargin=dp(8); actions.addView(save,saveParams);
        alarmEditor.addView(new View(this),new LinearLayout.LayoutParams(1,0,1));
        HorizontalScrollView actionScroll=new HorizontalScrollView(clockScrollContext()); actionScroll.setFillViewport(true); styleClockHorizontalScroll(actionScroll); actionScroll.addView(actions); alarmEditor.addView(actionScroll);
    }
    private long selectedTimerDuration() {
        String id=ClockAlarms.prefs(this).getString("timer_selected",""); JSONArray saved=readTimerPresets();
        for(int i=0;i<saved.length();i++) { JSONObject item=saved.optJSONObject(i); if(item!=null && id.equals(item.optString("id"))) return item.optLong("seconds"); }
        return 0;
    }
    private boolean timerBusy() {
        SharedPreferences p=ClockAlarms.prefs(this);
        return p.getLong("timer_end",0)>System.currentTimeMillis() || p.getLong("timer_paused_ms",0)>0;
    }
    private void setTimerSelection(String id, boolean selected) {
        if(timerBusy()) { Toast.makeText(this,"Hentikan timer sebelum mengubah pilihan",Toast.LENGTH_SHORT).show(); renderTimerPresets(); return; }
        ClockAlarms.prefs(this).edit().putString("timer_selected",selected?id:"").apply(); renderTimerPresets();
    }
    private void deleteTimer(JSONObject item) {
        String id=item.optString("id"), label=item.optString("name","Timer");
        if(timerBusy() && id.equals(ClockAlarms.prefs(this).getString("timer_selected",""))) { Toast.makeText(this,"Hentikan timer sebelum menghapusnya",Toast.LENGTH_SHORT).show(); return; }
        clockDialog().setMessage("Hapus timer " + label + "?").setNegativeButton("Batal",null).setPositiveButton("Hapus",(dialog,which)->{
            JSONArray old=readTimerPresets(), next=new JSONArray(); for(int j=0;j<old.length();j++) { JSONObject candidate=old.optJSONObject(j); if(candidate!=null && !id.equals(candidate.optString("id"))) next.put(candidate); }
            SharedPreferences p=ClockAlarms.prefs(this); SharedPreferences.Editor editor=p.edit().putString("timer_presets",next.toString()); if(id.equals(p.getString("timer_selected",""))) editor.remove("timer_selected"); editor.apply(); renderTimerPresets();
        }).show();
    }
    private void renderTimerPresets() {
        if(timerPresets==null) return; timerPresets.removeAllViews(); JSONArray saved=readTimerPresets(); String selected=ClockAlarms.prefs(this).getString("timer_selected","");
        if(saved.length()==0) timerPresets.addView(text("Belum ada timer. Tambahkan timer pertama.",13,MUTED));
        for(int i=0;i<saved.length();i++) {
            final JSONObject item=saved.optJSONObject(i); if(item==null) continue;
            final String id=item.optString("id"), label=item.optString("name","Timer"); final long seconds=item.optLong("seconds");
            FrameLayout box=new FrameLayout(this); box.setMinimumHeight(dp(64)); soft(box,ui.card,true,true);
            HorizontalScrollView cardScroll=new HorizontalScrollView(clockScrollContext()); cardScroll.setFillViewport(true); styleClockHorizontalScroll(cardScroll);
            FrameLayout.LayoutParams cardParams=new FrameLayout.LayoutParams(-1,dp(48),Gravity.CENTER_VERTICAL); cardParams.leftMargin=dp(20); cardParams.rightMargin=dp(20); box.addView(cardScroll,cardParams);
            LinearLayout row=new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL); row.setMinimumWidth(dp(200)); cardScroll.addView(row);
            LinearLayout details=new LinearLayout(this); details.setOrientation(LinearLayout.VERTICAL);
            TextView time=text(formatTimerDuration(seconds),17,AMBER); time.setSingleLine(true); time.setEllipsize(TextUtils.TruncateAt.END); time.setContentDescription("Ubah timer "+label+" "+formatTimerDuration(seconds)); time.setOnClickListener(v->editTimer(item)); details.addView(time);
            TextView name=text(label,11,MUTED); name.setSingleLine(true); name.setEllipsize(TextUtils.TruncateAt.END); details.addView(name); row.addView(details,new LinearLayout.LayoutParams(0,-2,1));
            Switch choice=new Switch(this); styleSwitch(choice);
            int[][] states={new int[]{android.R.attr.state_checked},new int[]{}};
            choice.setThumbTintList(new ColorStateList(states,new int[]{ui.selectedText,ui.dark ? ui.card : ui.ink}));
            choice.setTrackTintList(new ColorStateList(states,new int[]{ui.selected,ui.border}));
            choice.setContentDescription("Pilih timer " + label); choice.setChecked(id.equals(selected)); choice.setOnCheckedChangeListener((v,checked)->setTimerSelection(id,checked)); row.addView(choice,new LinearLayout.LayoutParams(dp(48),dp(48)));
            ImageButton remove=alarmOption(R.drawable.ic_alarm_delete,"Hapus timer " + label,()->deleteTimer(item));
            android.graphics.drawable.Drawable plate=remove.getBackground(); remove.setBackground(new android.graphics.drawable.InsetDrawable(plate,dp(12),dp(12),dp(12),dp(12))); remove.setPadding(dp(16),dp(16),dp(16),dp(16)); row.addView(remove,new LinearLayout.LayoutParams(dp(48),dp(48)));
            timerPresets.addView(box,new LinearLayout.LayoutParams(-1,dp(64))); addSpace(timerPresets,8);
        }
    }
    private void confirmClockAction(String message,String action,Runnable run) {
        clockDialog().setMessage(message).setPositiveButton(action,(d,w)->run.run()).setNegativeButton("Batal",null).show();
    }
    private void toggleTimer() {
        SharedPreferences p=ClockAlarms.prefs(this); long now=System.currentTimeMillis();
        long end=p.getLong("timer_end",0);
        if(end>now) { ClockAlarms.pauseTimer(this,now); updateLive(); return; }
        long remaining=p.getLong("timer_paused_ms",0);
        if(remaining<=0) remaining=selectedTimerDuration()*1000L;
        if(remaining<=0) { Toast.makeText(this,"Pilih durasi timer",Toast.LENGTH_LONG).show(); return; }
        if(!ensureExact()) return;
        long newEnd=now+remaining;
        // Publish the deadline before scheduling: a very short resumed timer can fire immediately.
        p.edit().putLong("timer_end",newEnd).putBoolean("timer_hud",true).remove("timer_paused_ms").apply();
        if(ClockAlarms.scheduleAt(this,ClockAlarms.TIMER_FIRE,0,newEnd)) { markHomeClockStarted("timer"); updateLive(); }
        else { p.edit().remove("timer_end").putLong("timer_paused_ms",remaining).apply(); updateLive();
            Toast.makeText(this,"Timer belum terjadwal. Periksa izin alarm.",Toast.LENGTH_LONG).show(); }
    }
    private long elapsed() { return swAccumulated + (swRunning ? SystemClock.elapsedRealtime()-swStarted : 0); }
    private String formatElapsed(long ms) { return String.format(Locale.US,"%02d:%02d:%02d.%03d",ms/3600000,(ms/60000)%60,(ms/1000)%60,ms%1000); }
    private void showStopwatch() {
        HorizontalScrollView actionsScroll=new HorizontalScrollView(clockScrollContext()); actionsScroll.setFillViewport(true); styleClockHorizontalScroll(actionsScroll);
        stopwatchActions=actionsScroll; stage.addView(actionsScroll,new FrameLayout.LayoutParams(-1,dp(48))); positionTabs();
        LinearLayout stopwatchRow=new LinearLayout(this); stopwatchRow.setGravity(Gravity.CENTER); stopwatchRow.setMinimumWidth(dp(104));
        actionsScroll.addView(stopwatchRow);
        addTimeAction(stopwatchRow,alarmOption(swRunning ? R.drawable.ic_clock_action_pause : R.drawable.ic_clock_action_play,swRunning ? "Jeda stopwatch" : "Mulai stopwatch",()->{
            if(swRunning){swAccumulated=elapsed();swRunning=false;}else{swStarted=SystemClock.elapsedRealtime();swRunning=true;markHomeClockStarted("stopwatch");} saveStopwatch();showTab(3);
        }));
        addTimeAction(stopwatchRow,alarmOption(R.drawable.ic_clock_action_lap,"Catat lap",()->{ if(!swRunning)return;laps.put(elapsed());saveStopwatch();showTab(3); }));
        ImageButton reset=alarmOption(R.drawable.ic_clock_action_reset,"Reset stopwatch",()->confirmClockAction("Reset stopwatch dan hapus semua lap?","Reset",()->{swRunning=false;swAccumulated=0;swStarted=0;laps=new JSONArray();saveStopwatch();showTab(3);}));
        compactFeatureButton(reset); headerActionSlot.addView(reset,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.CENTER));

        for(int i=0;i<laps.length();i++) {
            long total=laps.optLong(i); long prior=i>0?laps.optLong(i-1):0;
            LinearLayout lap=new LinearLayout(this); lap.setOrientation(LinearLayout.VERTICAL); lap.setPadding(dp(8),dp(6),dp(8),dp(6)); soft(lap,ui.card,false,true);
            lap.addView(lapLine("Lap " + (i+1),formatElapsed(total-prior)));
            lap.addView(lapLine("Total",formatElapsed(total))); content.addView(lap); addSpace(content,8);
        }
    }
    private LinearLayout lapLine(String label, String value) {
        LinearLayout line=new LinearLayout(this); line.setGravity(Gravity.CENTER_VERTICAL);
        TextView caption=text(label,13,MUTED); line.addView(caption,new LinearLayout.LayoutParams(0,-2,1));
        TextView duration=text(value,13,MUTED); duration.setGravity(Gravity.END); line.addView(duration,new LinearLayout.LayoutParams(-2,-2));
        return line;
    }
    private int bootCount() { return Settings.Global.getInt(getContentResolver(),Settings.Global.BOOT_COUNT,0); }
    private void restoreStopwatch() {
        SharedPreferences p=ClockAlarms.prefs(this); swAccumulated=p.getLong("sw_acc",0); swStarted=p.getLong("sw_start",0);
        swRunning=p.getBoolean("sw_running",false) && p.getInt("sw_boot",-1)==bootCount();
        try{laps=new JSONArray(p.getString("sw_laps","[]"));}catch(JSONException ignored){laps=new JSONArray();}
    }
    private void markHomeClockStarted(String feature) { ClockAlarms.prefs(this).edit().putString("home_latest_clock",feature).apply(); }
    private void saveStopwatch() { ClockAlarms.prefs(this).edit().putLong("sw_acc",swAccumulated).putLong("sw_start",swStarted).putBoolean("sw_running",swRunning).putInt("sw_boot",bootCount()).putString("sw_laps",laps.toString()).apply(); }
    private long nearestAlarm(long now) {
        long nearest=0; JSONArray all=ClockAlarms.read(this); SharedPreferences p=ClockAlarms.prefs(this);
        for(int i=0;i<all.length();i++) { JSONObject a=all.optJSONObject(i); if(a==null) continue;
            long when=a.optBoolean("enabled",false)?ClockAlarms.nextTime(a,now):0;
            long snooze=p.getLong("snooze_"+a.optInt("id"),0); if(snooze>now && (when==0 || snooze<when)) when=snooze;
            if(when>now && (nearest==0 || when<nearest)) nearest=when;
        }
        return nearest;
    }
    private void updateLive() {
        SharedPreferences p=ClockAlarms.prefs(this); long now=System.currentTimeMillis(), end=p.getLong("timer_end",0), paused=p.getLong("timer_paused_ms",0);
        boolean running=end>now; long remaining=running ? end-now : paused;
        if(timerPlay!=null) {
            String label=running ? "Jeda timer" : paused>0 ? "Lanjutkan timer" : "Mulai timer";
            if(!label.equals(timerButtonLabel)) { timerButtonLabel=label; timerPlay.setImageResource(running ? R.drawable.ic_clock_action_pause : R.drawable.ic_clock_action_play); timeIcon(timerPlay); timerPlay.setContentDescription(label); timerPlay.setTooltipText(label); }
        }
        long second=now/1000;
        if(hud!=null) {
            hud.setTimerFinish(tab==2 && running ? end : 0);
            if(tab==0 && second!=lastHudSecond) hud.setNextAlarm(nearestAlarm(now));
            boolean timerMode=tab==2 && (running || paused>0 || p.getBoolean("timer_hud",false));
            long timerSecond=(remaining+999)/1000; boolean timerPaused=paused>0;
            if(tab==3) {
                long stopwatchMs=elapsed();
                if(stopwatchMs!=lastHudStopwatchMs) { hud.setStopwatch(stopwatchMs,!swRunning); lastHudStopwatchMs=stopwatchMs; }
            } else if(timerMode) {
                if(!lastHudWasTimer || timerSecond!=lastHudTimerSecond || timerPaused!=lastHudPaused) hud.setTimer(remaining,timerPaused);
                lastHudTimerSecond=timerSecond; lastHudPaused=timerPaused;
            } else if(lastHudWasTimer || second != lastHudSecond) { hud.setTime(Calendar.getInstance()); lastHudSecond=second; }
            lastHudWasTimer=timerMode;
        }
        if(worldList!=null&&second!=lastWorldSecond){lastWorldSecond=second;updateWorld();}
        if(cityChooserTimes!=null&&second!=lastCitySecond){lastCitySecond=second;updateCityChooserTimes();}
        if(tab==0&&second!=lastAlarmSecond){lastAlarmSecond=second;updateAlarmCountdowns();}
    }
    @Override protected void onResume() { super.onResume(); tabsScroll.post(this::alignBottomControls); AppUi current=new AppUi(this); if (ui.dark != current.dark || !ui.choice.equals(current.choice)) { recreate(); return; } if(awaitingExactPermission){awaitingExactPermission=false;if(ClockAlarms.canSchedule(this))requestAlerts();} ClockAlarms.restore(this);lastHudSecond=-1;handler.removeCallbacks(tick);tick.run(); }
    @Override protected void onPause() { handler.removeCallbacks(tick); super.onPause(); }
}
