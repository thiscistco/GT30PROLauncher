package com.gt30pro.launcher;

/** Keep the decorative head outside the text panel and inside its window. */
final class VoiceRobotLayout {
    final int left,top,width,height;
    final boolean below;
    private VoiceRobotLayout(int l,int t,int w,int h,boolean b) {left=l;top=t;width=w;height=h;below=b;}
    static VoiceRobotLayout calculate(int width,int height,int textLeft,int textTop,int textWidth,int textHeight,float density) {
        int gap=Math.max(0,Math.round(8*density));
        int targetWidth=Math.max(0,Math.min(Math.round(180*density),width));
        int targetHeight=Math.round(targetWidth*391f/480f);
        int above=Math.max(0,textTop-gap),belowSpace=Math.max(0,height-textTop-textHeight-gap);
        boolean below=above<targetHeight && belowSpace>above;
        int room=below?belowSpace:above;
        int rh=Math.min(targetHeight,room),rw=targetHeight==0?0:Math.min(targetWidth,Math.round(rh*480f/391f));
        int left=Math.max(0,Math.min(Math.max(0,width-rw),textLeft+(textWidth-rw)/2));
        int top=below?textTop+textHeight+gap:textTop-gap-rh;
        return new VoiceRobotLayout(left,Math.max(0,Math.min(height-rh,top)),rw,rh,below);
    }
}
