package com.gt30pro.launcher;

/** Horizontal controls and a fixed text field kept inside the available window. */
final class VoiceReviewLayout {
    final int panelLeft,panelTop,panelWidth,controlGap,textLeft,textWidth,textTop,textHeight;
    final boolean down;
    private VoiceReviewLayout(int pl,int pt,int pw,int cg,int tl,int tw,int tt,int th,boolean d) {
        panelLeft=pl;panelTop=pt;panelWidth=pw;controlGap=cg;textLeft=tl;textWidth=tw;textTop=tt;textHeight=th;down=d;
    }
    static VoiceReviewLayout calculate(int width,int height,int x,int y,int anchorSize,int panelWidth,int panelHeight,int controlSize,int pad,int contentHeight,int gap,int screenMargin) {
        // Five model millimetres from both horizontal edges; shrink controls
        // upstream when needed so the whole row still fits inside the frame.
        int margin=Math.max(0,Math.min(screenMargin,Math.max(0,(width-panelWidth)/2)));
        int desiredWidth=Math.max(0,width-2*margin),tl=margin;
        int pl=Math.max(0,Math.min(Math.max(0,width-panelWidth),Math.round(x+anchorSize/2f-(panelWidth-pad-controlSize/2f))));
        int pt=Math.max(0,Math.min(Math.max(0,height-panelHeight),Math.round(y+anchorSize/2f-(pad+controlSize/2f))));
        // Keep approval on the anchor if possible, then spread both gaps equally
        // until the outer controls are symmetric within the text frame. At the
        // left edge a centered row takes precedence over the anchor alignment.
        int minGap=pad;
        float center=tl+desiredWidth/2f;
        float desiredRight=pl+panelWidth-pad;
        float minRight=center+(3*controlSize+2*minGap)/2f;
        float maxRight=tl+desiredWidth-pad;
        float right=Math.max(minRight,Math.min(maxRight,desiredRight));
        int controlGap=Math.max(minGap,(int)Math.floor(right-center-1.5f*controlSize));
        int rowWidth=3*controlSize+2*controlGap+2*pad;
        pl=tl+(desiredWidth-rowWidth)/2;
        int outer=Math.max(0,Math.min(gap,Math.min(pl-tl,tl+desiredWidth-pl-rowWidth)));
        // Keep the frame at least the same margin above the bottom. If the
        // button is near the bottom, shift the row up and use the exact margin.
        int bottomMargin=Math.min(margin,Math.max(0,height-panelHeight));
        int bottomLimit=height-bottomMargin;
        int lastTop=Math.max(0,bottomLimit-panelHeight-outer);
        pt=height-(y+anchorSize)<=margin+anchorSize/2 ? lastTop : Math.min(pt,lastTop);
        int above=pt,below=Math.max(0,bottomLimit-pt-panelHeight);
        boolean down=above<contentHeight+outer && below>above;
        int available=down?below:above;
        int content=Math.min(Math.max(0,contentHeight),Math.max(0,available-outer));
        int tt=down?Math.max(0,pt-outer):Math.max(0,pt-content-outer);
        int tb=down?Math.min(bottomLimit,pt+panelHeight+content+outer):Math.min(bottomLimit,pt+panelHeight+outer);
        return new VoiceReviewLayout(pl,pt,rowWidth,controlGap,tl,desiredWidth,tt,Math.max(0,tb-tt),down);
    }
}
