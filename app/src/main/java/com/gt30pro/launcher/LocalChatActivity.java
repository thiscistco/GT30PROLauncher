package com.gt30pro.launcher;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;

/** Local-only conversation, held in memory and discarded when this screen closes. */
public final class LocalChatActivity extends SwipeBackActivity {
    static final String EXTRA_PROMPT="local_chat_prompt";
    private final ArrayList<String> history=new ArrayList<>();
    private LocalChatRuntime.Job job;
    private EditText input;private TextView transcript,status;private Button send,cancel;
    private ScrollView scroll;private String pending;private boolean voiceChatRequested;
    private VoiceReplies replies;private int speechGeneration;
    private final android.os.Handler speechHandler=new android.os.Handler(android.os.Looper.getMainLooper());
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);AppUi ui=new AppUi(this,true);ui.window(this);
        replies=new VoiceReplies(this,new android.os.Handler(android.os.Looper.getMainLooper()));
        Typeface font=Typeface.createFromAsset(getAssets(),"fonts/Nunito.ttf");
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(16),dp(16),dp(16));root.setBackgroundColor(ui.canvas);
        AppUi.setPageContent(this,root,root,24);
        root.addView(ui.header(this,font,"Chat lokal"));
        status=new TextView(this);status.setTypeface(font);status.setTextColor(ui.muted);status.setText("Jawaban diproses di perangkat. Riwayat hanya di memori dan hilang saat layar ditutup.");root.addView(status);
        scroll=new ScrollView(this);transcript=new TextView(this);transcript.setTextColor(ui.ink);transcript.setTextSize(16);transcript.setTypeface(font);transcript.setTextIsSelectable(true);transcript.setPadding(0,dp(12),0,dp(12));scroll.addView(transcript);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        input=new EditText(this);input.setTypeface(font);input.setTextColor(ui.ink);input.setHintTextColor(ui.muted);input.setHint("Tulis pertanyaan");input.setContentDescription("Pertanyaan chat lokal");input.setMinLines(1);input.setMaxLines(4);input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(1200)});root.addView(input);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.END);send=new Button(this);send.setText("Kirim");cancel=new Button(this);cancel.setText("Batalkan jawaban");cancel.setEnabled(false);row.addView(cancel);row.addView(send);root.addView(row);
        for(Button button:new Button[]{send,cancel}){button.setTypeface(font,Typeface.BOLD);button.setTextColor(ui.ink);ui.soft(button,ui.control,false);}
        send.setOnClickListener(v -> submit(input.getText().toString()));cancel.setOnClickListener(v -> cancelJob("Jawaban dibatalkan."));
        LinearLayout faceActions=new LinearLayout(this);faceActions.setGravity(Gravity.END);
        Button panelInput=new Button(this);panelInput.setText("Tulis di panel");Button voiceInput=new Button(this);voiceInput.setText("Input suara");
        for(Button button:new Button[]{panelInput,voiceInput}){button.setTypeface(font,Typeface.BOLD);button.setTextColor(ui.ink);ui.soft(button,ui.control,false);faceActions.addView(button);}
        root.addView(faceActions);
        panelInput.setOnClickListener(v -> {voiceChatRequested=false;prepareFaceInput();if(!showFace(""))status.setText("Panel belum siap. Hentikan suara lalu coba lagi.");});
        voiceInput.setOnClickListener(v -> {prepareFaceInput();VoiceController.finishOutput(this);input.clearFocus();voiceChatRequested=true;status.setText("Ucapkan pertanyaan. Tekan centang atau ucapkan setuju; otomatis setelah 5 detik. Ucapkan batal untuk membatalkan.");VoiceController.start(this,VoiceCommands.COMBINED);});
        String prompt=getIntent().getStringExtra(EXTRA_PROMPT);getIntent().removeExtra(EXTRA_PROMPT);
        if(state==null && prompt!=null && !prompt.trim().isEmpty())root.post(() -> submit(prompt));
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private void render(String answer){
        StringBuilder sb=new StringBuilder();for(int i=0;i<history.size();i++)sb.append(i%2==0?"Anda: ":"Asisten: ").append(history.get(i)).append("\n\n");
        if(pending!=null)sb.append("Anda: ").append(pending).append("\n\nAsisten: ").append(answer==null?"":answer);
        transcript.setText(sb.toString());scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }
    private void setWorking(boolean busy){send.setEnabled(!busy);cancel.setEnabled(busy);input.setEnabled(!busy);}
    private void submit(String value){
        if(job!=null)return;VoiceController.finishOutput(this);replies.cancel();speechGeneration++;
        String message=value==null?"":value.trim();
        if(message.isEmpty()){status.setText("Tulis pertanyaan terlebih dahulu.");return;}
        if(message.length()>1200){status.setText("Pertanyaan terlalu panjang (maksimum 1200 karakter).");return;}
        while(history.size()>6){history.remove(0);history.remove(0);}
        ArrayList<String> turns=new ArrayList<>(history);turns.add(message);
        int index=getSharedPreferences("LauncherSettingsActivity",MODE_PRIVATE).getInt("model_choice",0);
        pending=message;render("");status.setText("Memverifikasi model dan menyiapkan jawaban lokal…");setWorking(true);showFace("Menyiapkan jawaban lokal…");
        job=LocalChatRuntime.start(this,index,turns,new LocalChatRuntime.Listener(){
            public void onUpdate(String text){render(text);status.setText("Menyusun jawaban di perangkat…");showFace(text);}
            public void onComplete(String text){history.add(pending);history.add(text);pending=null;job=null;input.setText("");setWorking(false);status.setText("Selesai. Riwayat hanya di memori.");render(null);
                if(showFace(text) && VoiceOutputPreferences.enabled(LocalChatActivity.this))scheduleAnswer(text);
            }
            public void onError(String message){pending=null;job=null;setWorking(false);VoiceController.finishOutput(LocalChatActivity.this);status.setText(message==null?"Chat lokal gagal.":message);render(null);}
        });
        if(job==null){pending=null;setWorking(false);VoiceController.finishOutput(this);status.setText("Chat lain masih berjalan atau input tidak valid.");render(null);}
    }
    void prepareFaceInput(){
        speechGeneration++;replies.cancel();VoiceController.endMouthSpeech();
        if(job!=null){job.cancel();job=null;pending=null;setWorking(false);render(null);}
        status.setText("Tulis pertanyaan di mulut, lalu tekan centang.");
    }
    boolean voiceChatRequested(){return voiceChatRequested;}
    void cancelVoiceChat(){voiceChatRequested=false;}
    void submitFromVoice(String text){voiceChatRequested=false;submit(text);}
    void submitFromFace(String text){submit(text);}
    private boolean showFace(String text){
        return VoiceController.showOutput(this,text,() -> {
            speechGeneration++;replies.cancel();
            if(job!=null)cancelJob("Jawaban dibatalkan.");
        });
    }
    private void scheduleAnswer(String text){
        final int session=++speechGeneration;
        speechHandler.postDelayed(() -> {
            if(session==speechGeneration && VoiceController.hasOutput(this) && VoiceOutputPreferences.enabled(this))speakAnswer(text,session);
        },650);
    }
    private void speakAnswer(String text,int session){
        replies.speak(text,() -> {},new VoiceReplies.Observer(){
            public void onStart(){if(session==speechGeneration)VoiceController.beginMouthSpeech(text);}
            public void onRange(int start,int end){if(session==speechGeneration)VoiceController.mouthSpeechRange(start,end);}
            public void onFinish(boolean failed){if(session==speechGeneration)VoiceController.endMouthSpeech();}
        });
    }
    private void cancelJob(String message){if(job!=null){job.cancel();job=null;}pending=null;setWorking(false);status.setText(message);render(null);VoiceController.finishOutput(this);}
    @Override protected void onPause(){speechGeneration++;if(replies!=null)replies.cancel();super.onPause();}
    @Override protected void onStop(){if(job!=null)cancelJob("Jawaban dibatalkan saat layar tidak terlihat.");super.onStop();}
    @Override protected void onDestroy(){speechHandler.removeCallbacksAndMessages(null);if(job!=null)job.cancel();if(replies!=null)replies.close();history.clear();pending=null;super.onDestroy();}
}
