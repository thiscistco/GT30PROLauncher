package com.gt30pro.launcher;

/**
 * Review geometry anchored to the voice button. The green approval control
 * occupies the voice button's position. Red is mirrored around the vertical
 * screen centre, so its distance to the left edge always equals the green
 * control's distance to the right edge. The decorative eye frame and the
 * mouth keep their established relative geometry around those controls.
 */
final class VoiceReviewLayout {
    final int panelLeft,panelTop,panelWidth,panelHeight,controlGap;
    final int noLeft,noTop,yesLeft,yesTop;
    final int frameLeft,frameTop,frameRight,frameBottom;
    final int textLeft,textWidth,textTop,textHeight;
    final boolean down,stacked;
    private VoiceReviewLayout(int pl,int pt,int pw,int ph,int cg,int nl,int nt,int yl,int yt,
            int fl,int ft,int fr,int fb,int tl,int tw,int tt,int th,boolean d,boolean st) {
        panelLeft=pl;panelTop=pt;panelWidth=pw;panelHeight=ph;controlGap=cg;
        noLeft=nl;noTop=nt;yesLeft=yl;yesTop=yt;
        frameLeft=fl;frameTop=ft;frameRight=fr;frameBottom=fb;
        textLeft=tl;textWidth=tw;textTop=tt;textHeight=th;down=d;stacked=st;
    }
    private static int clamp(int value,int low,int high) {
        return Math.max(low,Math.min(high,value));
    }
    static VoiceReviewLayout calculate(int width,int height,int x,int y,int anchorSize,int panelWidth,int panelHeight,int controlSize,int pad,int contentHeight,int visualInset,int screenMargin,int controlMargin) {
        float frameInset=Math.min(3f*visualInset/7f,controlSize*.08f);
        return calculate(width,height,x,y,anchorSize,panelWidth,panelHeight,controlSize,pad,contentHeight,visualInset,screenMargin,controlMargin,frameInset,screenMargin);
    }
    static VoiceReviewLayout calculate(int width,int height,int x,int y,int anchorSize,int panelWidth,int panelHeight,int controlSize,int pad,int contentHeight,int visualInset,int screenMargin,int controlMargin,float frameInset) {
        return calculate(width,height,x,y,anchorSize,panelWidth,panelHeight,controlSize,pad,contentHeight,visualInset,screenMargin,controlMargin,frameInset,screenMargin);
    }
    static VoiceReviewLayout calculate(int width,int height,int x,int y,int anchorSize,int panelWidth,int panelHeight,int controlSize,int pad,int contentHeight,int visualInset,int screenMargin,int controlMargin,float frameInset,int frameMargin) {
        int w=Math.max(1,width),h=Math.max(1,height);
        int margin=clamp(screenMargin,0,w/2);
        int size=Math.max(1,Math.min(controlSize,Math.min(w,h)));
        int inset=Math.max(0,Math.min(Math.round(frameInset),size/2));
        int textWidth=Math.max(0,w-2*margin);

        // Green is the voice anchor. Keep its centre even if an exceptionally
        // small viewport forces the control size down.
        int yl=clamp(Math.round(x+(anchorSize-size)/2f),0,Math.max(0,w-size));
        int yt=clamp(Math.round(y+(anchorSize-size)/2f),0,Math.max(0,h-size));
        // Mirror red around the vertical screen centre. This is exactly:
        // redLeft == screenWidth - greenRight.
        int nl=Math.max(0,w-size-yl),nt=yt;

        // At the horizontal centre the mirrored positions coincide. Keep the
        // same left/right screen distances and separate red vertically.
        boolean stacked=Math.abs(nl-yl)<size+pad;
        if(stacked) {
            int above=yt-size-pad,below=yt+size+pad;
            if(above>=0)nt=above;
            else if(below+size<=h)nt=below;
            else nt=clamp(above,0,Math.max(0,h-size));
        }

        int left=Math.min(nl,yl),right=Math.max(nl,yl)+size;
        int top=Math.min(nt,yt),bottom=Math.max(nt,yt)+size;
        int pl=Math.max(0,left-pad),pt=Math.max(0,top-pad);
        int pr=Math.min(w,right+pad),pb=Math.min(h,bottom+pad);
        int pw=Math.max(1,pr-pl),ph=Math.max(1,pb-pt);
        int gap=stacked?0:Math.max(0,Math.abs(nl-yl)-size);

        // The eye frame is inset from the outer control bounds. Because red
        // and green are mirror images, the frame is symmetric too; all four
        // visible plate gaps remain visualInset-frameInset.
        int fl=left+inset,fr=right-inset;
        int ft=top+inset,fb=bottom-inset;
        fl=clamp(fl,0,Math.max(0,w-1));
        fr=clamp(fr,fl+1,w);
        ft=clamp(ft,0,Math.max(0,h-1));
        fb=clamp(fb,ft+1,h);

        int textBottomMargin=Math.min(margin,Math.max(0,h-ph));
        int textBottomLimit=h-textBottomMargin;
        int edgeInset=Math.max(0,controlMargin-visualInset),outer=Math.max(0,edgeInset-pad);
        int above=pt,below=Math.max(0,textBottomLimit-pt-ph);
        boolean down=above<contentHeight+outer && below>above;
        int bodyTop,bodyBottom;
        if(down) {
            bodyTop=fb;
            bodyBottom=bodyTop+Math.min(Math.max(0,contentHeight),Math.max(0,textBottomLimit-fb));
        } else {
            bodyBottom=ft;
            bodyTop=bodyBottom-Math.min(Math.max(0,contentHeight),Math.max(0,ft-margin));
        }
        int minBodyTop=Math.min(margin,Math.max(0,h-1));
        int maxBodyBottom=Math.max(minBodyTop,textBottomLimit);
        bodyTop=clamp(bodyTop,minBodyTop,maxBodyBottom);
        bodyBottom=clamp(bodyBottom,bodyTop,maxBodyBottom);
        // The readable text surface above/below the eye frame is removed.
        // Keep its horizontal metrics for compatibility, but reserve no height.
        return new VoiceReviewLayout(pl,pt,pw,ph,gap,nl,nt,yl,yt,fl,ft,fr,fb,
                margin,textWidth,ft,0,down,stacked);
    }
}
