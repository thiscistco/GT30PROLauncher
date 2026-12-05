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
        // The visible button plates use the same inset from the eye frame on
        // the left, right, and top. The red/green pair is symmetric on screen.
        int controlInset=Math.max(0,Math.round(visualInset-frameInset));
        int pl=frameEdge+controlInset-visualInset-pad;
        int controlGap=Math.max(pad,width-2*frameEdge-2*controlInset+2*visualInset-2*controlSize);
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
