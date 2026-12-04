package com.gt30pro.launcher;

/** The editor uses the very same transformed frame as the painter. */
public final class VoiceMouthPlacementTest {
    private static void ok(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    public static void main(String[] args){
        for(float density:new float[]{.75f,1f,2f,3f})for(float viewport:new float[]{240,320,400,720})
        for(float progress:new float[]{0,.1f,.5f,1f})for(float scale:new float[]{.01f,.25f,.75f,1f}){
            VoiceReviewFaceGeometry base=VoiceReviewFaceGeometry.calculate(50*density,200*density,100*density,70*density,14*density,4*density,3*density);
            VoiceReviewFaceGeometry slot=VoiceReviewFaceGeometry.expandInput(base,214*density,350*density,28*density,progress);
            VoiceMouthGroupGeometry group=VoiceMouthGroupGeometry.calculate(slot,viewport*density,true,.68f,.32f);
            float bottom=350*density;VoiceMouthPlacement p=new VoiceMouthPlacement(group,bottom,scale);
            ok(Math.abs(p.top-(bottom+(group.top-bottom)*scale))<.001f,"translated top");
            ok(Math.abs(p.width-group.width)<.001f && Math.abs(p.height-group.height*scale)<.001f,"scale");
            if(p.innerWidth()>0 && p.innerHeight()>0){
                ok(p.innerLeft()>=p.left+p.insetX && p.innerRight()<=p.left+p.width-p.insetX,"horizontal clipping");
                ok(p.innerTop()>=p.top+p.insetY && p.innerBottom()<=p.top+p.height-p.insetY,"vertical clipping");
            }
        }
        ok(VoiceFaceColors.input(false)==0xFF355D40 && VoiceFaceColors.input(true)==0xFF64956D,"green eye colors");
        ok(VoiceFaceColors.reply(false)==0xFF803C40 && VoiceFaceColors.reply(true)==0xFFA85E62,"red eye colors");
        System.out.println("Shared mouth/editor geometry and inward rounding stay within frame under resize and transforms; eye colors OK");
    }
}
