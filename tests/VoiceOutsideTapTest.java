package com.gt30pro.launcher;
public final class VoiceOutsideTapTest {
    static void check(boolean value,boolean expected){if(value!=expected)throw new AssertionError("outside tap");}
    public static void main(String[] args){
        VoiceOutsideTap t=new VoiceOutsideTap();t.begin(1,2,9,5);check(t.finish(4,6,9,true,false),true);check(t.captured(),false);
        t.begin(1,2,9,5);t.observe(20,2,false);check(t.finish(1,2,9,true,false),false);
        t.begin(1,2,9,5);t.observe(1,2,true);check(t.finish(1,2,9,true,false),false);
        t.begin(1,2,9,5);check(t.finish(1,2,8,true,false),false);
        t.begin(1,2,9,5);check(t.finish(1,2,9,false,false),false);
        t.begin(1,2,9,5);check(t.finish(1,2,9,true,true),false);
        t.begin(1,2,9,5);t.clear();check(t.finish(1,2,9,true,false),false);
        System.out.println("Outside cancellation tap, movement, multi-touch and stale session OK");
    }
}
