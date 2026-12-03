package com.gt30pro.launcher;
public final class VoiceReviewLayoutTest {
  public static void main(String[] args) {
    int w=360,h=760,size=76,pw=84,ph=244,pad=4,gap=8;
    for(int x:new int[]{20,140,264})for(int y:new int[]{20,300,664}) {
      VoiceReviewLayout r=VoiceReviewLayout.calculate(w,h,x,y,size,pw,ph,size,gap,48);
      if(r.panelLeft<0 || r.panelLeft+pw>w || r.panelTop<0 || r.panelTop+ph>h)throw new AssertionError("panel bounds");
      if(r.textWidth<48 || r.textLeft<0 || r.textLeft+r.textWidth>w || r.textTop<0 || r.textTop+r.textHeight>h)throw new AssertionError("text bounds");
      if(r.textTop>r.panelTop || r.textTop+r.textHeight<r.panelTop+ph)throw new AssertionError("text must surround full panel vertically");
      if(r.textLeft>r.panelLeft || r.textLeft+r.textWidth<r.panelLeft+pw)throw new AssertionError("text must surround full panel horizontally");
      int side=r.textOnRight?r.panelLeft-r.textLeft:r.textLeft+r.textWidth-(r.panelLeft+pw);
      int vertical=r.down?Math.min(gap,h-r.panelTop-ph):Math.min(gap,r.panelTop);
      int available=r.textOnRight?r.panelLeft:w-r.panelLeft-pw;
      if(side!=Math.min(available,vertical))throw new AssertionError("equal side and vertical margins");
      if(r.textTop!=Math.max(0,r.panelTop-side) || r.textTop+r.textHeight!=Math.min(h,r.panelTop+ph+side))throw new AssertionError("surrounding margin");
      int cancelTop=r.down?r.panelTop+pad:r.panelTop+ph-pad-size;
      if(Math.abs(cancelTop-y)>1)throw new AssertionError("cancel must stay at voice center");
      if(y==20 && !r.down || y==664 && r.down)throw new AssertionError("inward direction");
      if(x<100 && !r.textOnRight || x>200 && r.textOnRight)throw new AssertionError("text opens inward");
    }
    for(float density:new float[]{.75f,1f,1.25f,2f,2.75f,3f})for(float scale:new float[]{.8f,1f,1.1f})for(int dpWidth:new int[]{320,360,600}) {
      int width=Math.round(dpWidth*density),height=Math.round(760*density),button=Math.round(76*density*scale);
      int panelWidth=button+Math.round(8*density),panelHeight=3*button+Math.round(16*density),margin=(panelWidth-button+1)/2;
      int[] xs={margin,(width-button)/2,width-button-margin};int[] ys={Math.round(20*density),height/2-button/2,height-button-Math.round(20*density)};
      for(int x:xs)for(int y:ys) {
        VoiceReviewLayout r=VoiceReviewLayout.calculate(width,height,x,y,button,panelWidth,panelHeight,button,Math.round(8*density),panelWidth+Math.round(60*density));
        int side=r.textOnRight?r.panelLeft-r.textLeft:r.textLeft+r.textWidth-(r.panelLeft+panelWidth);
        int vertical=r.down?r.textTop+r.textHeight-(r.panelTop+panelHeight):r.panelTop-r.textTop;
        if(side!=vertical)throw new AssertionError("margins differ across density/size changes");
      }
    }
    System.out.println("Voice review: equal margins across sizes, densities and widths");
  }
}
