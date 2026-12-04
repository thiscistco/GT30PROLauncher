package com.gt30pro.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

/** Best effort recognition: Android and the selected speech provider may suspend it. */
public final class VoiceService extends Service {
    static final String ACTION_START="com.gt30pro.launcher.VOICE_START", ACTION_STOP="com.gt30pro.launcher.VOICE_STOP", ACTION_FINISH="com.gt30pro.launcher.VOICE_FINISH", ACTION_APPROVE="com.gt30pro.launcher.VOICE_APPROVE", ACTION_EDIT="com.gt30pro.launcher.VOICE_EDIT", ACTION_DISCARD_INPUT="com.gt30pro.launcher.VOICE_DISCARD_INPUT";
    static volatile int mode=VoiceCommands.OFF;
    private static final String CHANNEL="voice_listening", ALERTS="voice_alerts";
    private static final int ID=731, ALERT_ID=732, OPEN_ID=733;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private SpeechRecognizer recognizer;
    private int failures=0, generation=0;
    private Runnable watchdog;
    private final Runnable finishTimeout=this::reviewTimeout;
    private final VoiceReviewBuffer review=new VoiceReviewBuffer();
    private VoiceTriggerReview triggerReview;
    private boolean reviewPaused, reviewApproving, manualApproval;
    private String pendingOpenChat;
    private static final long AUTO_APPROVE_MS=5000;
    private final Runnable autoApprove=() -> {
        if(mode!=VoiceCommands.COMBINED || reviewApproving || VoiceController.manualEditing() || review.hasPartial() || review.finalText().trim().isEmpty())return;
        if(!VoiceController.reviewValid(this)){stopSelf();return;}
        onStartCommand(new Intent().setAction(ACTION_APPROVE),0,0);
    };
    private void scheduleAutoApproval(){
        handler.removeCallbacks(autoApprove);
        if(mode==VoiceCommands.COMBINED && !reviewApproving && !VoiceController.manualEditing() && !review.hasPartial() && !review.finalText().trim().isEmpty()){
            toastReview("Otomatis dalam 5 detik. Ucapkan setuju atau batal, atau tekan tombol.");handler.postDelayed(autoApprove,AUTO_APPROVE_MS);
        }
    }
    private static int approvalWord(String value){
        String s=value==null?"":value.trim().toLowerCase(new java.util.Locale("id","ID")).replaceAll("[.!?,]+$","").trim();
        return s.equals("setuju")?1:s.equals("batal")?-1:0;
    }
    private long lastRmsAt;
    private boolean listeningNow, finishing;
    private String pendingLocalChat;
    private final Runnable resetRms=VoiceController::resetWave;
    // Optional PCM comes from the existing recognizer, never a second microphone.
    private final ExecutorService pitchWorker=Executors.newSingleThreadExecutor();
    private final AtomicBoolean pitchBusy=new AtomicBoolean(),pitchGap=new AtomicBoolean();
    private final VoicePitchTracker pitchTracker=new VoicePitchTracker();
    private long pitchEpoch,trackerEpoch=-1,lastPitchAnalysis;private boolean pitchActive;
    private final Runnable resetPitchVisual=VoiceController::resetPitch;
    private void startPitch(){stopPitch();pitchActive=true;}
    private void stopPitch(){
        pitchActive=false;pitchEpoch++;handler.removeCallbacks(resetPitchVisual);VoiceController.resetPitch();
        try {pitchWorker.execute(() -> {pitchTracker.clear();trackerEpoch=-1;lastPitchAnalysis=0;});}catch(RejectedExecutionException ignored){}
    }
    private void capturePitch(byte[] source,int session){
        if(!pitchActive || source==null || source.length<2 || session!=generation || reviewPaused)return;
        if(!pitchBusy.compareAndSet(false,true)){pitchGap.set(true);return;}
        final long epoch=pitchEpoch,now=android.os.SystemClock.elapsedRealtime();
        int start=Math.max(0,source.length-8192);start-=start%2;
        byte[] pcm=Arrays.copyOfRange(source,start,source.length);boolean gap=pitchGap.getAndSet(false);
        try {pitchWorker.execute(() -> {
            try {
                if(epoch!=trackerEpoch){pitchTracker.clear();trackerEpoch=epoch;lastPitchAnalysis=0;}
                else if(gap)pitchTracker.discardAudio();
                boolean analyze=lastPitchAnalysis==0 || now-lastPitchAnalysis>=100;
                float pitch=pitchTracker.accept(pcm,analyze);
                if(!Float.isNaN(pitch)){
                    lastPitchAnalysis=now;
                    handler.post(() -> {
                        if(epoch!=pitchEpoch || session!=generation || !pitchActive || mode==VoiceCommands.OFF || reviewPaused)return;
                        if(pitch<0)VoiceController.resetPitch();else VoiceController.voicePitch(pitch);
                        handler.removeCallbacks(resetPitchVisual);handler.postDelayed(resetPitchVisual,450);
                    });
                }
            } finally {Arrays.fill(pcm,(byte)0);pitchBusy.set(false);}
        });}catch(RejectedExecutionException ignored){Arrays.fill(pcm,(byte)0);pitchBusy.set(false);}
    }
    private NotificationManager notifications;
    private VoiceReplies replies;

