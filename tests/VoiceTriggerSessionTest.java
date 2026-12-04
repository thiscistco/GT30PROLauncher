package com.gt30pro.launcher;

public class VoiceTriggerSessionTest {
    static void eq(Object a,Object b) {if(a==null?b!=null:!a.equals(b)) throw new AssertionError("expected="+a+" actual="+b);}
    static void result(VoiceTriggerSession.Result r,int kind,int mode,String text) {eq(kind,r.kind);eq(mode,r.mode);eq(text,r.text);}
    static void invalid(String word) {
        try {new VoiceTriggerSession(word,1000);throw new AssertionError("accepted invalid words");}
        catch(IllegalArgumentException expected) { }
    }
    public static void main(String[] args) {
        VoiceTriggerSession s=new VoiceTriggerSession("Yo", 1000);
        result(s.acceptFinal("yo",0),0,0,""); // explicit arm required
        s.arm(); result(s.acceptFinal("yoga timer",10),0,0,"");
        result(s.acceptFinal("YO!",11),1,1,""); // wake word alone activates a mode
        result(s.acceptFinal("buka kalender",12),2,1,"buka kalender");
        s.finishMode(); result(s.acceptFinal("yo buka timer",13),1,1,"buka timer");
        result(s.acceptFinal("kata biasa",1014),0,0,""); // expired, no action
        result(s.acceptFinal("yo buka kalender",1015),1,1,"buka kalender");
        result(s.acceptFinal("kata biasa",1014),0,0,""); // backwards clock resets
        s.disarm();result(s.acceptFinal("lebih banyak",1101),0,0,"");
        s.arm();result(s.acceptFinal("kata biasa",1102),0,0,"");
        invalid(""); invalid("yo!"); invalid("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa");
        VoiceTriggerReview review=new VoiceTriggerReview(new VoiceTriggerSession("yo",1000));
        eq(VoiceTriggerSession.COMMAND,review.finish("yo",1));eq(VoiceTriggerSession.COMMAND,review.mode());eq("",review.approved());
        review.finish("buka kalender",2);eq("buka kalender",review.approved());
        review.finish("unrelated after timeout",1003);eq(VoiceTriggerSession.NONE,review.mode());eq("",review.approved());
        StringBuilder longText=new StringBuilder();for(int i=0;i<1600;i++)longText.append('a');review.finish("yo",1005);review.finish(longText.toString(),1006);eq(null,review.approved());review.close();eq(VoiceTriggerSession.NONE,review.mode());
        System.out.println("Command trigger activation, separate content, cancellation, boundaries, expiry and review overflow OK");
    }
}
