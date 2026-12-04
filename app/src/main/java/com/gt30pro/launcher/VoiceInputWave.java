package com.gt30pro.launcher;

/** RecognitionListener supplies RMS loudness, not pitch or audio samples. */
final class VoiceInputWave {
    static float strength(float rms){
        if(Float.isNaN(rms) || Float.isInfinite(rms))return 0f;
        return Math.max(0f,Math.min(1f,(rms-1.5f)/8f));
    }
    static float displacement(float position,float phase,float strength){
        // Envelope closes at both ends, preserving shared outer/inner frame bounds.
        double envelope=Math.sin(Math.PI*Math.max(0f,Math.min(1f,position)));
        return (float)(Math.sin(position*Math.PI*4+phase)*envelope)*Math.max(0f,Math.min(1f,strength));
    }
    private VoiceInputWave(){}
}
