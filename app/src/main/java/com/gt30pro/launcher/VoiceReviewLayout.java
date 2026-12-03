package com.gt30pro.launcher;

/** Horizontal controls and a fixed text field kept inside the available window. */
final class VoiceReviewLayout {
    final int panelLeft,panelTop,panelWidth,controlGap,textLeft,textWidth,textTop,textHeight;
    final boolean down;
    private VoiceReviewLayout(int pl,int pt,int pw,int cg,int tl,int tw,int tt,int th,boolean d) {
        panelLeft=pl;panelTop=pt;panelWidth=pw;controlGap=cg;textLeft=tl;textWidth=tw;textTop=tt;textHeight=th;down=d;
    }
    static VoiceReviewLayout calculate(int width,int height,int x,int y,int anchorSize,int panelWidth,int panelHeight,int controlSize,int pad,int contentHeight,int visualInset,int screenMargin,int controlMargin) {
        // The viewport margin and the control-to-frame margin are independent.
        int margin=Math.max(0,Math.min(screenMargin,Math.max(0,(width-panelWidth)/2)));
        int desiredWidth=Math.max(0,width-2*margin),tl=margin;
        int edgeInset=Math.max(0,controlMargin-visualInset);
        // Keep the check centered over the original voice button wherever there
        // is room. At the far left, move it inward just enough to fit both controls.
        int pl=tl+edgeInset-pad;
        int maxGap=Math.max(pad,desiredWidth-edgeInset-2*controlSize-pad);
        int desiredGap=Math.round(x+anchorSize/2f-(pl+pad+controlSize*1.5f));
        int controlGap=Math.max(pad,Math.min(maxGap,desiredGap));
        int rowWidth=2*controlSize+controlGap+2*pad;
        int pt=Math.max(0,Math.min(Math.max(0,height-panelHeight),Math.round(y+anchorSize/2f-(pad+controlSize/2f))));
        int outer=Math.max(0,edgeInset-pad);
        // Keep the frame at least the same margin above the bottom. If the
        // button is near the bottom, shift the row up and use the exact margin.
        int bottomMargin=Math.min(margin,Math.max(0,height-panelHeight));
        int bottomLimit=height-bottomMargin;
        int lastTop=Math.max(0,bottomLimit-panelHeight-outer);
        pt=height-(y+anchorSize)<=margin+anchorSize/2 ? lastTop : Math.min(pt,lastTop);
        pt=Math.min(lastTop,Math.max(outer,pt));
        int above=pt,below=Math.max(0,bottomLimit-pt-panelHeight);
        boolean down=above<contentHeight+outer && below>above;
        int available=down?below:above;
        int content=Math.min(Math.max(0,contentHeight),Math.max(0,available-outer));
        int tt=down?Math.max(0,pt-outer):Math.max(0,pt-content-outer);
        int tb=down?Math.min(bottomLimit,pt+panelHeight+content+outer):Math.min(bottomLimit,pt+panelHeight+outer);
        return new VoiceReviewLayout(pl,pt,rowWidth,controlGap,tl,desiredWidth,tt,Math.max(0,tb-tt),down);
    }
}
