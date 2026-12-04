package com.gt30pro.launcher;

/** Unsaved review buffer: partial recognition is never mistaken for a final result. */
final class VoiceReviewBuffer {
    static final int LIMIT=1500;
    private String confirmed="", partial="";
    private boolean overflow, approval;
    void clear() { confirmed=""; partial=""; overflow=false; approval=false; }
    void replaceManual(String value) {
        clear();String input=value==null?"":value;
        if(input.length()>LIMIT){overflow=true;confirmed=input.substring(0,LIMIT);}else confirmed=input;
    }
    void partial(String value) { partial=clean(value); }
    void finish(String value) {
        String segment=clean(value); partial="";
        if(segment.isEmpty()) return;
        String joined=confirmed.isEmpty()?segment:confirmed+" "+segment;
        if(joined.length()>LIMIT) { overflow=true; confirmed=joined.substring(0,LIMIT); }
        else confirmed=joined;
    }
    void discardPartial() { partial=""; }
    boolean hasPartial() { return !partial.isEmpty(); }
    void requestApproval() { approval=true; }
    String approvedText() { return approval && !overflow && partial.isEmpty() ? confirmed : null; }
    boolean overflowed() { return overflow; }
    String finalText() { return confirmed; }
    String display() {
        String value=confirmed.isEmpty()?partial:partial.isEmpty()?confirmed:confirmed+" "+partial;
        return value.length()>LIMIT ? value.substring(0,LIMIT)+"…" : value;
    }
    private static String clean(String value) { return value==null ? "" : value.trim(); }
}
