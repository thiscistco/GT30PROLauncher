package com.gt30pro.launcher;

public final class VoiceRequestedChangesTest {
    private static void ok(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args){
        ok(VoiceReviewViewport.height(800,24,500)==476,"visible keyboard top");
        ok(VoiceReviewViewport.height(470,24,494)==470,"already resized");
        ok(VoiceReviewViewport.height(800,24,0)==800,"invalid visible frame");
        android.util.DisplayMetrics metrics=new android.util.DisplayMetrics();
        metrics.density=2f;metrics.xdpi=160f;metrics.widthPixels=720;metrics.heightPixels=1280;
        for(int columns=GridGeometry.COLUMNS_MIN;columns<=GridGeometry.COLUMNS_MAX;columns++){
            GridGeometry.Placement placement=GridGeometry.place(720,1000,columns,GridGeometry.ROWS_DEFAULT,metrics);
            ok(placement.columns==columns,"columns honored");
            ok(placement.cellCount()==columns*GridGeometry.ROWS_DEFAULT,"cell count");
            ok(placement.plate>0,"plate fits");
            ok(placement.blockWidth<=720 || placement.plate==1,"block fits width");
        }
        ok(GridGeometry.clampColumns(1)==GridGeometry.COLUMNS_MIN && GridGeometry.clampColumns(99)==GridGeometry.COLUMNS_MAX,"column clamp");
        ok(GridGeometry.clampRows(1)==GridGeometry.ROWS_MIN && GridGeometry.clampRows(99)==GridGeometry.ROWS_MAX,"row clamp");
        ok(VoiceInputWave.strength(Float.NaN)==0 && VoiceInputWave.strength(-3)==0 && VoiceInputWave.strength(99)==1,"bounded RMS");
        for(int phase=0;phase<10;phase++)for(int i=0;i<=100;i++){
            float value=VoiceInputWave.displacement(i/100f,phase,.8f);
            ok(Math.abs(value)<=.801f,"bounded wave");
            if(i==0 || i==100)ok(Math.abs(value)<.0001f,"closed ends");
        }
        ok(VoiceFaceColors.inputText()==0xFFFFFFFF,"white input");
        ok(VoiceFaceColors.reply(false)==0xFF803C40 && VoiceFaceColors.reply(true)==0xFFA85E62,"red replies");
        ok(VoiceFaceColors.replyText(false)==0xFFE08084 && VoiceFaceColors.replyText(true)==0xFFF0A0A4,"readable replies on black");
        System.out.println("Keyboard visible viewport, shared configurable grid clamps, bounded RMS and text colors OK");
    }
}
