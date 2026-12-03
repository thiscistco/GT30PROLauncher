package com.gt30pro.launcher;
public final class VoiceReviewLayoutTest {
  public static void main(String[] args) {
    for(float density:new float[]{.75f,1f,1.25f,2f,2.75f,3f})for(float scale:new float[]{.8f,1f,1.1f})for(int dpWidth:new int[]{180,320,360,600}) {
      int w=Math.round(dpWidth*density),h=Math.round(760*density),anchor=Math.round(76*density*scale),gap=Math.max(1,Math.round(4*density*scale));
      int margin=Math.round(w*(2.5f/70.66972f)),controlMargin=Math.round(w*(5f/70.66972f));
      int size=Math.max(1,Math.min(anchor,(w-2*margin-2*controlMargin-gap)/2)),pw=2*size+3*gap,ph=size+2*gap;
      int[] xs={Math.round(12*density),(w-anchor)/2,w-anchor-Math.round(12*density)};
      int[] ys={Math.round(12*density),(h-anchor)/2,h-anchor-Math.round(12*density)};
      for(int x:xs)for(int y:ys) {
        VoiceReviewLayout r=VoiceReviewLayout.calculate(w,h,x,y,anchor,pw,ph,size,gap,Math.round(120*density),Math.round(Math.min(7*density,size*.18f)),margin,controlMargin);
        if(r.panelLeft<0 || r.panelTop<0 || r.panelLeft+r.panelWidth>w || r.panelTop+ph>h)throw new AssertionError("row out of bounds");
        if(r.textLeft<0 || r.textTop<0 || r.textLeft+r.textWidth>w || r.textTop+r.textHeight>h)throw new AssertionError("text out of bounds");
        if(r.textLeft!=margin || w-r.textLeft-r.textWidth!=margin)throw new AssertionError("2.5mm side margins");
        if(h-r.textTop-r.textHeight<margin)throw new AssertionError("minimum bottom margin");
        if(y==ys[2] && h-r.textTop-r.textHeight!=margin)throw new AssertionError("2.5mm bottom margin "+density+" "+scale+" "+dpWidth+" got "+(h-r.textTop-r.textHeight)+" expect "+margin);
        if(r.textLeft>r.panelLeft || r.textLeft+r.textWidth<r.panelLeft+r.panelWidth || r.textTop>r.panelTop || r.textTop+r.textHeight<r.panelTop+ph)throw new AssertionError("text does not enclose row");
        int visualInset=Math.round(Math.min(7*density,size*.18f));
        int leftInset=r.panelLeft+gap+visualInset-r.textLeft;
        int rightInset=r.textLeft+r.textWidth-(r.panelLeft+r.panelWidth-gap-visualInset);
        if(Math.abs(leftInset-controlMargin)>1 || rightInset<0)throw new AssertionError("control inset");
        int topInset=r.panelTop+gap+visualInset-r.textTop;
        int bottomInset=r.textTop+r.textHeight-(r.panelTop+ph-gap-visualInset);
        if(r.down && Math.abs(topInset-controlMargin)>1 || !r.down && Math.abs(bottomInset-controlMargin)>1)throw new AssertionError("5mm control vertical gap");
        float desiredCenter=x+anchor/2f;
        float minCenter=r.panelLeft+gap+size*1.5f+gap;
        float maxCenter=r.textLeft+r.textWidth-gap-size/2f;
        float expected=Math.max(minCenter,Math.min(maxCenter,desiredCenter));
        float actual=r.panelLeft+gap+size+r.controlGap+size/2f;
        if(Math.abs(actual-expected)>1.1f)throw new AssertionError("approval must follow voice center or fit safely: "+actual+" vs "+expected);
        if(r.controlGap<gap || r.panelWidth!=2*size+r.controlGap+2*gap)throw new AssertionError("unequal spacing");
        if(y==ys[0] && !r.down || y==ys[2] && r.down)throw new AssertionError("not adapted to vertical edge");
        int space=r.down?r.textTop+r.textHeight-r.panelTop-ph:r.panelTop-r.textTop;
        if(space<Math.round(90*density))throw new AssertionError("not enough room for text");
      }
    }
    System.out.println("Horizontal controls, enclosure and text fallback fit all edges, sizes, densities and widths");
  }
}
