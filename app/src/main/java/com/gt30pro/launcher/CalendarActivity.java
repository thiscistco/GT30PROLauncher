package com.gt30pro.launcher;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.app.NotificationManager;
import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import java.time.LocalDateTime;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.ArrayList;
import java.util.Comparator;
import android.os.Handler;
import android.os.Looper;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

/** Kalender lokal dengan pengingat perangkat, tanpa sinkronisasi. */
public class CalendarActivity extends SwipeBackActivity {
    @Override protected boolean supportsBottomSwipe() { return true; }
    private int ink, muted, weekend, observance, canvasColor, cardColor, controlColor, dayColor, eventColor, todayColor;
    private boolean dark;
    private String themeChoice;
    private ScrollView scroll;
    private static final String[] MONTHS = {"Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"};
    private static final String[] WEEKDAYS = {"Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"};
    private Typeface doto;
    private LinearLayout page;
    private LocalDate selected = LocalDate.now();
    private boolean storageWritable = true, expanded = false;
    private int calendarAnimation;
    private MonthGrid currentGrid;
    private LinearLayout animatedOriginalWeek;
    private int revealGeneration;
    private boolean infoOpen;
    private FrameLayout infoOverlay, calendarCardLayer;
    private LinearLayout calendarCard;
    private ImageButton calendarInfoButton, expandButton;
    private static final Object HOLIDAY_CACHE_LOCK = new Object();
    private JSONObject holidays;
    private long holidaysCheckedAt, holidayLastAttempt;
    private boolean holidayRefreshing;
    private String holidayMessage = "Data bawaan; belum diperiksa secara online.";
    private final Handler dateHandler = new Handler(Looper.getMainLooper());
    private LocalDate displayedToday;
    private final Runnable dateTick = new Runnable() {
        @Override public void run() {
            LocalDate now = LocalDate.now();
            if (!now.equals(displayedToday)) { displayedToday = now; render(); }
            dateHandler.postDelayed(this, 60000L);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        doto = Typeface.createFromAsset(getAssets(), "fonts/Doto.ttf");
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                getAssets().open("calendar_indonesia.json"), StandardCharsets.UTF_8))) {
            StringBuilder json = new StringBuilder(); String line;
            while ((line = reader.readLine()) != null) json.append(line);
            holidays = new JSONObject(json.toString());
        } catch (Exception ignored) { holidays = null; }
        loadCachedHolidays();
        if (state != null) {
            try { selected = LocalDate.parse(state.getString("selected")); } catch (Exception ignored) { selected = LocalDate.now(); }
            expanded = state.getBoolean("expanded", false);
            infoOpen = state.getBoolean("infoOpen", false);
        }
        themeChoice = getSharedPreferences("calendar_appearance", MODE_PRIVATE).getString("theme", "system");
        scroll = new ScrollView(this);
        applyPalette();
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(24), dp(20), dp(24));
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));
        AppUi.setPageContent(this,scroll,page,24);
        render();
        String action=getIntent().getStringExtra("voice_action");
        if ("add_event".equals(action)) { getIntent().removeExtra("voice_action"); addEvent(); }
    }
    @Override protected boolean handleVoiceAction(String action) {
        if ("add_event".equals(action)) { addEvent(); return true; }
        if ("today".equals(action)) { selected=LocalDate.now(); render(); return true; }
        if ("next_period".equals(action) || "previous_period".equals(action)) {
            int direction="next_period".equals(action) ? 1 : -1;
            selected=expanded ? selected.plusMonths(direction) : selected.plusWeeks(direction); render(); return true;
        }
        return false;
    }

    @Override protected void onResume() {
        super.onResume();
        // Refresh theme and animation settings after returning from another page or settings.
        themeChoice = getSharedPreferences("calendar_appearance", MODE_PRIVATE).getString("theme", "system");
        applyPalette();
        displayedToday = LocalDate.now(); render();
        dateHandler.removeCallbacks(dateTick); dateHandler.postDelayed(dateTick, 60000L);
        CalendarReminders.restore(this);
        refreshHolidays(true);
    }
    @Override protected void onPause() { dateHandler.removeCallbacks(dateTick); super.onPause(); }

    private void loadCachedHolidays() {
        if (!HolidayFeed.valid(holidays)) { holidays = null; return; }
        try {
            SharedPreferences prefs = getSharedPreferences("launcher_holidays", MODE_PRIVATE);
            JSONObject cached = new JSONObject(prefs.getString("feed_v1", "{}"));
            if (HolidayFeed.valid(cached) && HolidayFeed.covers(cached, holidays)
                    && cached.getLong("revision") >= holidays.getLong("revision")) {
                holidays = cached;
                holidaysCheckedAt = Math.max(0, prefs.getLong("checked_at", 0));
                holidayMessage = "Menggunakan data tersimpan di perangkat.";
            }
        } catch (Exception ignored) { }
    }
    private void refreshHolidays(boolean force) {
        if (holidays == null || holidayRefreshing) return;
        long now = System.currentTimeMillis();
        if (!force && ((holidaysCheckedAt > 0 && now >= holidaysCheckedAt && now - holidaysCheckedAt < HolidayFeed.INTERVAL_MS)
                || (holidayLastAttempt > 0 && now >= holidayLastAttempt && now - holidayLastAttempt < 300000))) return;
        holidayLastAttempt = now; holidayRefreshing = true; holidayMessage = "Memeriksa data libur online…";
        render();
        final JSONObject original = holidays;
        new Thread(() -> {
            JSONObject next = null; long checked = 0; String message;
            try {
                JSONObject downloaded = HolidayFeed.fetch();
                synchronized (HOLIDAY_CACHE_LOCK) {
                    SharedPreferences prefs = getSharedPreferences("launcher_holidays", MODE_PRIVATE);
                    JSONObject newest = original;
                    try {
                        JSONObject cached = new JSONObject(prefs.getString("feed_v1", "{}"));
                        if (HolidayFeed.valid(cached) && HolidayFeed.covers(cached, newest)
                                && cached.getLong("revision") > newest.getLong("revision")) newest = cached;
                    } catch (Exception ignored) { }
                    if (!HolidayFeed.covers(downloaded, newest) || downloaded.getLong("revision") < newest.getLong("revision")
                            || (downloaded.getLong("revision") == newest.getLong("revision") && !downloaded.toString().equals(newest.toString())))
                        throw new IllegalStateException("Older, incomplete or unversioned feed");
                    next = downloaded.getLong("revision") > newest.getLong("revision") ? downloaded : newest;
                    checked = System.currentTimeMillis();
                    boolean saved = prefs.edit().putString("feed_v1", next.toString()).putLong("checked_at", checked).commit();
                    message = saved ? "Data libur berhasil diperiksa online." : "Data online hanya sementara; penyimpanan perangkat gagal.";
                }
            } catch (Exception ignored) {
                message = "Pembaruan gagal; menggunakan data terakhir atau bawaan.";
            }
            final JSONObject result = next; final long resultTime = checked; final String resultMessage = message;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                holidayRefreshing = false; holidayMessage = resultMessage;
                if (result != null) { holidays = result; holidaysCheckedAt = resultTime; }
                render();
            });
        }, "calendar-holiday-update").start();
    }
    private String holidayStatus() {
        StringBuilder result = new StringBuilder();
        if (holidaysAvailable(selected.getYear())) result.append("Data libur tersedia: ");
        else result.append("Data libur belum tersedia untuk tahun ini; tersedia: ");
        JSONArray years = holidays == null ? null : holidays.optJSONArray("years");
        if (years == null) result.append("tidak tersedia");
        else for (int i = 0; i < years.length(); i++) { if (i > 0) result.append(", "); result.append(years.optInt(i)); }
        result.append(". ").append(holidayMessage);
        if (holidaysCheckedAt > 0) result.append(" Terakhir diperiksa: ").append(new SimpleDateFormat("dd MMM yyyy HH:mm", new Locale("id", "ID")).format(new Date(holidaysCheckedAt))).append(".");
        return result.append(" Sumber GitHub dikelola manual; jadwal bisa berubah. Cuti mengikuti aturan instansi.").toString();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("selected", selected.toString());
        state.putBoolean("expanded", expanded);
        state.putBoolean("infoOpen", infoOpen);
        super.onSaveInstanceState(state);
    }

    @Override public void onBackPressed() {
        if (infoOpen) closeCalendarInfo(true); else super.onBackPressed();
    }

    private void applyPalette() {
        AppUi palette = new AppUi(this);
        dark = palette.dark; canvasColor = palette.canvas; cardColor = palette.card;
        ink = palette.ink; muted = palette.muted;
        weekend = dark ? 0xFFFF625A : 0xFFA92A1D;
        observance = dark ? 0xFFFFD335 : 0xFF927000;
        controlColor = palette.control;
        dayColor = palette.control;
        eventColor = palette.event;
        todayColor = dark ? 0xFF10100E : 0xFFD4D4D4;
        palette.window(this);
        if (scroll != null) scroll.setBackgroundColor(canvasColor);
    }
    private AlertDialog.Builder dialog() {
        return new AlertDialog.Builder(this, dark ? R.style.LauncherDialogDark : R.style.LauncherDialogLight);
    }
    private void styleDialog(AlertDialog popup) {
        TextView message = popup.findViewById(android.R.id.message);
        if (message != null) message.setTypeface(doto);
        int titleId = getResources().getIdentifier("alertTitle", "id", "android");
        View title = titleId == 0 ? null : popup.findViewById(titleId);
        if (title instanceof TextView) ((TextView) title).setTypeface(doto);
        for (int which : new int[]{AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL}) {
            TextView button = popup.getButton(which); if (button != null) { button.setTypeface(doto); new AppUi(this).soft(button,controlColor,false); button.setTextColor(ink); }
        }
        android.widget.ListView list = popup.getListView();
        if (list != null) list.post(() -> {
            for (int i = 0; i < list.getChildCount(); i++) {
                View child = list.getChildAt(i); if (child instanceof TextView) ((TextView) child).setTypeface(doto);
            }
        });
    }
    private void showDialog(AlertDialog popup) { popup.setOnShowListener(d -> styleDialog(popup)); popup.show(); VoiceController.watchDialog(this,popup); }
    private void changePeriod(int direction) { selected = expanded ? CalendarDates.shiftMonth(selected, direction) : CalendarDates.shiftWeek(selected, direction); calendarAnimation=direction; render(); }
    private void toggleExpanded() {
        animatedOriginalWeek=null;
        boolean animate=android.animation.ValueAnimator.areAnimatorsEnabled();
        if(expanded && animate && currentGrid!=null && currentGrid.getChildCount()>2) {
            expanded=false;
            int generation=++revealGeneration;
            if(expandButton!=null) { expandButton.setRotation(0f); expandButton.setContentDescription("Tampilkan satu bulan"); expandButton.setTooltipText("Tampilkan satu bulan"); }
            collapseWeekRows(currentGrid,generation);
            return;
        }
        if(!expanded && animate && currentGrid!=null && currentGrid.getChildCount()==2) {
            animatedOriginalWeek=(LinearLayout)currentGrid.getChildAt(1);
            currentGrid.removeView(animatedOriginalWeek);
        }
        expanded=!expanded; render();
    }
    private void chooseMonth() {
        showDialog(dialog().setTitle(MONTHS[selected.getMonthValue()-1] + " " + selected.getYear())
                .setItems(new String[]{expanded ? "Bulan sebelumnya" : "Minggu sebelumnya", expanded ? "Bulan berikutnya" : "Minggu berikutnya", "Hari ini"}, (d, choice) -> {
                    if (choice == 2) { selected = LocalDate.now(); render(); }
                    else changePeriod(choice == 0 ? -1 : 1);
                }).setNegativeButton("Batal", null).create());
    }
    private final class MonthGrid extends LinearLayout {
        private float downX, downY; private boolean horizontal, vertical, cancelled;
        MonthGrid() { super(CalendarActivity.this); setOrientation(VERTICAL); setClickable(true); setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO); }
        @Override public boolean onInterceptTouchEvent(MotionEvent e) {
            int action=e.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN) {
                downX=e.getX(); downY=e.getY(); horizontal=false; vertical=false; cancelled=false;
                if(!expanded) getParent().requestDisallowInterceptTouchEvent(true);
            }
            if(action==MotionEvent.ACTION_POINTER_DOWN || action==MotionEvent.ACTION_CANCEL) { cancelled=true; getParent().requestDisallowInterceptTouchEvent(false); }
            if(action==MotionEvent.ACTION_MOVE && !cancelled) {
                float dx=e.getX()-downX, dy=e.getY()-downY;
                if(CalendarSwipe.direction(dx,dy,dp(36))!=0) { horizontal=true; getParent().requestDisallowInterceptTouchEvent(true); return true; }
                if(!expanded && CalendarSwipe.expand(dx,dy,dp(36))) { vertical=true; getParent().requestDisallowInterceptTouchEvent(true); return true; }
                if(dy < -dp(12) && Math.abs(dy)>Math.abs(dx)*1.5f) getParent().requestDisallowInterceptTouchEvent(false);
            }
            return super.onInterceptTouchEvent(e);
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            if(!horizontal && !vertical) return super.onTouchEvent(e);
            if(e.getActionMasked()==MotionEvent.ACTION_POINTER_DOWN || e.getActionMasked()==MotionEvent.ACTION_CANCEL) { cancelled=true; return true; }
            if(e.getActionMasked()==MotionEvent.ACTION_UP) {
                float dx=e.getX()-downX,dy=e.getY()-downY;
                int direction=cancelled || !horizontal ? 0 : CalendarSwipe.direction(dx,dy,dp(48));
                boolean expand=!cancelled && vertical && !expanded && CalendarSwipe.expand(dx,dy,dp(48));
                horizontal=false; vertical=false;
                if(direction!=0) changePeriod(direction); else if(expand) toggleExpanded();
                return true;
            }
            return true;
        }
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value); view.setTextSize(size); view.setTextColor(color);
        view.setTypeface(doto); view.setFontVariationSettings("'wght' 800");
        return view;
    }
    private Drawable bg(int color) {
        return new ClockSurfaceDrawable(getResources().getDisplayMetrics().density,color,dark,false,true);
    }
    private TextView button(String label, Runnable click) {
        TextView v = text(label, 13, ink); v.setGravity(Gravity.CENTER); v.setMinHeight(dp(48));
        v.setPadding(dp(8), dp(8), dp(8), dp(8)); new AppUi(this).soft(v,controlColor,false);
        v.setOnClickListener(w -> click.run()); return v;
    }
    private void space(int height) { page.addView(new View(this), new LinearLayout.LayoutParams(1, dp(height))); }
    private String dateLabel(LocalDate date) { return date.getDayOfMonth() + " " + MONTHS[date.getMonthValue()-1] + " " + date.getYear(); }
    private JSONArray readEvents() {
        try {
            String json = getSharedPreferences("launcher_calendar", MODE_PRIVATE).getString("events_v1", "[]");
            JSONArray events = new JSONArray(json);
            for (int i = 0; i < events.length(); i++) {
                JSONObject e = events.getJSONObject(i);
                String id = e.getString("id"), date = e.getString("date"), title = e.getString("title"), time = e.getString("time");
                LocalDate parsed = LocalDate.parse(date);
                if (id.isEmpty() || parsed.getYear() < 1900 || parsed.getYear() > 2100 ||
                        !CalendarDates.validTitle(title) || !CalendarDates.validTime(time)) throw new IllegalArgumentException();
                if (e.has("endDate")) {
                    String type=e.getString("type"), repeat=e.getString("repeat");
                    int interval=e.getInt("interval"), reminder=e.getInt("reminder");
                    if (!CalendarEventLogic.validRange(date,time,e.getString("endDate"),e.getString("endTime")) ||
                        !(type.equals("Pribadi") || type.equals("Pekerjaan") || type.equals("Keluarga") || type.equals("Lainnya")) ||
                        !(repeat.equals("none") || repeat.equals("day") || repeat.equals("week") || repeat.equals("month") || repeat.equals("year")) ||
                        interval < 1 || interval > 999 || !CalendarEventLogic.validReminder(reminder)) throw new IllegalArgumentException();
                }
            }
            return events;
        } catch (Exception e) {
            storageWritable = false;
            return new JSONArray();
        }
    }
    private boolean saveEvents(JSONArray events) {
        if (!storageWritable) return false;
        try {
            if (getSharedPreferences("launcher_calendar", MODE_PRIVATE).edit().putString("events_v1", events.toString()).commit()) return true;
        } catch (Exception ignored) { }
        storageWritable = false;
        return false;
    }
    private void storageError() {
        Toast.makeText(this, "Penyimpanan kalender bermasalah. Acara tidak berhasil disimpan.", Toast.LENGTH_LONG).show();
        render();
    }
    private boolean holidaysAvailable(int year) {
        if (holidays == null) return false;
        JSONArray years = holidays.optJSONArray("years");
        if (years != null) for (int i = 0; i < years.length(); i++) if (years.optInt(i) == year) return true;
        return false;
    }
    private JSONArray holidaysFor(LocalDate date) {
        JSONObject entries = holidays == null ? null : holidays.optJSONObject("entries");
        JSONArray found = entries == null ? null : entries.optJSONArray(date.toString());
        return found == null ? new JSONArray() : found;
    }
    private String holidayKind(JSONObject event) {
        String type=event.optString("type");
        return "libur".equals(type) ? "Libur nasional" : "cuti".equals(type) ? "Cuti bersama" : "Peringatan";
    }
    private String holidayText(JSONObject event) { return holidayKind(event) + " · " + event.optString("name"); }
    private boolean hasHolidayType(JSONArray events, String type) {
        for (int i = 0; i < events.length(); i++) {
            JSONObject event = events.optJSONObject(i);
            if (event != null && type.equals(event.optString("type"))) return true;
        }
        return false;
    }
    private Drawable dayBackground(int fill, boolean isToday, boolean chosen, boolean holiday, boolean observanceDay, boolean event, boolean pressed) {
        int[] marks = new int[3]; int count = 0;
        if (holiday) marks[count++] = weekend;
        if (observanceDay) marks[count++] = observance;
        if (event) marks[count++] = dark ? 0xFFFFB000 : 0xFF9F3D12;
        Drawable[] parts = new Drawable[count + 1];
        parts[0] = new ClockSurfaceDrawable(getResources().getDisplayMetrics().density,fill,dark,chosen || pressed,false);
        for (int i=0; i<count; i++) {
            GradientDrawable ring = new GradientDrawable(); ring.setColor(Color.TRANSPARENT);
            ring.setCornerRadius(dp(Math.max(4,11-i*2))); ring.setStroke(dp(2), marks[i]); parts[i+1] = ring;
        }
        LayerDrawable background = new LayerDrawable(parts);
        for (int i=0; i<count; i++) { int inset=dp(i*2); background.setLayerInset(i+1,inset,inset,inset,inset); }
        return background;
    }
    private ImageButton actionIcon(int resource, String description, Runnable click) {
        ImageButton action = new ImageButton(this); action.setImageResource(resource); action.setColorFilter(ink);
        action.setScaleType(ImageView.ScaleType.FIT_CENTER); action.setPadding(dp(12),dp(12),dp(12),dp(12));
        new AppUi(this).soft(action,controlColor,false); action.setContentDescription(description); action.setTooltipText(description);
        action.setOnClickListener(v -> click.run()); return action;
    }
    /** Match the unmarked date plate while retaining a 48dp hit target. */
    private ImageButton dateStyleIcon(int resource, String description, Runnable click) {
        ImageButton button=actionIcon(resource,description,click);
        float density=getResources().getDisplayMetrics().density;
        android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed},dayBackground(dayColor,false,false,false,false,false,true));
        Drawable focused=new LayerDrawable(new Drawable[]{
            dayBackground(dayColor,false,false,false,false,false,false),
            new SoftFocusDrawable(ink,dp(2),density)
        });
        states.addState(new int[]{android.R.attr.state_focused},focused);
        states.addState(new int[]{},dayBackground(dayColor,false,false,false,false,false,false));
        button.setBackground(new android.graphics.drawable.InsetDrawable(states,dp(5)));
        return button;
    }
    private TextView singleLine(String value, int size, int color, boolean bold) {
        TextView view=text(value,size,color); view.setSingleLine(true);
        view.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if (bold) view.setFontVariationSettings("'wght' 900");
        return view;
    }
    /** Let the platform marquee only overflowed titles, never the type/date line. */
    private TextView eventTitle(String value) {
        TextView view=singleLine(value,17,ink,true);
        if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
            view.setEllipsize(android.text.TextUtils.TruncateAt.MARQUEE);
            view.setMarqueeRepeatLimit(-1); view.setSelected(true);
        }
        return view;
    }
    private void addHolidayEntries(LocalDate date) {
        JSONArray entries = holidaysFor(date);
        for (int i=0; i<entries.length(); i++) {
            JSONObject entry=entries.optJSONObject(i); if(entry==null) continue;
            String kind=holidayKind(entry), name=entry.optString("name");
            LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(12),dp(8),dp(12),dp(8)); new AppUi(this).soft(row,eventColor,false);
            int kindColor = "libur".equals(entry.optString("type")) ? (dark ? 0xFFFF8279 : 0xFF85132A) : (dark ? 0xFFFFB35B : 0xFF743B00);
            row.addView(singleLine(kind + " · " + dateLabel(date),13,kindColor,true));
            row.addView(eventTitle(name));
            row.setContentDescription(kind + ", " + dateLabel(date) + ", " + name + ". Lihat rincian");
            row.setFocusable(true); row.setOnClickListener(v -> showDialog(dialog().setTitle(name).setMessage(kind + "\n" + dateLabel(date)).setNegativeButton("Tutup",null).create()));
            page.addView(row); space(8);
        }
    }
    private boolean hasEvents(JSONArray events, LocalDate date) {
        return !CalendarEventLogic.inRange(events,date,date).isEmpty();
    }

    private void render() {
        final int generation=++revealGeneration;
        LinearLayout originalWeek=animatedOriginalWeek; animatedOriginalWeek=null;
        page.removeAllViews();
        LocalDate actualToday = LocalDate.now();
        infoOverlay=null;
        LinearLayout top = new AppUi(this).header(this,doto,"Kalender " + selected.getYear());
        ((View)top.getChildAt(0)).setTag("calendar_voice_back");
        ((View)top.getChildAt(0)).setOnClickListener(v -> onBackPressed());
        calendarInfoButton=actionIcon(R.drawable.ic_calendar_info,"Info kalender",() -> {
            if(infoOpen) closeCalendarInfo(true); else showCalendarInfo();
        });
        top.addView(calendarInfoButton,new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView year=(TextView)top.getChildAt(1);
        year.setContentDescription("Kalender, tahun " + selected.getYear());
        page.addView(top); space(8);
        LinearLayout agendaTitle = new LinearLayout(this); agendaTitle.setOrientation(LinearLayout.VERTICAL);
        agendaTitle.addView(text(selected.equals(actualToday) ? "Hari Ini" : "Tanggal Dipilih", 11, muted));
        agendaTitle.addView(text(dateLabel(selected), 19, ink));
        page.addView(agendaTitle); space(10);
        LinearLayout root = page;
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(8),dp(8),dp(8),dp(8)); card.setLayerType(View.LAYER_TYPE_SOFTWARE,null); card.setBackground(bg(cardColor));
        calendarCardLayer=new FrameLayout(this); calendarCard=card;
        calendarCardLayer.addView(card,new FrameLayout.LayoutParams(-1,-2));
        root.addView(calendarCardLayer); page = card;
        LinearLayout month = new LinearLayout(this) {
            @Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(info); info.setClassName(android.widget.Button.class.getName());
            }
        };
        month.setClickable(true); month.setGravity(Gravity.CENTER_VERTICAL); month.setPadding(dp(12),0,dp(12),0); new AppUi(this).soft(month,controlColor,false);
        TextView monthText=text(MONTHS[selected.getMonthValue()-1],13,ink);
        monthText.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO); month.addView(monthText);
        ImageView todayIcon=new ImageView(this); todayIcon.setImageResource(R.drawable.ic_calendar_today); todayIcon.setColorFilter(ink);
        todayIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams iconSize=new LinearLayout.LayoutParams(dp(24),dp(24)); iconSize.leftMargin=dp(8); month.addView(todayIcon,iconSize);
        month.setContentDescription(MONTHS[selected.getMonthValue()-1] + " " + selected.getYear() + ". Ketuk untuk hari ini, tekan lama untuk navigasi kalender");
        month.setFocusable(true); month.setOnClickListener(v -> { selected=LocalDate.now(); render(); });
        month.setOnLongClickListener(v -> { chooseMonth(); return true; });
        LinearLayout nav = new LinearLayout(this); nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.addView(month,new LinearLayout.LayoutParams(-2,dp(48)));
        nav.addView(new View(this),new LinearLayout.LayoutParams(0,dp(1),1));
        ImageButton add = actionIcon(R.drawable.ic_calendar_add,"Tambah acara",this::addEvent);
        nav.addView(add,new LinearLayout.LayoutParams(dp(48),dp(48)));
        page.addView(nav); space(8);
        MonthGrid grid = new MonthGrid(); currentGrid=grid; page.addView(grid);
        if(calendarAnimation!=0 && android.animation.ValueAnimator.areAnimatorsEnabled()) {
            grid.setAlpha(0f);
            grid.setTranslationX(calendarAnimation*dp(24));
            grid.animate().alpha(1f).translationX(0f).translationY(0f).setDuration(320).setInterpolator(new android.view.animation.PathInterpolator(.2f,0f,0f,1f)).start();
        }
        calendarAnimation=0;
        LinearLayout weekdays = new LinearLayout(this);
        for (int col = 0; col < WEEKDAYS.length; col++) {
            TextView title = text(WEEKDAYS[col], 12, col >= 5 ? weekend : ink); title.setFontVariationSettings("'wght' 900"); title.setGravity(Gravity.CENTER);
            weekdays.addView(title, new LinearLayout.LayoutParams(0, dp(30), 1));
        }
        grid.addView(weekdays);
        JSONArray events = readEvents();
        YearMonth monthValue = YearMonth.from(selected);
        int leading = CalendarDates.leadingDays(monthValue);
        int rowCount = expanded ? CalendarDates.monthRows(monthValue) : 1;
        LocalDate weekStart = CalendarDates.weekStart(selected);
        for (int row = 0; row < rowCount; row++) {
            LinearLayout week = new LinearLayout(this); week.setTag(Integer.valueOf(row));
            for (int col = 0; col < 7; col++) {
                int dayNumber;
                LinearLayout.LayoutParams cell = new LinearLayout.LayoutParams(0, dp(46), 1);
                LocalDate day = expanded ? CalendarDates.monthGridStart(monthValue).plusDays(row*7+col) : weekStart.plusDays(col);
                boolean inRange=CalendarDates.inRange(day);
                boolean outsideMonth=!YearMonth.from(day).equals(monthValue);
                dayNumber = day.getDayOfMonth();
                boolean has = hasEvents(events, day);
                JSONArray dayHolidays = holidaysFor(day);
                boolean isHoliday = hasHolidayType(dayHolidays, "libur");
                boolean isObservance = hasHolidayType(dayHolidays, "peringatan");
                FrameLayout item = new FrameLayout(this);
                boolean chosen = day.equals(selected);
                boolean isToday = day.equals(actualToday);
                TextView number = text(String.valueOf(dayNumber), 14,
                        col >= 5 || isHoliday ? weekend : ink);
                number.setGravity(Gravity.CENTER);
                number.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                int fill=isToday ? todayColor : dayColor;
                android.graphics.drawable.StateListDrawable dayStates=new android.graphics.drawable.StateListDrawable();
                dayStates.addState(new int[]{android.R.attr.state_pressed},dayBackground(fill,isToday,chosen,isHoliday,isObservance,has,true));
                dayStates.addState(new int[]{},dayBackground(fill,isToday,chosen,isHoliday,isObservance,has,false));
                number.setDuplicateParentStateEnabled(true); number.setLayerType(View.LAYER_TYPE_SOFTWARE,null); number.setBackground(dayStates);
                // All dates retain the same inset plate and full-cell touch target.
                FrameLayout.LayoutParams plate = new FrameLayout.LayoutParams(-1, dp(38), Gravity.CENTER);
                plate.leftMargin=dp(3); plate.rightMargin=dp(3);
                item.addView(number, plate);
                if(outsideMonth) item.setAlpha(.58f);
                StringBuilder description = new StringBuilder(dateLabel(day));
                if(outsideMonth) description.append(", bulan lain");
                if(!inRange) description.append(", di luar rentang kalender");
                for (int i = 0; i < dayHolidays.length(); i++) {
                    JSONObject event = dayHolidays.optJSONObject(i);
                    if (event != null) description.append(", ").append(holidayText(event));
                }
                if (has) description.append(", ada acara");
                item.setContentDescription(description.toString());
                item.setFocusable(inRange);
                item.setSelected(chosen); item.setEnabled(inRange);
                if(inRange) item.setOnClickListener(v -> { selected = day; render(); });
                week.addView(item, cell);
            }
            grid.addView(week);
        }
        if(expanded && originalWeek!=null) {
            int selectedRow=(leading + selected.getDayOfMonth()-1)/7;
            ArrayList<LinearLayout> rows=new ArrayList<>();
            while(grid.getChildCount()>1) { LinearLayout row=(LinearLayout)grid.getChildAt(1); grid.removeViewAt(1); rows.add(row); }
            originalWeek.setTag(Integer.valueOf(selectedRow)); grid.addView(originalWeek);
            ArrayList<LinearLayout> ordered=new ArrayList<>();
            for(int i=selectedRow+1;i<rows.size();i++) ordered.add(rows.get(i));
            int later=ordered.size();
            for(int i=selectedRow-1;i>=0;i--) ordered.add(rows.get(i));
            revealWeekRows(grid,originalWeek,rows.get(selectedRow),ordered,later,0,generation);
        }
        ImageButton expand = dateStyleIcon(R.drawable.ic_calendar_expand, expanded ? "Tampilkan satu minggu" : "Tampilkan satu bulan", this::toggleExpanded);
        expandButton=expand; expand.setRotation(expanded ? 180f : 0f);
        LinearLayout toggleRow = new LinearLayout(this); toggleRow.setGravity(Gravity.CENTER);
        toggleRow.addView(expand,new LinearLayout.LayoutParams(dp(48),dp(48))); page.addView(toggleRow);
        page = root; space(16);
        // Selected-date holiday details remain available in month view, separate from today's agenda.
        if (expanded && !selected.equals(actualToday)) addHolidayEntries(selected);
        LocalDate agendaStart = expanded ? actualToday : CalendarDates.weekStart(selected);
        LocalDate agendaEnd = expanded ? actualToday : agendaStart.plusDays(6);
        ArrayList<CalendarEventLogic.Occurrence> visibleEvents = CalendarEventLogic.inRange(events, agendaStart, agendaEnd);
        if (expanded && !selected.equals(actualToday) && (holidaysFor(actualToday).length()>0 || !visibleEvents.isEmpty())) {
            page.addView(text("Hari Ini · " + dateLabel(actualToday),12,muted)); space(5);
        }
        // Holidays and observances always precede personal events, including past dates in the visible week.
        for (LocalDate day=agendaStart; !day.isAfter(agendaEnd); day=day.plusDays(1))
            if (CalendarDates.inRange(day)) addHolidayEntries(day);
        for (CalendarEventLogic.Occurrence occurrence : visibleEvents) {
            JSONObject e=occurrence.event;
            String id = e.optString("id"), title = e.optString("title"), time = e.optString("time");
            LocalDate eventDay = occurrence.date;
            String when = eventDay.getDayOfMonth() + " " + MONTHS[eventDay.getMonthValue()-1].substring(0,3) + " " + eventDay.getYear();
            if (!time.isEmpty()) when += " · " + time;
            if (e.has("endDate")) {
                long days = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(e.optString("date")),LocalDate.parse(e.optString("endDate")));
                LocalDate end = eventDay.plusDays(days);
                when += " – " + end.getDayOfMonth() + " " + MONTHS[end.getMonthValue()-1].substring(0,3) + " " + end.getYear() + " · " + e.optString("endTime");
            }
            String type = e.optString("type", "");
            LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(8), dp(12), dp(8)); new AppUi(this).soft(row,eventColor,false);
            String details="";
            if (e.has("endDate")) {
                String unit=e.optString("repeat","none");
                if (!"none".equals(unit)) {
                    String unitLabel="day".equals(unit)?"hari":"week".equals(unit)?"minggu":"month".equals(unit)?"bulan":"tahun";
                    details="\nSetiap " + e.optInt("interval",1) + " " + unitLabel;
                }
                int reminder=e.optInt("reminder",-1);
                if (reminder>=0) details += (details.isEmpty()?"\n":" · ") + CalendarEventLogic.reminderLabel(reminder);
            }
            String kind=type.isEmpty()?"Acara":type;
            LinearLayout label = new LinearLayout(this); label.setOrientation(LinearLayout.VERTICAL);
            label.addView(singleLine(kind + " · " + when,12,muted,false));
            label.addView(eventTitle(title));
            final String eventInfo=kind + "\n" + when + details;
            final String fullDetails=kind + "\n" + title + "\n" + when + details;
            label.setContentDescription(fullDetails + ". Lihat rincian acara"); label.setFocusable(true);
            label.setOnTouchListener((v,event) -> { int action=event.getActionMasked(); if(action==MotionEvent.ACTION_DOWN) row.setPressed(true); else if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL) row.setPressed(false); return false; });
            label.setOnClickListener(v -> showDialog(dialog().setTitle(title).setMessage(eventInfo).setNegativeButton("Tutup",null).create()));
            row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
            TextView remove = button("Hapus", () -> confirmDelete(id, title));
            remove.setContentDescription("Hapus " + title + ("none".equals(e.optString("repeat","none")) ? "" : ", semua pengulangan"));
            row.addView(remove, new LinearLayout.LayoutParams(-2, -2)); page.addView(row); space(8);
        }
        if (!holidaysAvailable(selected.getYear())) { space(8); page.addView(text("Data libur belum tersedia untuk tahun ini.", 12, muted)); }
        if (holidayMessage.startsWith("Pembaruan gagal")) { space(8); page.addView(text("Data libur offline; memakai data tersimpan atau bawaan.", 12, muted)); }
        if (!storageWritable) { space(8); page.addView(text("Penyimpanan kalender bermasalah; perubahan tidak dapat disimpan.", 12, weekend)); }
        if (infoOpen) showCalendarInfo();
    }

    private void revealWeekRows(MonthGrid grid, LinearLayout original, LinearLayout finalWeek,
                                ArrayList<LinearLayout> rows, int later, int index, int generation) {
        if(generation!=revealGeneration || currentGrid!=grid) return;
        if(index>=rows.size()) {
            int at=grid.indexOfChild(original); if(at>=0) { grid.removeView(original); grid.addView(finalWeek,at); }
            return;
        }
        LinearLayout row=rows.get(index);
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,0);
        if(index<later) grid.addView(row,params); else grid.addView(row,1,params);
        android.animation.ValueAnimator animation=android.animation.ValueAnimator.ofInt(0,dp(46));
        animation.setDuration(170);
        animation.setInterpolator(new android.view.animation.PathInterpolator(.2f,0f,0f,1f));
        animation.addUpdateListener(a -> {
            if(generation!=revealGeneration || currentGrid!=grid) { a.cancel(); return; }
            params.height=(Integer)a.getAnimatedValue(); row.setLayoutParams(params);
        });
        animation.addListener(new android.animation.AnimatorListenerAdapter() {
            private boolean cancelled;
            @Override public void onAnimationCancel(android.animation.Animator a){cancelled=true;}
            @Override public void onAnimationEnd(android.animation.Animator a){
                if(!cancelled) revealWeekRows(grid,original,finalWeek,rows,later,index+1,generation);
            }
        });
        animation.start();
    }

    /** Reverse the expansion order: earliest preceding rows, then later rows from the bottom. */
    private void collapseWeekRows(MonthGrid grid,int generation) {
        int selectedRow=(CalendarDates.leadingDays(YearMonth.from(selected))+selected.getDayOfMonth()-1)/7;
        ArrayList<LinearLayout> before=new ArrayList<>(),after=new ArrayList<>();
        for(int i=1;i<grid.getChildCount();i++) {
            View child=grid.getChildAt(i); if(!(child instanceof LinearLayout) || !(child.getTag() instanceof Integer)) continue;
            int row=(Integer)child.getTag(); if(row<selectedRow)before.add((LinearLayout)child); else if(row>selectedRow)after.add((LinearLayout)child);
        }
        before.sort((a,b)->Integer.compare((Integer)a.getTag(),(Integer)b.getTag()));
        after.sort((a,b)->Integer.compare((Integer)b.getTag(),(Integer)a.getTag()));
        before.addAll(after); collapseNextRow(grid,before,0,generation);
    }
    private void collapseNextRow(MonthGrid grid,ArrayList<LinearLayout> rows,int index,int generation) {
        if(generation!=revealGeneration || currentGrid!=grid) return;
        if(index>=rows.size()) { render(); return; }
        LinearLayout row=rows.get(index); LinearLayout.LayoutParams params=(LinearLayout.LayoutParams)row.getLayoutParams();
        int start=params.height>=0?params.height:row.getHeight();
        android.animation.ValueAnimator animation=android.animation.ValueAnimator.ofInt(Math.max(0,start),0);
        animation.setDuration(170); animation.setInterpolator(new android.view.animation.PathInterpolator(.2f,0f,0f,1f));
        animation.addUpdateListener(a->{ if(generation!=revealGeneration || currentGrid!=grid) {a.cancel();return;} params.height=(Integer)a.getAnimatedValue();row.setLayoutParams(params); });
        animation.addListener(new android.animation.AnimatorListenerAdapter(){
            private boolean cancelled;
            @Override public void onAnimationCancel(android.animation.Animator a){cancelled=true;}
            @Override public void onAnimationEnd(android.animation.Animator a){if(!cancelled && generation==revealGeneration && currentGrid==grid){grid.removeView(row);collapseNextRow(grid,rows,index+1,generation);}}
        });
        animation.start();
    }

    private void closeCalendarInfo(boolean restoreFocus) {
        infoOpen=false;
        if (infoOverlay!=null && infoOverlay.getParent() instanceof android.view.ViewGroup)
            ((android.view.ViewGroup)infoOverlay.getParent()).removeView(infoOverlay);
        infoOverlay=null;
        if(calendarCard!=null) calendarCard.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        if(restoreFocus && calendarInfoButton!=null) calendarInfoButton.requestFocus();
    }

    private void showCalendarInfo() {
        if(calendarCardLayer==null || infoOverlay!=null) return;
        infoOpen=true;
        YearMonth month=YearMonth.from(selected);
        StringBuilder info = new StringBuilder("Garis merah: libur nasional. Garis kuning: peringatan. Garis jingga: acara. Beberapa garis berarti beberapa penanda.\n\nLibur dan peringatan bulan ini:\n");
        boolean found = false;
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            JSONArray entries = holidaysFor(month.atDay(day));
            for (int i=0; i<entries.length(); i++) {
                JSONObject e = entries.optJSONObject(i); if (e == null) continue;
                info.append(day).append(" · ").append(holidayText(e)).append("\n"); found = true;
            }
        }
        if (!found) info.append("Tidak ada data untuk bulan ini.\n");
        info.append("\n").append(holidayStatus());
        info.append("\n\nAcara hanya disimpan di perangkat tanpa sinkronisasi atau cadangan. Pengingat berupa notifikasi perangkat; dapat terlambat jika izin alarm tepat waktu tidak aktif. Menghapus data aplikasi akan menghapus acara. Menghapus acara berulang menghapus semua pengulangannya.");
        FrameLayout overlay=new FrameLayout(this); infoOverlay=overlay;
        overlay.setBackgroundColor(cardColor); overlay.setOnClickListener(v -> closeCalendarInfo(true));
        calendarCard.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        calendarCardLayer.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(8),dp(4),dp(8),dp(8)); new AppUi(this).soft(box,cardColor,false);
        box.setClickable(true);
        FrameLayout.LayoutParams boxParams=new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER);
        boxParams.setMargins(dp(8),dp(8),dp(8),dp(8)); overlay.addView(box,boxParams);
        LinearLayout heading=new LinearLayout(this); heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=text("Keterangan",16,ink); heading.addView(title,new LinearLayout.LayoutParams(0,dp(48),1));
        ImageButton close=actionIcon(R.drawable.ic_calendar_cancel,"Tutup keterangan",() -> closeCalendarInfo(true));
        heading.addView(close,new LinearLayout.LayoutParams(dp(48),dp(48))); box.addView(heading);
        ScrollView infoScroll=new ScrollView(this); infoScroll.setFillViewport(false);
        LinearLayout content=new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        TextView description=text(info.toString(),14,ink); description.setPadding(dp(4),dp(4),dp(4),dp(8)); content.addView(description);
        TextView refresh=button("Perbarui libur",() -> refreshHolidays(true));
        refresh.setEnabled(!holidayRefreshing); content.addView(refresh,new LinearLayout.LayoutParams(-2,dp(48)));
        infoScroll.addView(content); box.addView(infoScroll,new LinearLayout.LayoutParams(-1,0,1));
        close.requestFocus();
    }

    private Spinner choices(android.content.Context ctx, String[] values) {
        Spinner spinner = new Spinner(ctx);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(ctx, android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); spinner.setAdapter(adapter);
        return spinner;
    }
    private void formRow(LinearLayout form, String label, View field) {
        LinearLayout row=new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL);
        TextView caption=text(label,12,ink); caption.setPadding(0,0,dp(8),0);
        row.addView(caption,new LinearLayout.LayoutParams(0,-2,0.38f));
        row.addView(field,new LinearLayout.LayoutParams(0,-2,0.62f));
        form.addView(row);
    }
    private void dateTimeFields(LinearLayout form, String label, LocalDateTime[] value, int index) {
        LinearLayout fields=new LinearLayout(this); fields.setOrientation(LinearLayout.VERTICAL);
        TextView date=button(value[index].toLocalDate().toString(), () -> {});
        TextView time=button(String.format(Locale.ROOT,"%02d:%02d",value[index].getHour(),value[index].getMinute()), () -> {});
        date.setContentDescription(label); time.setContentDescription(index==0 ? "Waktu mulai" : "Waktu selesai");
        date.setTextSize(12); time.setTextSize(12); date.setPadding(dp(2),dp(6),dp(2),dp(6));
        date.setOnClickListener(v -> {
            LocalDateTime d=value[index];
            DatePickerDialog picker=new DatePickerDialog(this, dark ? R.style.LauncherDialogDark : R.style.LauncherDialogLight,
                (view,y,m,day) -> { value[index]=value[index].withDayOfMonth(1).withYear(y).withMonth(m+1).withDayOfMonth(day); date.setText(value[index].toLocalDate().toString()); },
                d.getYear(),d.getMonthValue()-1,d.getDayOfMonth());
            picker.show(); new AppUi(this).styleDialogButtons(picker);
        });
        time.setOnClickListener(v -> {
            LocalDateTime d=value[index];
            TimePickerDialog picker=new TimePickerDialog(this, dark ? R.style.LauncherDialogDark : R.style.LauncherDialogLight,
                (view,h,m) -> { value[index]=value[index].withHour(h).withMinute(m); time.setText(String.format(Locale.ROOT,"%02d:%02d",h,m)); }, d.getHour(),d.getMinute(),true);
            picker.show(); new AppUi(this).styleDialogButtons(picker);
        });
        fields.addView(date,new LinearLayout.LayoutParams(-1,-2)); fields.addView(time,new LinearLayout.LayoutParams(-1,-2)); formRow(form,label,fields);
    }
    private void dialogIconButton(AlertDialog dialog, int which, int drawable, String description) {
        android.widget.Button button=dialog.getButton(which); Drawable icon=getDrawable(drawable).mutate();
        icon.setTint(ink); icon.setBounds(0,0,dp(24),dp(24)); button.setText("");
        button.setCompoundDrawables(icon,null,null,null); button.setGravity(Gravity.CENTER); button.setMinWidth(dp(48)); button.setMinHeight(dp(48));
        button.setContentDescription(description); button.setTooltipText(description);
    }
    private void offerExactReminderPermission() {
        if (Build.VERSION.SDK_INT < 31 || CalendarReminders.exact(this)) return;
        showDialog(dialog().setTitle("Pengingat tepat waktu")
            .setMessage("Tanpa izin alarm & pengingat, notifikasi tetap dijadwalkan tetapi dapat terlambat. Anda dapat mengaktifkannya di setelan.")
            .setPositiveButton("Buka setelan", (d,w) -> {
                try { startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:"+getPackageName()))); }
                catch (Exception ex) { Toast.makeText(this,"Buka izin alarm & pengingat di setelan aplikasi.",Toast.LENGTH_LONG).show(); }
            }).setNegativeButton("Nanti",null).create());
    }
    private void requestCalendarNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 42);
            return;
        }
        if (!((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).areNotificationsEnabled())
            Toast.makeText(this,"Aktifkan notifikasi launcher di setelan agar pengingat tampil.",Toast.LENGTH_LONG).show();
        offerExactReminderPermission();
    }
    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults);
        if (requestCode==42) {
            if (grantResults.length==0 || grantResults[0]!=PackageManager.PERMISSION_GRANTED)
                Toast.makeText(this,"Notifikasi ditolak; aktifkan di setelan agar pengingat tampil.",Toast.LENGTH_LONG).show();
            offerExactReminderPermission();
        }
    }
    private void addEvent() {
        AlertDialog.Builder builder=dialog(); android.content.Context ctx=builder.getContext();
        LinearLayout form = new LinearLayout(this); form.setOrientation(LinearLayout.VERTICAL); form.setPadding(dp(20), dp(8), dp(20), dp(8));
        EditText title = new EditText(ctx); title.setTypeface(doto); title.setSingleLine(true); title.setHint("Nama acara"); title.setContentDescription("Nama acara");
        title.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)}); new AppUi(this).soft(title,cardColor,true); title.setTextColor(ink); title.setHintTextColor(muted); title.setPadding(dp(12),dp(8),dp(12),dp(8)); formRow(form,"Nama acara",title);
        VoiceController.addDialogVoiceRow(this,form);
        String[] types={"Pribadi","Pekerjaan","Keluarga","Lainnya"}; Spinner type=choices(ctx,types); type.setContentDescription("Jenis acara"); formRow(form,"Jenis acara",type);
        LocalDateTime[] values={selected.atTime(9,0),selected.atTime(10,0)};
        dateTimeFields(form,"Tanggal mulai",values,0); dateTimeFields(form,"Tanggal selesai",values,1);
        Spinner repeat=choices(ctx,new String[]{"Tidak","Harian","Mingguan","Bulanan","Tahunan","Khusus"}); repeat.setContentDescription("Ulangi"); formRow(form,"Ulangi",repeat);
        LinearLayout custom=new LinearLayout(this); custom.setGravity(Gravity.CENTER_VERTICAL);
        EditText interval=new EditText(ctx); interval.setInputType(InputType.TYPE_CLASS_NUMBER); interval.setText("1"); interval.setContentDescription("Interval pengulangan"); interval.setFilters(new InputFilter[]{new InputFilter.LengthFilter(3)});
        new AppUi(this).soft(interval,cardColor,true); interval.setTextColor(ink); interval.setPadding(dp(8),dp(8),dp(8),dp(8));
        custom.addView(interval,new LinearLayout.LayoutParams(dp(52),-2));
        Spinner unit=choices(ctx,new String[]{"hari","minggu","bulan","tahun"}); unit.setContentDescription("Satuan pengulangan"); custom.addView(unit,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout customRow=new LinearLayout(this); customRow.setOrientation(LinearLayout.VERTICAL); formRow(customRow,"Setiap",custom); form.addView(customRow); customRow.setVisibility(View.GONE);
        repeat.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) { customRow.setVisibility(pos==5 ? View.VISIBLE : View.GONE); }
            public void onNothingSelected(AdapterView<?> parent) { }
        });
        int[] reminders={-1,0,10,60,1440}; Spinner reminder=choices(ctx,new String[]{"Tidak","Saat dimulai","10 menit","1 jam","1 hari","Khusus"}); reminder.setContentDescription("Pengingat"); formRow(form,"Pengingat",reminder);
        LinearLayout customReminder=new LinearLayout(this); customReminder.setGravity(Gravity.CENTER_VERTICAL);
        EditText reminderAmount=new EditText(ctx); reminderAmount.setInputType(InputType.TYPE_CLASS_NUMBER); reminderAmount.setText("1"); reminderAmount.setFilters(new InputFilter[]{new InputFilter.LengthFilter(3)}); reminderAmount.setContentDescription("Jumlah waktu pengingat");
        new AppUi(this).soft(reminderAmount,cardColor,true); reminderAmount.setTextColor(ink); reminderAmount.setPadding(dp(8),dp(8),dp(8),dp(8));
        customReminder.addView(reminderAmount,new LinearLayout.LayoutParams(dp(52),-2));
        Spinner reminderUnit=choices(ctx,new String[]{"menit","jam","hari"}); reminderUnit.setContentDescription("Satuan waktu pengingat"); customReminder.addView(reminderUnit,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout reminderRow=new LinearLayout(this); reminderRow.setOrientation(LinearLayout.VERTICAL); formRow(reminderRow,"Sebelum",customReminder); form.addView(reminderRow); reminderRow.setVisibility(View.GONE);
        reminder.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) { reminderRow.setVisibility(pos==5 ? View.VISIBLE : View.GONE); }
            public void onNothingSelected(AdapterView<?> parent) { }
        });
        form.addView(text("Pengulangan khusus: setiap N hari, minggu, bulan, atau tahun. Hapus menghapus seluruh rangkaian.",12,muted));
        ScrollView body=new ScrollView(ctx); body.addView(form);
        AlertDialog dialog = builder.setTitle("Tambah acara").setView(body).setNegativeButton("Batal", null).setPositiveButton("Simpan", null).create();
        dialog.setOnShowListener(ignored -> {
            styleDialog(dialog);
            dialogIconButton(dialog, AlertDialog.BUTTON_NEGATIVE, R.drawable.ic_calendar_cancel, "Batal");
            dialogIconButton(dialog, AlertDialog.BUTTON_POSITIVE, R.drawable.ic_calendar_save, "Simpan");
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String name=title.getText().toString().trim();
                if (!CalendarDates.validTitle(name)) { title.setError("Isi nama acara (maks. 80 karakter)"); return; }
                String startDate=values[0].toLocalDate().toString(), endDate=values[1].toLocalDate().toString();
                String startTime=String.format(Locale.ROOT,"%02d:%02d",values[0].getHour(),values[0].getMinute()), endTime=String.format(Locale.ROOT,"%02d:%02d",values[1].getHour(),values[1].getMinute());
                if (!CalendarEventLogic.validRange(startDate,startTime,endDate,endTime)) { Toast.makeText(this,"Waktu selesai harus setelah mulai, dalam 366 hari dan tahun 1900–2100.",Toast.LENGTH_LONG).show(); return; }
                String[] units={"day","week","month","year"}; int position=repeat.getSelectedItemPosition();
                int n=1; if (position==5) { try { n=Integer.parseInt(interval.getText().toString()); } catch(Exception ex) { n=0; } if(n<1 || n>999) { interval.setError("Gunakan 1–999"); return; } }
                String frequency=position==0 ? "none" : units[position==5 ? unit.getSelectedItemPosition() : position-1];
                int before;
                if (reminder.getSelectedItemPosition()==5) {
                    int count; try { count=Integer.parseInt(reminderAmount.getText().toString()); } catch (Exception ex) { count=0; }
                    if (count<1 || count>999) { reminderAmount.setError("Gunakan 1–999"); return; }
                    int[] factors={1,60,1440}; before=count*factors[reminderUnit.getSelectedItemPosition()];
                } else before=reminders[reminder.getSelectedItemPosition()];
                JSONArray events=readEvents();
                try {
                    JSONObject event = new JSONObject(); event.put("id",UUID.randomUUID().toString()); event.put("title",name); event.put("type",types[type.getSelectedItemPosition()]);
                    event.put("date",startDate); event.put("time",startTime); event.put("endDate",endDate); event.put("endTime",endTime);
                    event.put("repeat",frequency); event.put("interval",n); event.put("reminder",before);
                    events.put(event); if(!saveEvents(events)) { storageError(); return; }
                    CalendarReminders.schedule(this,event); dialog.dismiss(); render();
                    if (before >= 0) { requestCalendarNotifications(); if(CalendarReminders.nextReminder(event,System.currentTimeMillis())==0) Toast.makeText(this,"Tidak ada pengingat mendatang untuk acara ini.",Toast.LENGTH_LONG).show(); }
                } catch (JSONException ex) { title.setError("Acara tidak dapat disimpan"); }
            });
        });
        dialog.setOnDismissListener(d -> VoiceController.cancelReviewForDialog(this,dialog));
        dialog.show(); VoiceController.watchDialog(this,dialog);
    }

    private void confirmDelete(String id, String title) {
        AlertDialog dialog = dialog().setMessage("Hapus acara \"" + title + "\"? Semua pengulangan juga akan dihapus.")
                .setNegativeButton("Batal", null).setPositiveButton("Hapus", (d, w) -> {
                    JSONArray old = readEvents(), kept = new JSONArray();
                    for (int i = 0; i < old.length(); i++) {
                        JSONObject event = old.optJSONObject(i);
                        if (event != null && !id.equals(event.optString("id"))) kept.put(event);
                    }
                    if (!saveEvents(kept)) { storageError(); return; }
                    CalendarReminders.cancel(this,id); render();
                }).create();
        dialog.setOnShowListener(ignored -> {
            styleDialog(dialog);
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTypeface(doto);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTypeface(doto);
        });
        dialog.show();
    }
}
