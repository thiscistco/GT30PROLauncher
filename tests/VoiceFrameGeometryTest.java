package com.gt30pro.launcher;
public final class VoiceFrameGeometryTest {
    public static void main(String[] args) {
        for(float density:new float[]{1f,1.5f,2f,2.625f,3f}) for(int dp:new int[]{240,320,360,405,540}) {
            int width=Math.round(dp*density), size=Math.round(76*density);
            float inset=ClockShadowGeometry.inset(density,size,size);
            int diameter=VoiceFrameGeometry.frameDiameter(width,size,inset);
            float expected=2.5f*width/70.66972f;
            if(Math.abs((diameter-(size-2*inset))-expected)>1f)throw new AssertionError("diameter");
            for(int buttonStart:new int[]{0,1,17,101}) {
                float start=VoiceFrameGeometry.start(buttonStart,size,diameter);
                if(Math.abs(start+diameter/2f-(buttonStart+size/2f))>.001f)throw new AssertionError("center");
                int integer=(int)Math.floor(start); float translation=start-integer;
                if(Math.abs(integer+translation+diameter/2f-(buttonStart+size/2f))>.001f)throw new AssertionError("half pixel");
            }
        }
        if(VoiceFrameGeometry.extraDiameter(-2)!=0) throw new AssertionError("negative width");
        System.out.println("Voice frame: model diameter, visible native plate and concentric half-pixel positioning OK");
    }
}
