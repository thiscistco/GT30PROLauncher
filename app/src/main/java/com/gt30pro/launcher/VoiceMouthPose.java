package com.gt30pro.launcher;
/** Stylized, approximate visemes. Not a phonetic alignment or audio analysis. */
final class VoiceMouthPose {
    final float width,height;
    private VoiceMouthPose(float w,float h){width=w;height=h;}
    static VoiceMouthPose forCharacter(char value){
        switch(Character.toLowerCase(value)) {
            case 'a': return new VoiceMouthPose(.70f,.82f);
            case 'o': return new VoiceMouthPose(.34f,.82f);
            case 'u': case 'q': return new VoiceMouthPose(.26f,.68f);
            case 'e': case 'i': return new VoiceMouthPose(.74f,.48f);
            case 'm': case 'b': case 'p': return new VoiceMouthPose(.58f,.12f);
            case 'w': case 'r': return new VoiceMouthPose(.34f,.72f);
            case 'f': case 'v': return new VoiceMouthPose(.68f,.24f);
            case 'l': case 'n': return new VoiceMouthPose(.68f,.60f);
            case 't': case 's': return new VoiceMouthPose(.70f,.36f);
            default: return new VoiceMouthPose(.68f,.32f);
        }
    }
}
