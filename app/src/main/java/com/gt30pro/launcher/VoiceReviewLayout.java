package com.gt30pro.launcher;

/** Horizontal controls and a fixed text field kept inside the available window. */
final class VoiceReviewLayout {
    final int panelLeft,panelTop,textLeft,textWidth,textTop,textHeight;
    final boolean down;
    private VoiceReviewLayout(int pl,int pt,int tl,int tw,int tt,int th,boolean d) {
        panelLeft=pl;panelTop=pt;textLeft=tl;textWidth=tw;textTop=tt;textHeight=th;down=d;
    }
    static VoiceReviewLayout calculate(int width,int height,int x,int y,int anchorSize,int panelWidth,int panelHeight,int controlSize,int pad,int contentHeight,int gap,int minText) {
        // The approval button stays on the anchor when there is room to the left.
        // At the left edge the whole row is clamped inside the window.
        int pl=Math.max(0,Math.min(Math.max(0,width-panelWidth),Math.round(x+anchorSize/2f-(panelWidth-pad-controlSize/2f))));
        int pt=Math.max(0,Math.min(Math.max(0,height-panelHeight),Math.round(y+anchorSize/2f-(pad+controlSize/2f))));
        int outer=Math.max(0,Math.min(gap,Math.min(pl,Math.max(0,width-pl-panelWidth))));
        int desiredWidth=Math.min(width,Math.max(panelWidth+2*outer,Math.max(0,minText)));
        int tl=Math.max(0,Math.min(Math.max(0,width-desiredWidth),pl+(panelWidth-desiredWidth)/2));
        int above=pt,below=Math.max(0,height-pt-panelHeight);
        boolean down=above<contentHeight+outer && below>above;
        int available=down?below:above;
        int content=Math.min(Math.max(0,contentHeight),Math.max(0,available-outer));
        int tt=down?Math.max(0,pt-outer):Math.max(0,pt-content-outer);
        int tb=down?Math.min(height,pt+panelHeight+content+outer):Math.min(height,pt+panelHeight+outer);
        return new VoiceReviewLayout(pl,pt,tl,desiredWidth,tt,Math.max(0,tb-tt),down);
    }
}
