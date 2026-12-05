package com.gt30pro.launcher;

public final class VoiceRequestedChangesTest {
    private static void ok(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args){
        ok(VoiceReviewViewport.height(800,24,500)==476,"visible keyboard top");
        ok(VoiceReviewViewport.height(470,24,494)==470,"already resized");
        ok(VoiceReviewViewport.height(800,24,0)==800,"invalid visible frame");
        for(int width=1;width<=1600;width++){
            int cols=DrawerGridGeometry.columns(width,56,6);
            ok(cols>=1 && cols<=5,"bounded grid");
            if(width>=56)ok(cols*56+(cols-1)*6<=width,"icons fit");
        }
        ok(DrawerGridGeometry.columns(800,56,6)==5,"max five");
        ok(DrawerGridGeometry.columns(180,56,6)==3,"narrow fallback");
        for(int height=1;height<=1000;height++){
            int rows=DrawerGridGeometry.rows(height,56,6);
            ok(rows>=1 && rows<=7,"rows bounded to seven");
            if(height>=56)ok(rows*56+(rows-1)*6<=height,"rows fit");
        }
        ok(DrawerGridGeometry.rows(1000,56,6)==7,"seven row cap");
        ok(VoiceInputWave.strength(Float.NaN)==0 && VoiceInputWave.strength(-3)==0 && VoiceInputWave.strength(99)==1,"bounded RMS");
        for(int phase=0;phase<10;phase++)for(int i=0;i<=100;i++){
            float value=VoiceInputWave.displacement(i/100f,phase,.8f);
            ok(Math.abs(value)<=.801f,"bounded wave");
            if(i==0 || i==100)ok(Math.abs(value)<.0001f,"closed ends");
        }
        ok(VoiceFaceColors.inputText()==0xFFFFFFFF,"white input");
        ok(VoiceFaceColors.reply(false)==0xFF803C40 && VoiceFaceColors.reply(true)==0xFFA85E62,"red replies");
        ok(VoiceFaceColors.replyText(false)==0xFFE08084 && VoiceFaceColors.replyText(true)==0xFFF0A0A4,"readable replies on black");
        System.out.println("Keyboard visible viewport, adaptive five-column/seven-row grid, bounded RMS and text colors OK");
    }
}
