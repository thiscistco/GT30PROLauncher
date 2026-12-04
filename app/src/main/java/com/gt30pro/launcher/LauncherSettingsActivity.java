package com.gt30pro.launcher;

import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.Switch;
import android.os.Handler;
import android.os.Looper;

/** Explicit controls and honest capability status, not a voice authentication screen. */
public final class LauncherSettingsActivity extends SwipeBackActivity {
    private AppUi ui;
    private Typeface font;
    private LinearLayout content;
    private TextView modelStatus;
    private int selectedModel;
    private TextView modelChoice;
    private Switch overlaySwitch;
    private boolean changingOverlaySwitch;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable updateModel=new Runnable() { public void run() {
        if(modelStatus!=null) modelStatus.setText(ModelDownload.status(LauncherSettingsActivity.this,selectedModel));
        handler.postDelayed(this,1000);
    }};
    @Override protected boolean supportsBottomSwipe() { return true; }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ui=new AppUi(this); ui.window(this);
        font=Typeface.createFromAsset(getAssets(),"fonts/Nunito.ttf");
        ScrollView scroll=new ScrollView(this); scroll.setBackgroundColor(ui.canvas); scroll.setFillViewport(true);
        content=new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(dp(20),dp(24),dp(20),dp(24));
        scroll.addView(content); AppUi.setPageContent(this,scroll,content,24);
        LinearLayout header=ui.header(this,font,"Setelan");
        SettingsButtonStyle.apply(header.getChildAt(0),ui); content.addView(header);
        section("Launcher");
        button("Pilih launcher bawaan",() -> open(new Intent(Settings.ACTION_HOME_SETTINGS)));
        Switch glow=new Switch(this); glow.setText("Animasi lampu jalur"); glow.setTextColor(ui.ink); glow.setTypeface(font);
        styleSwitch(glow); glow.setPadding(dp(12),0,dp(12),0); glow.setMinHeight(dp(48)); glow.setChecked(getSharedPreferences("launcher_effects",MODE_PRIVATE).getBoolean("amber_glow",true)); glow.setSelected(glow.isChecked());
        glow.setOnCheckedChangeListener((v,checked) -> { glow.setSelected(checked); getSharedPreferences("launcher_effects",MODE_PRIVATE).edit().putBoolean("amber_glow",checked).apply(); });
        content.addView(glow);
        themeChoices();
        text("Ukuran tombol, ikon, dan teks berubah bersama.");
        sizeChoices("Ukuran tombol",SharedAppearance.BUTTON);
        button("Izin kunci layar double tap",() -> {
            android.content.ComponentName admin=new android.content.ComponentName(this,ScreenLockAdmin.class);
            android.app.admin.DevicePolicyManager policy=(android.app.admin.DevicePolicyManager)getSystemService(DEVICE_POLICY_SERVICE);
            if(policy!=null && policy.isAdminActive(admin)) {
                ui.dialog(this).setMessage("Cabut izin kunci layar? Double tap tidak akan mengunci sampai diaktifkan kembali.")
                    .setNegativeButton("Batal",null).setPositiveButton("Cabut",(d,w) -> policy.removeActiveAdmin(admin)).show();
            } else open(new Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                    .putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN,admin)
                    .putExtra(android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION,"Opsional: mengunci layar dengan double tap di homescreen."));
        });
        section("Perizinan");
        text("Kelola izin mikrofon, notifikasi, dan lokasi.");
        button("Buka izin aplikasi",() -> open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))));
        section("Voice command dan voice typing");
        overlayControls();
        text("Mode mulai langsung tetap memakai yo dan ketik; dikte hanya di kolom launcher.");
        text("Pengenalan khusus suara Anda belum tersedia. Siapa pun dapat memicu suara; audio mungkin dikirim ke layanan Android.");
        triggerControls();
        text("Selalu mendengarkan dengan kata pemicu belum tersedia. Chat lokal tersedia sebagai fitur percobaan.");
        button("Setelan pengenalan suara Android",() -> open(new Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)));
        button("Mulai voice command",() -> VoiceController.start(this,VoiceCommands.COMMAND));
        button("Mulai voice typing",() -> VoiceController.start(this,VoiceCommands.TYPING));
        button("Hentikan suara",() -> VoiceController.stop(this));
        section("Output suara");
        Switch voiceOutput=new Switch(this);voiceOutput.setText("Aktifkan output suara");voiceOutput.setTextColor(ui.ink);voiceOutput.setTypeface(font);
        styleSwitch(voiceOutput);voiceOutput.setPadding(dp(12),0,dp(12),0);voiceOutput.setMinHeight(dp(48));
        voiceOutput.setChecked(VoiceOutputPreferences.enabled(this));voiceOutput.setSelected(voiceOutput.isChecked());
        voiceOutput.setOnCheckedChangeListener((v,checked) -> {voiceOutput.setSelected(checked);VoiceOutputPreferences.set(this,checked);});content.addView(voiceOutput);
        text("Salam dan jawaban memakai suara Indonesia offline jika tersedia; mulut bergerak secara perkiraan.");
        button("Setelan text-to-speech Android",() -> open(new Intent("com.android.settings.TTS_SETTINGS")));
        section("Model AI lokal");
        text("Chat lokal memakai CPU dan model terverifikasi; memori, kecepatan dan kompatibilitas belum diuji pada perangkat ini.");
        selectedModel=Math.max(0,Math.min(ModelDownload.MODELS.length-1,getPreferences(MODE_PRIVATE).getInt("model_choice",0)));
        modelChoice=new TextView(this);modelChoice.setTypeface(font,Typeface.BOLD);modelChoice.setTextColor(ui.ink);content.addView(modelChoice);
        modelStatus=new TextView(this);modelStatus.setTextColor(ui.muted);modelStatus.setTypeface(font);modelStatus.setTextSize(14);content.addView(modelStatus);
        refreshModelChoice();
        button("Buka chat lokal",() -> open(new Intent(this,LocalChatActivity.class)));
        button("Pilih model",() -> {
            String[] names=new String[ModelDownload.MODELS.length];for(int i=0;i<names.length;i++)names[i]=ModelDownload.MODELS[i].name;
            ui.dialog(this).setTitle("Pilih model AI").setSingleChoiceItems(names,selectedModel,(d,i) -> {
                selectedModel=i;getPreferences(MODE_PRIVATE).edit().putInt("model_choice",i).apply();refreshModelChoice();d.dismiss();
            }).setNegativeButton("Batal",null).show();
        });
        button("Unduh model AI",() -> {final int index=selectedModel;ModelDownload.Model m=ModelDownload.MODELS[index];
            ui.dialog(this).setTitle("Unduh "+m.name+"?")
                .setMessage("Perlu internet dan ruang kosong tambahan. Server menerima alamat IP Anda. Biarkan aplikasi terbuka. Runtime chat lokal bersifat percobaan; performa belum diuji pada perangkat ini.")
                .setNegativeButton("Batal",null).setPositiveButton("Unduh",(d,w) -> { ModelDownload.start(this,index);refreshModelChoice(); }).show();
        });
        button("Batalkan unduhan model",() -> { ModelDownload.cancel();refreshModelChoice(); });
        button("Hapus model AI",() -> {final int index=selectedModel;ui.dialog(this).setMessage("Hapus "+ModelDownload.MODELS[index].name+"?")
            .setNegativeButton("Batal",null).setPositiveButton("Hapus",(d,w) -> { if(!ModelDownload.delete(this,index)) Toast.makeText(this,"Tunggu unduhan atau chat lokal selesai.",Toast.LENGTH_LONG).show();refreshModelChoice(); }).show();});
    }
    private void refreshModelChoice() {
        if(modelChoice!=null)modelChoice.setText(ModelDownload.MODELS[selectedModel].name);
        if(modelStatus!=null)modelStatus.setText(ModelDownload.status(this,selectedModel));
    }
    @Override protected void onResume() { super.onResume(); AppUi current=new AppUi(this); if(ui!=null && (ui.dark!=current.dark || !ui.choice.equals(current.choice))) { recreate(); return; } handler.removeCallbacks(updateModel); handler.post(updateModel); syncOverlaySwitch(); }
    @Override protected void onPause() { handler.removeCallbacks(updateModel); super.onPause(); }
    private void syncOverlaySwitch() {
        if(overlaySwitch==null)return;
        changingOverlaySwitch=true;overlaySwitch.setChecked(VoiceOverlayService.running() && Settings.canDrawOverlays(this));overlaySwitch.setSelected(overlaySwitch.isChecked());changingOverlaySwitch=false;
    }
    private void overlayControls() {
        text("Tombol di atas aplikasi lain memerlukan izin. Dikte lintas aplikasi belum tersedia.");
        overlaySwitch=new Switch(this);overlaySwitch.setText("Tombol suara di atas aplikasi lain");overlaySwitch.setTextColor(ui.ink);overlaySwitch.setTypeface(font);
        styleSwitch(overlaySwitch);overlaySwitch.setPadding(dp(12),0,dp(12),0);overlaySwitch.setMinHeight(dp(48));content.addView(overlaySwitch);syncOverlaySwitch();
        overlaySwitch.setOnCheckedChangeListener((v,enabled) -> {
            overlaySwitch.setSelected(enabled);
            if(changingOverlaySwitch)return;
            if(!enabled) {stopService(new Intent(this,VoiceOverlayService.class));return;}
            if(!Settings.canDrawOverlays(this)) {
                syncOverlaySwitch();
                ui.dialog(this).setTitle("Izinkan tombol di atas aplikasi lain?")
                    .setMessage("Android akan membuka pengaturan izin. Izin ini memungkinkan tombol menutupi sebagian aplikasi lain. Setelah kembali, aktifkan sakelar ini lagi. Tombol tidak merekam sampai Anda memintanya.")
                    .setNegativeButton("Batal",null).setPositiveButton("Buka izin",(d,w) -> open(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())))).show();return;
            }
            if(!VoiceOverlayService.notificationsAllowed(this)) {
                syncOverlaySwitch();
                if(android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
                    requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},735);
                else ui.dialog(this).setMessage("Aktifkan notifikasi launcher agar kontrol untuk menyembunyikan tombol tersedia, lalu aktifkan sakelar lagi.")
                    .setNegativeButton("Batal",null).setPositiveButton("Setelan notifikasi",(d,w) -> open(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()))).show();
                return;
            }
            try {startForegroundService(new Intent(this,VoiceOverlayService.class).setAction(VoiceOverlayService.START));handler.postDelayed(this::syncOverlaySwitch,500);}
            catch(RuntimeException ex) {syncOverlaySwitch();Toast.makeText(this,"Tombol mengambang tidak dapat dimulai.",Toast.LENGTH_LONG).show();}
        });
    }
    private void triggerControls() {
        text("Opsional untuk panel tombol suara: kata pemicu memilih mode; centang tetap diperlukan. Mode mulai langsung dan dikte di kolom aktif tidak memakai pengaturan ini.");
        Switch toggle=new Switch(this);toggle.setText("Gunakan kata pemicu");toggle.setTextColor(ui.ink);toggle.setTypeface(font);styleSwitch(toggle);toggle.setPadding(dp(12),0,dp(12),0);toggle.setMinHeight(dp(48));
        toggle.setChecked(VoiceTriggerPreferences.get(this).getBoolean(VoiceTriggerPreferences.ENABLED,false));toggle.setSelected(toggle.isChecked());
        toggle.setOnCheckedChangeListener((v,checked) -> {toggle.setSelected(checked);VoiceTriggerPreferences.get(this).edit().putBoolean(VoiceTriggerPreferences.ENABLED,checked).apply();});
        content.addView(toggle);
        button("Atur kata pemicu",() -> {
            android.content.SharedPreferences p=VoiceTriggerPreferences.get(this);
            LinearLayout fields=new LinearLayout(this);fields.setOrientation(LinearLayout.VERTICAL);fields.setPadding(dp(20),0,dp(20),0);
            String[] keys={VoiceTriggerPreferences.COMMAND,VoiceTriggerPreferences.TYPING,VoiceTriggerPreferences.CHAT};
            String[] defaults={"yo","ketik","robot"},labels={"Perintah", "Dikte", "Chatbot lokal"};
            android.widget.EditText[] edits=new android.widget.EditText[3];
            for(int i=0;i<edits.length;i++) {
                LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.VERTICAL);
                TextView label=new TextView(this);label.setText(labels[i]);label.setTextColor(ui.ink);label.setTypeface(font,Typeface.BOLD);label.setTextSize(14);
                android.widget.EditText e=new android.widget.EditText(this);edits[i]=e;e.setId(View.generateViewId());label.setLabelFor(e.getId());e.setSingleLine(true);e.setContentDescription(labels[i]);
                e.setTypeface(font,Typeface.BOLD);e.setTextColor(ui.ink);e.setHintTextColor(ui.muted);e.setTextSize(16);
                e.setText(p.getString(keys[i],defaults[i]));e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(48)});
                ui.soft(e,ui.control,true,12f);e.setPadding(dp(14),dp(8),dp(14),dp(8));e.setMinHeight(dp(48));
                row.addView(label,new LinearLayout.LayoutParams(-1,-2));
                LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,-2);ep.topMargin=dp(6);row.addView(e,ep);
                LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.bottomMargin=dp(12);fields.addView(row,rp);
            }
            ScrollView fieldScroll=new ScrollView(this);fieldScroll.setFillViewport(false);fieldScroll.addView(fields);
            android.app.AlertDialog d=ui.dialog(this).setTitle("Kata pemicu").setMessage("Gunakan kata berbeda; chat lokal membutuhkan model terverifikasi.").setView(fieldScroll).setNegativeButton("Batal",null).setPositiveButton("Simpan",null).create();
            d.setOnShowListener(ignored -> {
                for(int which:new int[]{android.app.AlertDialog.BUTTON_POSITIVE,android.app.AlertDialog.BUTTON_NEGATIVE}){
                    Button action=d.getButton(which);action.setTypeface(font,Typeface.BOLD);action.setTextColor(ui.ink);ui.soft(action,ui.control,false,12f);
                }
                TextView message=d.findViewById(android.R.id.message);if(message!=null){message.setTypeface(font);message.setTextColor(ui.muted);}
                int titleId=getResources().getIdentifier("alertTitle","id","android");View title=d.findViewById(titleId);if(title instanceof TextView){((TextView)title).setTypeface(font,Typeface.BOLD);((TextView)title).setTextColor(ui.ink);}
                d.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String a=edits[0].getText().toString(),b=edits[1].getText().toString(),c=edits[2].getText().toString();
                try {new VoiceTriggerSession(a,b,c,30000);} catch(IllegalArgumentException bad) {Toast.makeText(this,bad.getMessage(),Toast.LENGTH_LONG).show();return;}
                p.edit().putString(keys[0],a.trim()).putString(keys[1],b.trim()).putString(keys[2],c.trim()).apply();d.dismiss();
            });});d.show();
            if(d.getWindow()!=null)d.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            VoiceController.watchDialog(this,d);
        });
    }
    private void styleSwitch(Switch sw) {
        SettingsButtonStyle.apply(sw,ui);
        sw.setThumbTintList(android.content.res.ColorStateList.valueOf(ui.ink));
        sw.setTrackTintList(android.content.res.ColorStateList.valueOf(ui.border));
    }
    private int dp(int v) { return Math.round(v*getResources().getDisplayMetrics().density); }
    private void section(String title) {
        TextView t=new TextView(this); t.setText(title); t.setTypeface(font,Typeface.BOLD); t.setTextColor(ui.ink); t.setTextSize(18);
        t.setPadding(0,dp(22),0,dp(8)); content.addView(t);
    }
    private void text(String value) {
        TextView t=new TextView(this); t.setText(value); t.setTextColor(ui.muted); t.setTextSize(14); t.setTypeface(font);
        t.setPadding(0,dp(4),0,dp(10)); content.addView(t);
    }
    private void themeChoices() {
        LinearLayout row=new LinearLayout(this); row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setContentDescription("Pilihan tema aplikasi");
        String[] values={"system","light","dark"}; String[] names={"Ikuti perangkat","Terang","Gelap"};
        int[] icons={R.drawable.ic_calendar_theme_system,R.drawable.ic_calendar_theme_light,R.drawable.ic_calendar_theme_dark};
        for(int i=0;i<values.length;i++) {
            final String value=values[i]; boolean active=value.equals(ui.choice);
            android.widget.ImageButton choice=new android.widget.ImageButton(this); choice.setImageResource(icons[i]);
            choice.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER); choice.setPadding(dp(12),dp(12),dp(12),dp(12));
            SettingsButtonStyle.apply(choice,ui); choice.setColorFilter(ui.ink);
            choice.setContentDescription("Tema "+names[i]+(active?", dipilih":"")); choice.setTooltipText("Tema "+names[i]); choice.setSelected(active);
            LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(dp(48),dp(48)); size.setMargins(0,dp(8),dp(8),dp(8)); row.addView(choice,size);
            choice.setOnClickListener(v->{ if(!value.equals(ui.choice)) { getSharedPreferences("calendar_appearance",MODE_PRIVATE).edit().putString("theme",value).apply(); recreate(); } });
        }
        content.addView(row);
    }
    private void sizeChoices(String label,String key) {
        TextView heading=new TextView(this); heading.setText(label); heading.setTypeface(font,Typeface.BOLD);
        heading.setTextColor(ui.ink); heading.setTextSize(16); heading.setPadding(0,dp(10),0,dp(4)); content.addView(heading);
        LinearLayout row=new LinearLayout(this); row.setContentDescription(label);
        String[] values={"small","medium","large"}, names={"Kecil","Sedang","Besar"};
        android.widget.ImageButton[] options=new android.widget.ImageButton[values.length];
        Runnable refresh=() -> {
            String current=SharedAppearance.choice(this,key);
            for(int i=0;i<values.length;i++) {
                boolean selected=values[i].equals(current); android.widget.ImageButton b=options[i];
                b.setSelected(selected);SettingsButtonStyle.apply(b,ui);
                b.setContentDescription(label+" "+names[i]+(selected?", dipilih":""));
            }
        };
        for(int i=0;i<values.length;i++) {
            final String value=values[i];android.widget.ImageButton b=new android.widget.ImageButton(this);options[i]=b;
            b.setImageDrawable(new SettingsSizeIcon(ui.ink,i));b.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);b.setPadding(dp(10),dp(10),dp(10),dp(10));
            b.setTooltipText(names[i]);b.setMinimumWidth(dp(48));b.setMinimumHeight(dp(48));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(48),dp(48));if(i>0)lp.leftMargin=dp(8);row.addView(b,lp);
            b.setOnClickListener(v -> { getSharedPreferences(SharedAppearance.PREFS,MODE_PRIVATE).edit().putString(key,value).apply(); refresh.run(); });
        }
        content.addView(row); refresh.run();
    }
    private void button(String label,Runnable action) {
        Button b=new Button(this); b.setText(label); b.setAllCaps(false); b.setTextColor(ui.ink); b.setTypeface(font,Typeface.BOLD); SettingsButtonStyle.apply(b,ui);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,dp(4),0,dp(4)); content.addView(b,p);
        b.setMinHeight(dp(48)); b.setOnClickListener(v -> action.run());
    }
    private void open(Intent intent) {
        try { startActivity(intent); } catch (RuntimeException e) { Toast.makeText(this,"Setelan ini tidak tersedia di perangkat.",Toast.LENGTH_LONG).show(); }
    }
}
