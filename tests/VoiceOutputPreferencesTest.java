package com.gt30pro.launcher;
import android.content.Context;
public class VoiceOutputPreferencesTest {
    public static void main(String[] args){
        Context c=new Context();if(!VoiceOutputPreferences.enabled(c))throw new AssertionError("default must be on");
        VoiceOutputPreferences.set(c,false);if(VoiceOutputPreferences.enabled(c))throw new AssertionError("off must persist");
        VoiceOutputPreferences.set(c,true);if(!VoiceOutputPreferences.enabled(c))throw new AssertionError("on must persist");
        System.out.println("Voice output default, off and on preference OK");
    }
}
