package com.gt30pro.launcher;

/** Collects final results in the activated command mode; never performs an action. */
final class VoiceTriggerReview {
    private final VoiceTriggerSession session;
    private final StringBuilder content=new StringBuilder();
    private int activeMode=VoiceTriggerSession.NONE;
    private boolean overflow;
    VoiceTriggerReview(VoiceTriggerSession session) { this.session=session; session.arm(); }
    int finish(String speech,long now) {
        VoiceTriggerSession.Result result=session.acceptFinal(speech,now);
        if(result.kind==VoiceTriggerSession.IGNORED) { if(session.currentMode()==VoiceTriggerSession.NONE) clear(); return VoiceTriggerSession.NONE; }
        if(result.kind==VoiceTriggerSession.ACTIVATED) { clear();activeMode=result.mode; }
        if(!result.text.isEmpty()) {
            if(content.length()>0) content.append(' ');
            content.append(result.text);
            if(content.length()>VoiceReviewBuffer.LIMIT) { content.setLength(VoiceReviewBuffer.LIMIT);overflow=true; }
        }
        return result.kind==VoiceTriggerSession.ACTIVATED ? result.mode : VoiceTriggerSession.NONE;
    }
    int mode() { return activeMode; }
    String approved() { return overflow ? null : content.toString(); }
    void clear() { activeMode=VoiceTriggerSession.NONE;content.setLength(0);overflow=false; }
    void close() { session.disarm();clear(); }
}
