package com.gt30pro.launcher;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure state machine for button-initiated command routing; it does not access a microphone
 * or execute an action. The caller must provide final recognition results only,
 * use a monotonic clock and enforce consent, focus, approval and service lifecycle.
 */
final class VoiceTriggerSession {
    static final int NONE=0, COMMAND=1;
    static final int IGNORED=0, ACTIVATED=1, CONTENT=2;
    static final class Result {
        final int kind, mode;
        final String text;
        Result(int kind,int mode,String text) { this.kind=kind; this.mode=mode; this.text=text; }
    }
    private static final Result IGNORE=new Result(IGNORED,NONE,"");
    private final Pattern trigger;
    private final long timeoutMillis;
    private boolean armed;
    private int mode=NONE;
    private long lastActivity;

    VoiceTriggerSession(String command, long timeoutMillis) {
        if(timeoutMillis<=0) throw new IllegalArgumentException("Timeout harus positif");
        trigger=pattern(clean(command));
        this.timeoutMillis=timeoutMillis;
    }
    private static String clean(String value) {
        if(value==null) throw new IllegalArgumentException("Kata pemicu wajib diisi");
        String s=value.trim().replaceAll("\\s+"," ");
        if(s.isEmpty() || s.length()>48) throw new IllegalArgumentException("Kata pemicu harus 1–48 karakter");
        for(int i=0;i<s.length();) {
            int c=s.codePointAt(i); i+=Character.charCount(c);
            if(c!=' ' && !Character.isLetterOrDigit(c)) throw new IllegalArgumentException("Gunakan huruf, angka, dan spasi");
        }
        return s.toLowerCase(new Locale("id","ID"));
    }
    private static Pattern pattern(String word) {
        String[] parts=word.split(" "); StringBuilder regex=new StringBuilder("^\\s*");
        for(int i=0;i<parts.length;i++) { if(i>0) regex.append("\\s+"); regex.append(Pattern.quote(parts[i])); }
        // Only a whole phrase can activate; e.g. 'yo' never matches 'yoga'.
        regex.append("(?=$|[\\s,:.!?])(?:[\\s,:.!?]+|$)");
        return Pattern.compile(regex.toString(),Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE);
    }
    /** Caller explicitly starts listening; this alone never starts a microphone. */
    void arm() { armed=true; mode=NONE; lastActivity=0; }
    void disarm() { armed=false; mode=NONE; lastActivity=0; }
    /** Return to waiting for a trigger after a command has completed or been cancelled. */
    void finishMode() { mode=NONE; lastActivity=0; }
    int currentMode() { return mode; }
    Result acceptFinal(String speech,long nowMillis) {
        if(!armed || speech==null || speech.trim().isEmpty()) return IGNORE;
        if(mode!=NONE && (nowMillis<lastActivity || nowMillis-lastActivity>timeoutMillis)) finishMode();
        if(mode!=NONE) {
            lastActivity=nowMillis;
            return new Result(CONTENT,mode,speech.trim());
        }
        Matcher match=trigger.matcher(speech);
        if(match.find()) {
            mode=COMMAND; lastActivity=nowMillis;
            return new Result(ACTIVATED,mode,speech.substring(match.end()).trim());
        }
        return IGNORE;
    }
}
