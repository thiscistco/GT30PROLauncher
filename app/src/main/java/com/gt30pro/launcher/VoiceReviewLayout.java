package com.gt30pro.launcher;

/** Placement for a three-button review panel snapped to any screen edge. */
final class VoiceReviewLayout {
    final int panelLeft,panelTop,textLeft,textWidth,textTop,textHeight;
    final boolean down,textOnRight;
    private VoiceReviewLayout(int pl,int pt,int tl,int tw,int tt,int th,boolean d,boolean right) {
        panelLeft=pl;panelTop=pt;textLeft=tl;textWidth=tw;textTop=tt;textHeight=th;down=d;textOnRight=right;
    }
    static VoiceReviewLayout calculate(int width,int height,int x,int y,int size,int panelWidth,int panelHeight,int textHeight,int gap,int minText) {
        int pl=Math.max(0,Math.min(width-panelWidth,x+(size-panelWidth)/2));
        // Keep the cancel control at the original voice location, expanding
        // inward when there is not enough space above it.
        boolean down=y<panelHeight-size && height-y>=panelHeight;
        int panelPad=Math.max(0,(panelWidth-size)/2);
        int pt=Math.max(0,Math.min(Math.max(0,height-panelHeight),down?y-panelPad:y+size-panelHeight+panelPad));
        int tl,tr;
        boolean textOnRight=x+size/2<width/2;
        // Use the same extension as the panel's nearest vertical edge, and
        // reduce both when a screen edge leaves insufficient room.
        int outer=Math.max(0,Math.min(gap,Math.min(textOnRight?pl:width-pl-panelWidth,down?height-pt-panelHeight:pt)));
        if(textOnRight) {
            tl=pl-outer;
            tr=Math.max(tl,Math.min(width,Math.max(Math.max(width-(x+size),tl+minText),pl+panelWidth)));
        } else {
            tr=pl+panelWidth+outer;
            tl=Math.max(0,Math.min(Math.min(width-(x+size),tr-minText),pl));
            tl=Math.max(0,Math.min(tl,tr));
        }
        int tt=Math.max(0,pt-outer),tb=Math.min(height,pt+panelHeight+outer);
        return new VoiceReviewLayout(pl,pt,tl,Math.max(0,tr-tl),tt,Math.max(0,tb-tt),down,textOnRight);
    }
}
