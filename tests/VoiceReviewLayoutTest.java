package com.gt30pro.launcher;
public final class VoiceReviewLayoutTest {
  private static void near(float actual,float expected,float tolerance,String message) {
    if(Math.abs(actual-expected)>tolerance)throw new AssertionError(message+": "+actual+" != "+expected);
  }
  private static void check(boolean condition,String message) {
    if(!condition)throw new AssertionError(message);
  }
  public static void main(String[] args) {
    for(float density:new float[]{.75f,1f,1.25f,2f,2.75f,3f})for(float scale:new float[]{.8f,1f,1.1f})for(int dpWidth:new int[]{180,320,360,600}) {
      int w=Math.round(dpWidth*density),h=Math.round(760*density),anchor=Math.round(76*density*scale),gap=Math.max(1,Math.round(4*density*scale));
      int margin=Math.round(w*(2.5f/70.66972f)),frameMargin=Math.round(w*(5f/70.66972f)),controlMargin=Math.round(w*(5f/70.66972f));
      int size=Math.max(1,Math.min(anchor,Math.max(1,Math.min(w,h)))),pw=2*size+3*gap,ph=size+2*gap;
      float frameInset=Math.min(3*density,size*.08f);
      int[] xs={Math.round(12*density),(w-anchor)/2,w-anchor-Math.round(12*density)};
      int[] ys={Math.round(12*density),(h-anchor)/2,h-anchor-Math.round(12*density)};
      for(int xi=0;xi<xs.length;xi++)for(int yi=0;yi<ys.length;yi++) {
        int x=xs[xi],y=ys[yi];
        VoiceReviewLayout r=VoiceReviewLayout.calculate(w,h,x,y,anchor,pw,ph,size,gap,Math.round(120*density),Math.round(Math.min(7*density,size*.18f)),margin,controlMargin,frameInset,frameMargin);
        String where=" d="+density+" scale="+scale+" dp="+dpWidth+" edge="+xi+","+yi;
        check(r.panelLeft>=0 && r.panelTop>=0 && r.panelLeft+r.panelWidth<=w && r.panelTop+r.panelHeight<=h,"panel out of bounds"+where);
        check(r.yesLeft>=0 && r.yesTop>=0 && r.yesLeft+size<=w && r.yesTop+size<=h,"green out of bounds"+where);
        check(r.noLeft>=0 && r.noTop>=0 && r.noLeft+size<=w && r.noTop+size<=h,"red out of bounds"+where);
        // Green occupies the voice button's exact position. Red is derived from
        // that anchor: redLeft == screenWidth - greenRight.
        near(r.yesLeft,x,.01f,"green must coincide with voice x"+where);
        near(r.yesTop,y,.01f,"green must coincide with voice y"+where);
        near(r.noLeft,w-size-r.yesLeft,.01f,"red left/green right screen distances"+where);
        near(r.noLeft,w-(r.yesLeft+size),.01f,"red left equals green right margin"+where);
        if(!r.stacked)near(r.noTop,r.yesTop,.01f,"horizontal eyes keep the anchor height"+where);
        else check(Math.abs(r.noTop-r.yesTop)>=size+gap,"centred eyes separate vertically"+where);
        check(r.panelLeft<=Math.min(r.noLeft,r.yesLeft) && r.panelLeft+r.panelWidth>=Math.max(r.noLeft,r.yesLeft)+size,"panel wraps controls"+where);
        check(r.panelTop<=Math.min(r.noTop,r.yesTop) && r.panelTop+r.panelHeight>=Math.max(r.noTop,r.yesTop)+size,"panel wraps control height"+where);
        if(r.textLeft!=margin || w-r.textLeft-r.textWidth!=margin)throw new AssertionError("2.5mm text side margins"+where);
        if(r.textLeft<0 || r.textTop<0 || r.textLeft+r.textWidth>w || r.textTop+r.textHeight>h)throw new AssertionError("text out of bounds"+where);
        // The old readable text surface above/below the eye frame is removed.
        if(r.textHeight!=0 || r.textTop!=r.frameTop)throw new AssertionError("no text area may remain around the eye frame"+where);
        // The eye frame follows the mirrored controls. Side, top and bottom
        // gaps use the same plate-to-frame distance as before.
        int inset=Math.max(0,Math.min(Math.round(frameInset),size/2));
        int left=Math.min(r.noLeft,r.yesLeft),right=Math.max(r.noLeft,r.yesLeft)+size;
        int top=Math.min(r.noTop,r.yesTop),bottom=Math.max(r.noTop,r.yesTop)+size;
        near(r.frameLeft,left+inset,.01f,"frame follows left control"+where);
        near(r.frameRight,right-inset,.01f,"frame follows right control"+where);
        near(r.frameTop,top+inset,.01f,"frame follows top control"+where);
        near(r.frameBottom,bottom-inset,.01f,"frame follows bottom control"+where);
        float shownInset=Math.round(Math.min(7*density,size*.18f));
        float controlInset=shownInset-inset;
        float leftPlate=Math.min(r.noLeft,r.yesLeft)+shownInset-r.frameLeft;
        float rightPlate=r.frameRight-(Math.max(r.noLeft,r.yesLeft)+size-shownInset);
        near(leftPlate,controlInset,1.1f,"left frame gap"+where);
        near(rightPlate,controlInset,1.1f,"right frame gap"+where);
        near(Math.min(r.noTop,r.yesTop)+shownInset-r.frameTop,controlInset,1.1f,"top frame gap"+where);
        near(r.frameBottom-(Math.max(r.noTop,r.yesTop)+size-shownInset),controlInset,1.1f,"bottom frame gap"+where);
        near(leftPlate,Math.min(r.noTop,r.yesTop)+shownInset-r.frameTop,1.1f,"left/top button gap"+where);
        near(rightPlate,Math.min(r.noTop,r.yesTop)+shownInset-r.frameTop,1.1f,"right/top button gap"+where);
        // The compact mouth stays centered between the eyes and 2.5 model mm
        // above the bottom of the frame, wherever that frame now follows them.
        float mouthRise=w*(2.5f/70.66972f);
        float noX=r.noLeft+size/2f,yesX=r.yesLeft+size/2f;
        VoiceReviewFaceGeometry face=VoiceReviewFaceGeometry.calculateAtFrameBottom(noX,yesX,r.frameBottom,size,mouthRise);
        near(face.left+face.width/2,(noX+yesX)/2f,.01f,"mouth stays centered"+where);
        near(face.width,VoiceReviewFaceGeometry.mouthWidth(size),.01f,"mouth width"+where);
        near(face.height,VoiceReviewFaceGeometry.mouthHeight(size),.01f,"mouth height"+where);
        near(face.top+face.height,r.frameBottom-mouthRise,.01f,"mouth rise above frame bottom"+where);
        if(yi==0 && !r.down || yi==2 && r.down)throw new AssertionError("not adapted to vertical edge"+where);
      }
    }
    System.out.println("Green matches the voice anchor; red mirrors its screen margin; eye frame and mouth follow with no text area");
  }
}