package com.gt30pro.launcher;

/** The painted mouth and its hit geometry share the compact eye-frame slot. */
public final class VoiceMouthPlacementTest {
    private static void ok(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    public static void main(String[] args){
        for(float density:new float[]{.75f,1f,2f,3f})for(float viewport:new float[]{240,320,400,720})
        for(float scale:new float[]{.01f,.25f,.75f,1f}){
            VoiceReviewFaceGeometry slot=VoiceReviewFaceGeometry.calculate(50*density,200*density,100*density,70*density,14*density,4*density,3*density);
            VoiceMouthGroupGeometry group=VoiceMouthGroupGeometry.calculate(slot,viewport,true,.68f,.32f);
            float bottom=350*density;VoiceMouthPlacement p=new VoiceMouthPlacement(group,bottom,scale);
            ok(p.left>=slot.left && p.left+p.width<=slot.left+slot.width+.001f,"horizontal slot bounds");
            ok(Math.abs(p.top-(bottom+(group.top-bottom)*scale))<.001f,"translated top");
            ok(Math.abs(p.width-group.width)<.001f && Math.abs(p.height-group.height*scale)<.001f,"scale");
            if(p.innerWidth()>0 && p.innerHeight()>0){
                ok(p.innerLeft()>=p.left+p.insetX && p.innerRight()<=p.left+p.width-p.insetX,"horizontal clipping");
                ok(p.innerTop()>=p.top+p.insetY && p.innerBottom()<=p.top+p.height-p.insetY,"vertical clipping");
            }
        }
        ok(VoiceFaceColors.input(false)==0xFF355D40 && VoiceFaceColors.input(true)==0xFF64956D,"green eye colors");
        ok(VoiceFaceColors.reply(false)==0xFF803C40 && VoiceFaceColors.reply(true)==0xFFA85E62,"red eye colors");
        ok(VoiceFaceColors.replyText(false)==0xFFE08084 && VoiceFaceColors.replyText(true)==0xFFF0A0A4,"readable red answers on black");
        System.out.println("Compact mouth placement and inward rounding stay within the eye frame under transforms; eye and text colors OK");
    }
}
