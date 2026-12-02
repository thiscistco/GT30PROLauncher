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
      if(!PageSwitchGeometry.completes(19*density,2*density,false,density) || !PageSwitchGeometry.completes(-19*density,2*density,true,density))throw new AssertionError("direction");
      if(PageSwitchGeometry.completes(-19*density,0,false,density) || PageSwitchGeometry.completes(19*density,0,true,density) || PageSwitchGeometry.completes(17*density,0,false,density) || PageSwitchGeometry.completes(19*density,14*density,false,density))throw new AssertionError("invalid swipe");
    }
    System.out.println("Page switch hit bounds and directional swipes OK");
  }
}