    @Override public void onCreate() {
        super.onCreate(); notifications=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        replies=new VoiceReplies(this,handler);
        notifications.createNotificationChannel(new NotificationChannel(CHANNEL,"Suara aktif",NotificationManager.IMPORTANCE_LOW));
        notifications.createNotificationChannel(new NotificationChannel(ALERTS,"Status dan perintah suara",NotificationManager.IMPORTANCE_DEFAULT));
    }
    private PendingIntent stopIntent() {
        return PendingIntent.getService(this,0,new Intent(this,VoiceService.class).setAction(ACTION_STOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    private PendingIntent homeIntent() {
        return PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    private Notification listening() {
        String name=mode==VoiceCommands.COMBINED ? (reviewPaused ? "Menunggu persetujuan · mikrofon berhenti" : "Perintah dan dikte · yo / ketik") : mode==VoiceCommands.COMMAND ? "Perintah · yo / kalender / set" : "Mengetik · ucapkan ketik";
        return new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.ic_voice_mic)
                .setContentTitle((mode==VoiceCommands.COMBINED && reviewPaused ? "Suara dijeda: " : "Mikrofon aktif: ") + name).setContentText("Ketuk untuk membuka launcher; hentikan bila selesai.")
                .setContentIntent(homeIntent()).setOngoing(true).setOnlyAlertOnce(true)
                .addAction(new Notification.Action.Builder(null,"Hentikan",stopIntent()).build()).build();
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId) {
        if (intent==null || ACTION_STOP.equals(intent.getAction())) { handler.removeCallbacks(autoApprove);pendingLocalChat=null;pendingOpenChat=null;stopPitch();VoiceController.userSpeaking(false);generation++;stopSelf(); return START_NOT_STICKY; }
        if(ACTION_EDIT.equals(intent.getAction()) || ACTION_DISCARD_INPUT.equals(intent.getAction())) {
            if(mode!=VoiceCommands.COMBINED || !VoiceController.reviewValid(this)){stopSelf();return START_NOT_STICKY;}
            reviewPaused=true;reviewApproving=false;manualApproval=false;handler.removeCallbacks(autoApprove);generation++;handler.removeCallbacksAndMessages(null);replies.cancel();
            // Manual approval supplies a fresh buffer; no earlier recognized command may survive cancellation.
            review.clear();if(triggerReview!=null){triggerReview.close();triggerReview=new VoiceTriggerReview(VoiceTriggerPreferences.session(this));}
            stopPitch();VoiceController.userSpeaking(false);VoiceController.endMouthSpeech();VoiceController.resetWave();listeningNow=false;
            if(recognizer!=null){try{recognizer.cancel();}catch(RuntimeException ignored){}try{recognizer.destroy();}catch(RuntimeException ignored){}recognizer=null;}
            notifications.notify(ID,listening());return START_NOT_STICKY;
        }
        if (ACTION_FINISH.equals(intent.getAction()) || ACTION_APPROVE.equals(intent.getAction())) {
            if(mode!=VoiceCommands.COMBINED) { stopSelf(); return START_NOT_STICKY; }
            if(ACTION_APPROVE.equals(intent.getAction())) {
                handler.removeCallbacks(autoApprove);
                if(reviewApproving) return START_NOT_STICKY;
                manualApproval=VoiceController.manualEditing();
                if(manualApproval) {
                    String edited=VoiceController.manualText(this);
                    if(edited==null){toastReview("Teks atau panel tidak lagi aktif. Coba lagi.");stopSelf();return START_NOT_STICKY;}
                    review.replaceManual(edited);
                    if(triggerReview!=null){triggerReview.close();triggerReview=new VoiceTriggerReview(VoiceTriggerPreferences.session(this));triggerReview.finish(edited,android.os.SystemClock.elapsedRealtime());}
                }
                reviewApproving=true; review.requestApproval();
                if(reviewPaused && listeningNow) return START_NOT_STICKY;
            } else if(reviewPaused) return START_NOT_STICKY;
            reviewPaused=true;stopPitch();VoiceController.userSpeaking(false); replies.cancel(); VoiceController.endMouthSpeech(); VoiceController.resetWave();
            notifications.notify(ID,listening());
            handler.removeCallbacksAndMessages(null);
            if (listeningNow && recognizer!=null) {
                try { recognizer.stopListening(); handler.postDelayed(finishTimeout,3000); }
                catch(RuntimeException ex) { reviewTimeout(); }
            } else if(reviewApproving) approveReview();else scheduleAutoApproval();
            return START_NOT_STICKY;
        }
        if (!ACTION_START.equals(intent.getAction())) { stopSelf(); return START_NOT_STICKY; }
        int requested=intent.getIntExtra("mode",VoiceCommands.OFF);
        if (requested!=VoiceCommands.COMMAND && requested!=VoiceCommands.TYPING && requested!=VoiceCommands.COMBINED) { stopSelf(); return START_NOT_STICKY; }
        // A queued foreground-service start must not turn on the microphone if
        // the review activity lost focus or the initiating hold was released.
        if(requested==VoiceCommands.COMBINED && !VoiceController.reviewValid(this)) { stopSelf(); return START_NOT_STICKY; }
        pendingLocalChat=null;pendingOpenChat=null;VoiceController.clearTranscript(); review.clear(); reviewPaused=false; reviewApproving=false; manualApproval=false; mode=requested; finishing=false;
        if(triggerReview!=null) triggerReview.close();
        triggerReview=requested==VoiceCommands.COMBINED && !VoiceController.localChatVoiceReview(this) && VoiceTriggerPreferences.get(this).getBoolean(VoiceTriggerPreferences.ENABLED,false)
                ? new VoiceTriggerReview(VoiceTriggerPreferences.session(this)) : null;
        try {
            if (Build.VERSION.SDK_INT>=29) startForeground(ID,listening(),ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
            else startForeground(ID,listening());
        } catch (RuntimeException e) { fail("Mikrofon tidak dapat dimulai. Buka launcher dan periksa izin."); return START_NOT_STICKY; }
        VoiceController.refreshButtons();
        failures=0;
        if(VoiceOutputPreferences.enabled(this)) {
            final int greetingSession=++generation;
            handler.postDelayed(() -> {
                if(greetingSession!=generation || mode!=requested || reviewPaused)return;
                final String greeting=requested==VoiceCommands.COMMAND?"Halo bos, siap menjalankan perintah":requested==VoiceCommands.TYPING || VoiceController.implicitTypingState(this,requested)>0?"Halo hos, siap mengetik":"Halo bos, ada siap mengobrol";
                replies.speak(greeting,() -> {
                    if(greetingSession==generation && mode==requested && !reviewPaused) {
                        if(requested==VoiceCommands.COMBINED?VoiceController.reviewValid(this):VoiceController.foregroundUnlocked(this))restartRecognizer();else stopSelf();
                    }
                },new VoiceReplies.Observer(){
                    public void onStart(){VoiceController.beginMouthSpeech(greeting);}
                    public void onRange(int start,int end){VoiceController.mouthSpeechRange(start,end);}
                    public void onFinish(boolean failed){VoiceController.endMouthSpeech();if(failed && greetingSession==generation && !reviewPaused)VoiceController.showGreeting();}
                });
                handler.postDelayed(() -> {
                    if(greetingSession!=generation || mode!=requested || reviewPaused || !replies.isBusy())return;
                    replies.cancel();if(requested==VoiceCommands.COMBINED?VoiceController.reviewValid(this):VoiceController.foregroundUnlocked(this)){VoiceController.showGreeting();restartRecognizer();}else stopSelf();
                },7000);
            },650);
        } else {if(requested==VoiceCommands.COMBINED)VoiceController.showGreeting();restartRecognizer();}
        return START_NOT_STICKY;
    }
    private void restartRecognizer() {
        if(mode==VoiceCommands.COMBINED && !VoiceController.reviewValid(this)){stopSelf();return;}
        replies.cancel(); handler.removeCallbacksAndMessages(null); VoiceController.resetWave(); stopPitch();VoiceController.userSpeaking(false); lastRmsAt=0; generation++;
        if(recognizer!=null) { recognizer.destroy(); recognizer=null; }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { fail("Pengenalan suara tidak tersedia di perangkat."); return; }
        try {
            recognizer=SpeechRecognizer.createSpeechRecognizer(this);
            final int session=generation;
            recognizer.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle b) { }
                public void onBeginningOfSpeech() { if(session==generation && mode!=VoiceCommands.OFF && !reviewPaused){handler.removeCallbacks(autoApprove);startPitch();VoiceController.userSpeaking(true);} }
                public void onRmsChanged(float rms) {
                    if (session!=generation || mode==VoiceCommands.OFF || reviewPaused) return;
                    long now=android.os.SystemClock.elapsedRealtime();
                    if (now-lastRmsAt<60) return;
                    lastRmsAt=now; VoiceController.voiceLevel(rms);
                    handler.removeCallbacks(resetRms); handler.postDelayed(resetRms,350);
                }
                public void onBufferReceived(byte[] b) { capturePitch(b,session); }
                public void onEndOfSpeech() { if(session==generation) { stopPitch();VoiceController.userSpeaking(false); handler.removeCallbacks(resetRms); VoiceController.resetWave(); } }
                public void onPartialResults(Bundle b) {
                    if(session!=generation || mode==VoiceCommands.OFF || finishing || b==null) return;
                    ArrayList<String> matches=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if(matches!=null && !matches.isEmpty()) {
                        VoiceController.noteVoiceInteraction();
                        if(mode==VoiceCommands.COMBINED) { handler.removeCallbacks(autoApprove);review.partial(matches.get(0)); showReviewTranscript(); }
                        else VoiceController.showTranscript(matches.get(0));
                    }
                }
                public void onEvent(int event, Bundle b) { }
                public void onError(int error) {
                    if (session!=generation || mode==VoiceCommands.OFF || replies.isBusy()) return;
                    stopPitch();VoiceController.userSpeaking(false);listeningNow=false; clearWatchdog(); handler.removeCallbacks(resetRms); VoiceController.resetWave();
                    if(mode==VoiceCommands.COMBINED) {
                        handler.removeCallbacks(finishTimeout);
                        if(reviewPaused) {
                            if(review.hasPartial()) { review.discardPartial(); showReviewTranscript();
                                toastReview("Hasil suara belum selesai dikenali. Coba lagi."); if(reviewApproving) { stopSelf(); return; } }
                            if(reviewApproving) approveReview(); else scheduleAutoApproval();
                            return;
                        }
                        review.discardPartial(); showReviewTranscript(); scheduleAutoApproval();
                    }
                    if(finishing) { stopSelf(); return; }
                    if (error==SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS || error==SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED || error==SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE || error==SpeechRecognizer.ERROR_CLIENT) {
                        fail("Pengenalan suara berhenti. Periksa izin, bahasa, dan layanan suara."); return;
                    }
                    // Silence is normal; repeated network, busy or audio errors eventually stop visibly.
                    if (error!=SpeechRecognizer.ERROR_NO_MATCH && error!=SpeechRecognizer.ERROR_SPEECH_TIMEOUT) failures++;
                    if(failures>=5) { fail("Pengenalan suara berhenti setelah beberapa kesalahan. Coba mulai lagi."); return; }
                    retry(session, error==SpeechRecognizer.ERROR_NO_MATCH || error==SpeechRecognizer.ERROR_SPEECH_TIMEOUT ? 1000 : Math.min(15000,1000L << failures));
                }
                public void onResults(Bundle result) {
                    if (session!=generation || mode==VoiceCommands.OFF || replies.isBusy()) return;
                    stopPitch();VoiceController.userSpeaking(false);listeningNow=false; clearWatchdog(); handler.removeCallbacks(resetRms); VoiceController.resetWave(); failures=0;
                    ArrayList<String> matches=result==null ? null : result.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if(matches!=null && !matches.isEmpty())VoiceController.noteVoiceInteraction();
                    if(mode==VoiceCommands.COMBINED) {
                        handler.removeCallbacks(finishTimeout);
                        if(matches!=null && !matches.isEmpty()) {
                            String finalSegment=matches.get(0);
                            int vote=approvalWord(finalSegment);if(vote>0 && review.finalText().trim().isEmpty())vote=0;
                            if(vote!=0){review.discardPartial();if(vote<0){handler.removeCallbacksAndMessages(null);pendingLocalChat=null;pendingOpenChat=null;review.clear();reviewPaused=true;generation++;stopSelf();}else if(reviewApproving)approveReview();else onStartCommand(new Intent().setAction(ACTION_APPROVE),0,0);return;}
                            review.finish(finalSegment);
                            if(triggerReview!=null && VoiceController.implicitTypingState(VoiceService.this,mode)==0) {
                                int activated=triggerReview.finish(finalSegment,android.os.SystemClock.elapsedRealtime());
                                if(activated==VoiceTriggerSession.COMMAND) toastReview("Mode perintah aktif. Ucapkan perintah, lalu setujui.");
                                else if(activated==VoiceTriggerSession.TYPING) toastReview("Mode dikte aktif. Ucapkan teks, lalu setujui.");
                                else if(activated==VoiceTriggerSession.CHAT) toastReview("Mode chat lokal aktif. Ucapkan pertanyaan, lalu setujui.");
                            }
                        }
                        else if(review.hasPartial()) { review.discardPartial(); showReviewTranscript();
                            if(reviewPaused) { toastReview("Hasil suara belum selesai dikenali. Coba lagi."); if(reviewApproving) { stopSelf(); return; } } }
                        showReviewTranscript();
                        if(reviewApproving) { approveReview(); return; }
                        if(reviewPaused) {scheduleAutoApproval();return;}
                        scheduleAutoApproval();retry(session,500); return;
                    }
                    if(matches!=null && !matches.isEmpty()) VoiceController.showTranscript(matches.get(0));
                    if(matches!=null && !matches.isEmpty() && handle(matches.get(0))) return;
                    if(finishing) { stopSelf(); return; }
                    if(mode!=VoiceCommands.OFF && !replies.isBusy()) retry(session,500);
                }
            });
            listen();
        } catch (RuntimeException e) { fail("Pengenalan suara tidak dapat dimulai."); }
    }
    /** Only dictation animates the mouth; commands remain unchanged. */
    private void showReviewTranscript() {
        String value=review.display();
        int focused=VoiceController.implicitTypingState(this,mode);
        boolean typing=VoiceController.localChatVoiceReview(this) || focused==1 || (focused==0 && (triggerReview!=null
            ? triggerReview.mode()==VoiceTriggerSession.TYPING
            : VoiceCommands.resolve(VoiceCommands.COMBINED,value)==VoiceCommands.TYPING));
        if(typing && !VoiceController.localChatVoiceReview(this)){
            String stripped=VoiceCommands.body(VoiceCommands.TYPING,value);
            if(stripped!=null)value=stripped;
            else if(triggerReview!=null && triggerReview.mode()==VoiceTriggerSession.TYPING && !review.hasPartial() && triggerReview.approved()!=null)value=triggerReview.approved();
        }
        VoiceController.showTranscript(value,typing);
    }
    private void toastReview(String message) {
        if(VoiceController.foregroundUnlocked(this)) android.widget.Toast.makeText(this,message,android.widget.Toast.LENGTH_LONG).show();
    }
    private void reviewTimeout() {
        stopPitch();VoiceController.userSpeaking(false);listeningNow=false; generation++;
        if(recognizer!=null) { try { recognizer.cancel(); } catch(RuntimeException ignored) {} }
        if(reviewApproving) { toastReview("Hasil akhir suara belum tersedia. Coba lagi."); stopSelf(); }
        else { review.discardPartial(); showReviewTranscript(); toastReview("Hasil suara belum selesai dikenali. Coba lagi."); scheduleAutoApproval(); }
    }
    private void approveReview() {
        if(!reviewApproving) return;
        if(!VoiceController.reviewValid(this)) { stopSelf(); return; }
        if(review.overflowed()) { toastReview("Ucapan terlalu panjang. Coba bagi menjadi beberapa bagian."); stopSelf(); return; }
        String phrase=review.approvedText();
        if(phrase==null) { toastReview("Hasil akhir suara belum tersedia. Coba lagi."); stopSelf(); return; }
        if(phrase.isEmpty()) { toastReview("Belum ada ucapan yang dikenali."); stopSelf(); return; }
        if(VoiceController.localChatVoiceReview(this)) {
            if(phrase.length()>1200)toastReview("Pertanyaan terlalu panjang (maksimum 1200 karakter).");
            else pendingLocalChat=phrase;
            stopSelf();return;
        }
        if(VoiceController.implicitTypingState(this,mode)<0) { toastReview("Kolom teks tidak lagi aktif. Coba lagi."); stopSelf(); return; }
        if(VoiceController.implicitTypingState(this,mode)==0 && triggerReview!=null) {
            int selected=triggerReview.mode(); String content=triggerReview.approved();
            if(selected==VoiceTriggerSession.CHAT) {
                if(content==null || content.trim().isEmpty())toastReview("Ucapkan pertanyaan, lalu setujui.");
                else if(content.length()>1200)toastReview("Pertanyaan terlalu panjang (maksimum 1200 karakter).");else pendingOpenChat=content;
                stopSelf();return;
            }
            if(selected==VoiceTriggerSession.NONE) { openDefaultChat(phrase);return; }
            if(content==null || content.isEmpty()) { toastReview("Ucapkan isi setelah kata pemicu, lalu setujui.");stopSelf();return; }
            // Reuse the existing allowlisted command/dictation paths after approval.
            phrase=(selected==VoiceTriggerSession.COMMAND?"yo ":"ketik ")+content;
        }
        if(VoiceController.implicitTypingState(this,mode)==0 && VoiceCommands.resolve(VoiceCommands.COMBINED,phrase)==VoiceCommands.OFF) { openDefaultChat(phrase);return; }
        finishing=true;
        if(handle(phrase)) return;
        stopSelf();
    }
    private void openDefaultChat(String phrase){
        if(phrase.length()>1200)toastReview("Pertanyaan terlalu panjang (maksimum 1200 karakter).");
        else pendingOpenChat=phrase;
        stopSelf();
    }
    private void clearWatchdog() { if(watchdog!=null) { handler.removeCallbacks(watchdog); watchdog=null; } }
    private void listen() {
        if(recognizer==null || mode==VoiceCommands.OFF || replies.isBusy() || (mode==VoiceCommands.COMBINED && reviewPaused)) return;
        Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE,"id-ID")
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true)
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1);
        try {
            recognizer.startListening(i); listeningNow=true;
            clearWatchdog();
            final int session=generation;
            watchdog=() -> {
                if(session!=generation || mode==VoiceCommands.OFF) return;
                if(++failures>=5) { fail("Layanan suara tidak merespons. Coba mulai lagi."); return; }
                handler.postDelayed(() -> { if(session==generation && mode!=VoiceCommands.OFF) restartRecognizer(); },Math.min(15000,1000L << failures));
            };
            handler.postDelayed(watchdog,45000);
        } catch (RuntimeException e) { fail("Pengenalan suara tidak dapat dimulai."); }
    }
    private void retry(int session,long delay) { handler.postDelayed(() -> { if(session==generation) listen(); },delay); }
    /** Returns true when a spoken reply owns the next recognizer restart. */
    private boolean handle(String spoken) {
        int implicit=VoiceController.implicitTypingState(this,mode);
        if(implicit!=0) { if(implicit>0) {String content=manualApproval?null:VoiceCommands.body(VoiceCommands.TYPING,spoken);VoiceController.deliverLiteral(this,mode,content==null?spoken:content);} return false; }
        int spokenMode=VoiceCommands.resolve(mode,spoken);
        String body=VoiceCommands.body(spokenMode,spoken);
        if(body==null) return false;
        String action=spokenMode==VoiceCommands.COMMAND ? VoiceCommands.command(body) : "";
        if(spokenMode==VoiceCommands.COMMAND && "stop".equals(action)) { stopSelf(); return false; }
        if("calendar_week".equals(action)) {
            if (!VoiceController.foregroundUnlocked(this)) {
                Intent target=VoiceController.destination(this,"calendar");
                PendingIntent open=PendingIntent.getActivity(this,1,target,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
                notifications.notify(OPEN_ID,new Notification.Builder(this,ALERTS).setSmallIcon(R.drawable.ic_voice_mic)
                        .setContentTitle("Buka kalender untuk jawaban suara")
                        .setContentText("Buka launcher saat perangkat tidak terkunci, lalu tanyakan lagi.")
                        .setContentIntent(open).setAutoCancel(true).build());
                return false;
            }
            try {
                String json=getSharedPreferences("launcher_calendar",MODE_PRIVATE).getString("events_v1","[]");
                String answer=CalendarVoiceSummary.summarize(new org.json.JSONArray(json),java.time.LocalDate.now());
                final int session=generation;
                speakReply(answer,() -> { if(session==generation && mode!=VoiceCommands.OFF) { if(finishing) stopSelf(); else retry(session,500); } });
            } catch(Exception e) {
                final int session=generation;
                speakReply("Data kalender tidak dapat dibaca. Silakan buka kalender dan periksa data.",
                        () -> { if(session==generation && mode!=VoiceCommands.OFF) { if(finishing) stopSelf(); else retry(session,500); } });
            }
            return true;
        }
        if(VoiceController.deliver(spokenMode,spoken)) return false;
        if(spokenMode==VoiceCommands.COMMAND) {
            Intent target=VoiceController.destination(this,VoiceCommands.command(body));
            if(target!=null) {
                PendingIntent open=PendingIntent.getActivity(this,1,target,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
                notifications.notify(OPEN_ID,new Notification.Builder(this,ALERTS).setSmallIcon(R.drawable.ic_voice_mic)
                        .setContentTitle("Perintah suara siap dibuka").setContentText("Ketuk untuk membuka halaman yang diminta.")
                        .setContentIntent(open).setAutoCancel(true).build());
            }
        }
        return false;
    }
    private void speakReply(String answer,Runnable finished) {
        VoiceController.endManualEditing();VoiceController.showReplyTranscript(answer);
        boolean separate=mode!=VoiceCommands.COMBINED && VoiceController.showCommandOutput(answer,() -> {
            generation++;handler.removeCallbacksAndMessages(null);replies.cancel();stopSelf();
        });
        Runnable completed=() -> {if(separate)VoiceController.clearCommandOutput();if(!VoiceController.foregroundUnlocked(this)){stopSelf();return;}finished.run();};
        if(!VoiceOutputPreferences.enabled(this)){handler.postDelayed(completed,2500);return;}
        final int speechSession=generation;
        Runnable startSpeech=() -> {
            if(speechSession!=generation || mode==VoiceCommands.OFF)return;
            if(!VoiceController.foregroundUnlocked(this)){stopSelf();return;}
            replies.speak(answer,completed,new VoiceReplies.Observer(){
                public void onStart(){VoiceController.beginMouthSpeech(answer);}
                public void onRange(int start,int end){VoiceController.mouthSpeechRange(start,end);}
                public void onFinish(boolean failed){VoiceController.endMouthSpeech();}
            });
        };
        if(separate)handler.postDelayed(startSpeech,650);else startSpeech.run();
    }
    private void fail(String message) {
        notifications.notify(ALERT_ID,new Notification.Builder(this,ALERTS).setSmallIcon(R.drawable.ic_voice_mic)
                .setContentTitle("Suara berhenti").setContentText(message).setContentIntent(homeIntent()).setAutoCancel(true).build());
        stopSelf();
    }
    @Override public void onDestroy() {
        stopPitch();VoiceController.userSpeaking(false);VoiceController.endMouthSpeech();VoiceController.clearGreeting();VoiceController.clearCommandOutput();
        if(triggerReview!=null) { triggerReview.close();triggerReview=null; }
        boolean showFinal=finishing && mode!=VoiceCommands.COMBINED; review.clear(); reviewPaused=false; reviewApproving=false; mode=VoiceCommands.OFF; listeningNow=false; finishing=false;
        if(showFinal) VoiceController.showFinalTranscript(); else VoiceController.clearTranscript();
        VoiceController.resetWave(); VoiceController.refreshButtons(); generation++; replies.close(); handler.removeCallbacksAndMessages(null);
        if(recognizer!=null) { recognizer.destroy(); recognizer=null; }
        notifications.cancel(OPEN_ID);
        String chat=pendingLocalChat;pendingLocalChat=null;VoiceController.finishLocalChatVoice(this,chat);
        String open=pendingOpenChat;pendingOpenChat=null;if(open!=null && VoiceController.reviewValid(this) && !VoiceController.openLocalChat(this,open))toastReview("Chat lokal tidak dapat dibuka.");
        pitchWorker.shutdown();super.onDestroy();
    }
    @Override public IBinder onBind(Intent i) { return null; }
}
