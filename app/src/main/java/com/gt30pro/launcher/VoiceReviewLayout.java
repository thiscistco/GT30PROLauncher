package com.gt30pro.launcher;

/** Horizontal controls and a fixed text field kept inside the available window. */
final class VoiceReviewLayout {
    final int panelLeft,panelTop,panelWidth,controlGap,textLeft,textWidth,textTop,textHeight;
    final boolean down;
    private VoiceReviewLayout(int pl,int pt,int pw,int cg,int tl,int tw,int tt,int th,boolean d) {
        panelLeft=pl;panelTop=pt;panelWidth=pw;controlGap=cg;textLeft=tl;textWidth=tw;textTop=tt;textHeight=th;down=d;
    }
    static VoiceReviewLayout calculate(int width,int height,int x,int y,int anchorSize,int panelWidth,int panelHeight,int controlSize,int pad,int contentHeight,int visualInset,int screenMargin,int controlMargin) {
        float frameInset=Math.min(3f*visualInset/7f,controlSize*.08f);
        return calculate(width,height,x,y,anchorSize,panelWidth,panelHeight,controlSize,pad,contentHeight,visualInset,screenMargin,controlMargin,frameInset,screenMargin);
    }
    static VoiceReviewLayout calculate(int width,int height,int x,int y,int anchorSize,int panelWidth,int panelHeight,int controlSize,int pad,int contentHeight,int visualInset,int screenMargin,int controlMargin,float frameInset) {
        return calculate(width,height,x,y,anchorSize,panelWidth,panelHeight,controlSize,pad,contentHeight,visualInset,screenMargin,controlMargin,frameInset,screenMargin);
    }
    /**
     * Places the control row so the decorative eye frame spans the requested
     * side margins and, near the bottom edge, the same bottom margin. The text
     * surface keeps its independent margins and opens inward without moving
     * the eye frame.
     */
    static VoiceReviewLayout calculate(int width,int height,int x,int y,int anchorSize,int panelWidth,int panelHeight,int controlSize,int pad,int contentHeight,int visualInset,int screenMargin,int controlMargin,float frameInset,int frameMargin) {
        int margin=Math.max(0,Math.min(screenMargin,Math.max(0,(width-panelWidth)/2)));
        int frameEdge=Math.max(0,Math.min(frameMargin,width/2));
        int desiredWidth=Math.max(0,width-2*margin),tl=margin;
        int edgeInset=Math.max(0,controlMargin-visualInset);
        int frame=Math.max(0,Math.round(frameInset));
        // Keep the established 5 mm control inset from the decorative frame
        // and align the check with the voice button where space permits.
        int pl=frameEdge+edgeInset-pad;
        int maxGap=Math.max(pad,width-2*frameEdge-edgeInset-2*controlSize-pad);
        int desiredGap=Math.round(x+anchorSize/2f-(pl+pad+controlSize*1.5f));
        int controlGap=Math.max(pad,Math.min(maxGap,desiredGap));
        int rowWidth=2*controlSize+controlGap+2*pad;
        int pt=Math.max(0,Math.min(Math.max(0,height-panelHeight),Math.round(y+anchorSize/2f-(pad+controlSize/2f))));
        int outer=Math.max(0,edgeInset-pad);
        int bottomMargin=Math.min(frameEdge,Math.max(0,height-panelHeight));
        int bottomLimit=height-bottomMargin;
        // panelTop + pad + controlSize - frameInset is the eye-frame bottom.
        // Keep the panel padding on-screen even when a tiny viewport cannot
        // fit the full margin below the decorative frame.
        int lastTop=Math.max(0,Math.min(height-panelHeight,bottomLimit-panelHeight+pad+frame));
        pt=height-(y+anchorSize)<=frameEdge+anchorSize/2 ? lastTop : Math.min(pt,lastTop);
        pt=Math.min(lastTop,Math.max(outer,pt));
        int textBottomMargin=Math.min(margin,Math.max(0,height-panelHeight));
        int textBottomLimit=height-textBottomMargin;
        int above=pt,below=Math.max(0,textBottomLimit-pt-panelHeight);
        boolean down=above<contentHeight+outer && below>above;
        int available=down?below:above;
        int content=Math.min(Math.max(0,contentHeight),Math.max(0,available-outer));
        int tt=down?Math.max(0,pt-outer):Math.max(0,pt-content-outer);
        int tb=down?Math.min(textBottomLimit,pt+panelHeight+content+outer):Math.min(textBottomLimit,pt+panelHeight+outer);
        return new VoiceReviewLayout(pl,pt,rowWidth,controlGap,tl,desiredWidth,tt,Math.max(0,tb-tt),down);
    }
}
