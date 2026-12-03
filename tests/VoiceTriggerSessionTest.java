package com.gt30pro.launcher;

public class VoiceTriggerSessionTest {
    static void eq(Object a,Object b) {if(a==null?b!=null:!a.equals(b)) throw new AssertionError("expected="+a+" actual="+b);}
    static void result(VoiceTriggerSession.Result r,int kind,int mode,String text) {eq(kind,r.kind);eq(mode,r.mode);eq(text,r.text);}
    static void invalid(String a,String b,String c) {
        try {new VoiceTriggerSession(a,b,c,1000);throw new AssertionError("accepted invalid words");}
        catch(IllegalArgumentException expected) { }
    }
    public static void main(String[] args) {
        VoiceTriggerSession s=new VoiceTriggerSession("Yo", "ketik", "halo robot", 1000);
        result(s.acceptFinal("yo",0),0,0,""); // explicit arm required
        s.arm(); result(s.acceptFinal("yoga timer",10),0,0,"");
        result(s.acceptFinal("YO!",11),1,1,""); // wake word alone activates a mode
        result(s.acceptFinal("buka kalender",12),2,1,"buka kalender");
        s.finishMode(); result(s.acceptFinal("KeTIk: Halo Dunia",13),1,2,"Halo Dunia");
        result(s.acceptFinal("selesai",14),2,2,"selesai"); // not interpreted as command
        s.finishMode(); result(s.acceptFinal("HALO   ROBOT, apa kabar?",15),1,3,"apa kabar?");
        result(s.acceptFinal("pertanyaan berikutnya",1016),0,0,""); // expired, no action
        result(s.acceptFinal("yo buka timer",1017),1,1,"buka timer");
        result(s.acceptFinal("kata biasa",1016),0,0,""); // backwards clock resets
        result(s.acceptFinal("ketik tulisan",1100),1,2,"tulisan");
        s.disarm();result(s.acceptFinal("lebih banyak",1101),0,0,"");
        s.arm();result(s.acceptFinal("kata biasa",1102),0,0,"");
        invalid("yo","YO","robot"); invalid("halo robot","ketik","halo");
        invalid("","ketik","robot");invalid("yo!","ketik","robot");
        invalid("yo","ketik","aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa");
        VoiceTriggerReview review=new VoiceTriggerReview(new VoiceTriggerSession("yo","ketik","robot",1000));
        eq(VoiceTriggerSession.COMMAND,review.finish("yo",1));eq(VoiceTriggerSession.COMMAND,review.mode());eq("",review.approved());
        review.finish("buka kalender",2);eq("buka kalender",review.approved());
        review.finish("unrelated after timeout",1003);eq(VoiceTriggerSession.NONE,review.mode());eq("",review.approved());
        eq(VoiceTriggerSession.TYPING,review.finish("ketik rapat",1004));review.finish("kelas",1005);eq("rapat kelas",review.approved());
        StringBuilder longText=new StringBuilder();for(int i=0;i<1600;i++)longText.append('a');review.finish(longText.toString(),1006);eq(null,review.approved());review.close();eq(VoiceTriggerSession.NONE,review.mode());
        System.out.println("Trigger activation, separate content, cancellation, boundaries, expiry and review overflow OK");
    }
}
