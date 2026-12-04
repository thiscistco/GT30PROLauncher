package com.gt30pro.launcher;

/** Bounded, pitch-controlled shape of the concentric mouth frames. */
final class VoiceInputWave {
    static float strength(float rms){
        if(Float.isNaN(rms) || Float.isInfinite(rms))return 0f;
        return Math.max(0f,Math.min(1f,(rms-1.5f)/8f));
    }
    static float displacement(float position,float phase,float strength){return displacement(position,phase,strength,.5f);}
    static float displacement(float position,float phase,float strength,float pitch){
        // Higher relative pitch yields more waves; envelope closes both ends.
        double envelope=Math.sin(Math.PI*Math.max(0f,Math.min(1f,position)));
        float cycles=1.25f+Math.max(0f,Math.min(1f,pitch))*1.5f;
        return (float)(Math.sin(position*Math.PI*2*cycles+phase)*envelope)*Math.max(0f,Math.min(1f,strength));
    }
    private VoiceInputWave(){}
}
