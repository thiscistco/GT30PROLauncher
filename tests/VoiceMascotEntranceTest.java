package com.gt30pro.launcher;
public class VoiceMascotEntranceTest {
    public static void main(String[] args) {
        for(float h:new float[]{1f,30f,146f,450f})for(float d:new float[]{.75f,1f,3f}) {
            float start=VoiceMascotEntrance.offset(0,h,d,false),middle=VoiceMascotEntrance.offset(.25f,h,d,false);
            float bounce=VoiceMascotEntrance.offset(.72f,h,d,false),end=VoiceMascotEntrance.offset(1,h,d,false);
            if(Math.abs(start-h)>.001 || middle<=0 || middle>=start || bounce>=0 || Math.abs(bounce)>6*d+.001 || Math.abs(end)>.001)throw new AssertionError("entrance shape");
            for(int i=0;i<=100;i++) {
                float above=VoiceMascotEntrance.offset(i/100f,h,d,false),below=VoiceMascotEntrance.offset(i/100f,h,d,true);
                if(Math.abs(above+below)>.001 || above>h+.001 || above < -6*d-.001)throw new AssertionError("mirrored bounds");
            }
        }
        System.out.println("Mascot enters vertically, overshoots gently and mirrors at top edge");
    }
}
