package com.gt30pro.launcher;
public final class PageSwitchGeometryTest {
  public static void main(String[] args) {
    for(float density:new float[]{1f,2f,3f}) for(int dp:new int[]{320,360,405}) {
      int width=Math.round(dp*density),height=Math.round(760*density);
      float size=15f*96f/25.4f*density;
      float bottom=PageSwitchGeometry.dockAnchor(width,density);
      int voice=Math.round(76*density), right=PageSwitchGeometry.voiceRight(width,density), base=PageSwitchGeometry.voiceBottom(width,density);
      if(Math.abs(right-bottom)>.51f || Math.abs((base+voice/2f)-(bottom+size/2f))>1.01f)throw new AssertionError("alignment");
      if(bottom*2+3*size+voice>width+1f)throw new AssertionError("overlap");
      if(!PageSwitchGeometry.contains(bottom+size,height-bottom-size/2,width,height,density))throw new AssertionError("center");
      if(PageSwitchGeometry.contains(bottom-1,height-bottom-size/2,width,height,density) || PageSwitchGeometry.contains(bottom+2*size+1,height-bottom-size/2,width,height,density))throw new AssertionError("bounds");
      // Compute the CSS group's scaled switch bounds, not the old static plate.
      float gap=(8f+96f/25.4f)*density;
      for(float requested:new float[]{.8f,1f,1.1f}) {
        float scale=requested;
        float left=bottom+(3*size+gap)*(1-scale)/2;
        float cy=height-bottom-size/2;
        float groupRight=bottom+(3*size+gap)*(1+scale)/2;
        float voiceLeft=width-bottom-voice*(1+scale)/2;
        int expectedSwitchLeft=Math.max(0,Math.round(bottom+(3*size+gap)*(1-scale)/2));
        int expectedVoiceRight=Math.max(0,Math.round(bottom+(voice-Math.round(76f*density*scale))/2f));
        if(PageSwitchGeometry.pageSwitchLeft(width,density,requested)!=expectedSwitchLeft)throw new AssertionError("scaled page switch left edge");
        if(PageSwitchGeometry.voiceRight(width,density,requested)!=expectedVoiceRight)throw new AssertionError("scaled voice right edge");
        if(Math.abs(PageSwitchGeometry.frameTopFromBottom(width,density,requested)-(bottom+size*(1f+scale)/2f))>.51f)throw new AssertionError("page switch frame top from bottom");
        if(groupRight+width*(1.25f/70.66972f)>voiceLeft+.2f*density)throw new AssertionError("scaled voice overlap");
        if(left<-.2f*density)throw new AssertionError("scaled group outside viewport");
        if(!PageSwitchGeometry.contains(left+size*scale,cy,width,height,density,requested))throw new AssertionError("scaled center");
        if(PageSwitchGeometry.contains(left-.1f*density,cy,width,height,density,requested) || PageSwitchGeometry.contains(left+2*size*scale+.1f*density,cy,width,height,density,requested))throw new AssertionError("scaled bounds");
        if(PageSwitchGeometry.contains(left+size*scale,cy-size*scale/2-.1f*density,width,height,density,requested))throw new AssertionError("scaled vertical bounds");
      }
      if(!PageSwitchGeometry.completes(19*density,2*density,false,density) || !PageSwitchGeometry.completes(-19*density,2*density,true,density))throw new AssertionError("direction");
      if(PageSwitchGeometry.completes(-19*density,0,false,density) || PageSwitchGeometry.completes(19*density,0,true,density) || PageSwitchGeometry.completes(17*density,0,false,density) || PageSwitchGeometry.completes(19*density,14*density,false,density))throw new AssertionError("invalid swipe");
    }
    System.out.println("Page switch hit bounds and directional swipes OK");
  }
}
