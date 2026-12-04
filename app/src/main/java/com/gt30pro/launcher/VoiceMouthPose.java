package com.gt30pro.launcher;
/** Stylized, approximate visemes, not phonetic alignment or audio analysis. */
final class VoiceMouthPose {
    final float width,height,aspect;
    private VoiceMouthPose(float w,float h){this(w,h,0f);}
    private VoiceMouthPose(float w,float h,float aspect){width=w;height=h;this.aspect=aspect;}
    static VoiceMouthPose rest(){return new VoiceMouthPose(.58f,.10f);}
    static VoiceMouthPose forCharacter(char value){
        switch(Character.toLowerCase(value)) {
            case 'a': return new VoiceMouthPose(.70f,.85f);
            // A circle in actual pixels, not equal fractions of differently-sized slots.
            case 'o': return new VoiceMouthPose(.34f,.80f,1f);
            case 'u': case 'q': return new VoiceMouthPose(.26f,.60f,.75f);
            case 'm': case 'b': case 'p': return rest();
            case 'w': case 'r': return new VoiceMouthPose(.34f,.64f,.90f);
            case 'e': case 'i': return new VoiceMouthPose(.78f,.32f);
            case 'f': case 'v': return new VoiceMouthPose(.68f,.20f);
            case 'l': case 'n': return new VoiceMouthPose(.68f,.52f);
            case 't': case 's': case 'd': case 'z': return new VoiceMouthPose(.70f,.28f);
            case 'c': case 'j': case 'x': return new VoiceMouthPose(.66f,.38f);
            case 'g': case 'k': case 'h': return new VoiceMouthPose(.62f,.56f);
            case 'y': return new VoiceMouthPose(.72f,.36f);
            case ' ': case '\n': case '\t': case '.': case ',': case '!': case '?': return rest();
            default: return new VoiceMouthPose(.68f,.30f);
        }
    }
    /** Down, sideways, further down, then close. Keeps the top fixed. */
    static VoiceMouthPose yawn(float progress){
        float p=Math.max(0f,Math.min(1f,progress));
        float[] times={0f,.25f,.55f,.80f,1f};
        float[] widths={.58f,.58f,.92f,.92f,.58f};
        float[] heights={.10f,.45f,.45f,.90f,.10f};
        int i=0;while(i<times.length-2 && p>times[i+1])i++;
        float t=(p-times[i])/(times[i+1]-times[i]);
        return new VoiceMouthPose(widths[i]+(widths[i+1]-widths[i])*t,heights[i]+(heights[i+1]-heights[i])*t);
    }
}
