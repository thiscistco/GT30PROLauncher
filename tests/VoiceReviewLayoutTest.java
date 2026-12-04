package com.gt30pro.launcher;
public final class VoiceReviewLayoutTest {
  private static void near(float actual,float expected,float tolerance,String message) {
    if(Math.abs(actual-expected)>tolerance)throw new AssertionError(message+": "+actual+" != "+expected);
  }
  public static void main(String[] args) {
    for(float density:new float[]{.75f,1f,1.25f,2f,2.75f,3f})for(float scale:new float[]{.8f,1f,1.1f})for(int dpWidth:new int[]{180,320,360,600}) {
      int w=Math.round(dpWidth*density),h=Math.round(760*density),anchor=Math.round(76*density*scale),gap=Math.max(1,Math.round(4*density*scale));
      int margin=Math.round(w*(2.5f/70.66972f)),frameMargin=Math.round(w*(5f/70.66972f)),controlMargin=Math.round(w*(5f/70.66972f));
      int size=Math.max(1,Math.min(anchor,(w-2*frameMargin-2*controlMargin-gap)/2)),pw=2*size+3*gap,ph=size+2*gap;
      float frameInset=Math.min(3*density,size*.08f);
      int[] xs={Math.round(12*density),(w-anchor)/2,w-anchor-Math.round(12*density)};
      int[] ys={Math.round(12*density),(h-anchor)/2,h-anchor-Math.round(12*density)};
      for(int xi=0;xi<xs.length;xi++)for(int yi=0;yi<ys.length;yi++) {
        int x=xs[xi],y=ys[yi];
        VoiceReviewLayout r=VoiceReviewLayout.calculate(w,h,x,y,anchor,pw,ph,size,gap,Math.round(120*density),Math.round(Math.min(7*density,size*.18f)),margin,controlMargin,frameInset,frameMargin);
        if(r.panelLeft<0 || r.panelTop<0 || r.panelLeft+r.panelWidth>w || r.panelTop+ph>h)throw new AssertionError("row out of bounds d="+density+" scale="+scale+" dp="+dpWidth+" w="+w+" h="+h+" panel="+r.panelLeft+","+r.panelTop+" "+r.panelWidth+"x"+ph+" margin="+margin+" gap="+gap+" frame="+frameInset);
        if(r.textLeft!=margin || w-r.textLeft-r.textWidth!=margin)throw new AssertionError("2.5mm text side margins");
        if(r.textLeft<0 || r.textTop<0 || r.textLeft+r.textWidth>w || r.textTop+r.textHeight>h)throw new AssertionError("text out of bounds");
        if(r.controlGap<gap || r.panelWidth!=2*size+r.controlGap+2*gap)throw new AssertionError("unequal spacing");
        // The visible decorative frame spans both 5 mm side margins.
        float noX=r.panelLeft+gap+size/2f,noY=r.panelTop+gap+size/2f,yesX=noX+size+r.controlGap;
        VoiceReviewTrackGeometry frame=VoiceReviewTrackGeometry.calculate(noX,noY,yesX,noY,size,density,w,frameMargin);
        near(frame.left,frameMargin,1f,"left eye-frame margin");
        near(w-frame.right,frameMargin,1f,"right eye-frame margin");
        if(yi==2)near(h-frame.bottom,frameMargin,1f,"bottom eye-frame margin");
        // Eye plates remain inside the decorative frame and keep their 5 mm inset.
        float visualInset=Math.min(7*density,size*.18f);
        if(noX-size/2f+visualInset<frame.left-1f || yesX+size/2f-visualInset>frame.right+1f || noY-size/2f+visualInset<frame.top-1f || noY+size/2f-visualInset>frame.bottom+1f)
          throw new AssertionError("eye outside frame");
        near(noX-size/2f+visualInset-frame.left,controlMargin,1.1f,"cross control inset");
        float desiredCenter=x+anchor/2f;
        float minCenter=r.panelLeft+gap+size*1.5f+gap;
        float maxCenter=w-frameMargin-gap-size/2f;
        float expected=Math.max(minCenter,Math.min(maxCenter,desiredCenter));
        near(yesX,expected,1.1f,"approval must follow voice center or fit safely");
        if(yi==0 && !r.down || yi==2 && r.down)throw new AssertionError("not adapted to vertical edge");
      }
    }
    System.out.println("Eye frame keeps 5mm side/bottom margins while text keeps 2.5mm and controls fit all edges, sizes, densities and widths");
  }
}
