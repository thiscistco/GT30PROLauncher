package com.gt30pro.launcher;
public final class VoiceReviewTrackGeometryTest {
  private static void near(float a,float b) {if(Math.abs(a-b)>.001f)throw new AssertionError(a+" != "+b);}
  public static void main(String[] args) {
    for(float density:new float[]{.75f,1f,2f,3f})for(float scale:new float[]{.8f,1f,1.1f}) {
      float size=76*density*scale,r=size/2-Math.min(3*density,size*.08f),x=200*density,y=500*density;
      for(float anchorTop:new float[]{0,12*density,400*density,680*density})for(float panelTop:new float[]{6*density,380*density,640*density}) {
        float childTop=4*density,anchorHeight=size;
        float stage=VoiceReviewTrackGeometry.stageTranslationY(anchorTop,anchorHeight,panelTop,childTop,size);
        for(float progress:new float[]{0f,.25f,.5f,.75f,1f}) {
          // During the horizontal phase, only X changes, not this Y center.
          near(panelTop+stage+childTop+size/2,anchorTop+anchorHeight/2);
        }
      }
      for(float p:new float[]{0f,.25f,.5f,.75f,1f}) {
        float left=x-120*density*p;
        VoiceReviewTrackGeometry a=VoiceReviewTrackGeometry.calculate(left,y,x,y,size,density);
        VoiceReviewFaceGeometry face=VoiceReviewFaceGeometry.calculate(left,x,y,size,14*density,4*density,Math.min(3*density,size*.08f));
        near(face.left+face.width/2,(left+x)/2);near(face.top,y+10*density-Math.min(3*density,size*.08f));
        near(face.width,120*density*p*.60f);near(face.height,size*.60f);
        near(face.top+face.height,y+VoiceReviewFaceGeometry.reserve(size,14*density,4*density,Math.min(3*density,size*.08f)));
        VoiceReviewFaceGeometry reversed=VoiceReviewFaceGeometry.calculate(x,left,y,size,14*density,4*density,Math.min(3*density,size*.08f));
        near(reversed.left,face.left);near(reversed.width,face.width);
        near(a.left,left-r);near(a.right,x+r);near(a.top,y-r);near(a.bottom,y+r);
        near(a.right-a.left,2*r+120*density*p);
        VoiceReviewTrackGeometry up=VoiceReviewTrackGeometry.calculate(left,y-80*density*p,x,y-80*density*p,size,density);
        near(up.left,a.left);near(up.right,a.right);near(up.top,a.top-80*density*p);near(up.bottom,a.bottom-80*density*p);
        VoiceReviewFaceGeometry mouthUp=VoiceReviewFaceGeometry.calculate(left,x,y-80*density*p,size,14*density,4*density,Math.min(3*density,size*.08f));
        near(mouthUp.left,face.left);near(mouthUp.top,face.top-80*density*p);near(mouthUp.width,face.width);
      }
    }
    System.out.println("Round starting frame expands with controls and rises in lockstep");
  }
}
