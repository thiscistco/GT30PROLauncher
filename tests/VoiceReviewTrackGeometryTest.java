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
        near(face.left+face.width/2,(left+x)/2);near(face.width,VoiceReviewFaceGeometry.mouthWidth(size));near(face.height,VoiceReviewFaceGeometry.mouthHeight(size));
        float eyeFrameBottom=VoiceReviewFaceGeometry.eyeFrameBottom(y,4*density,Math.min(3*density,size*.08f));
        near(face.top+face.height,eyeFrameBottom-14*density);
        near(face.top,eyeFrameBottom-14*density-VoiceReviewFaceGeometry.mouthHeight(size));
        near(VoiceReviewFaceGeometry.mouthBottom(y,size,14*density,4*density,Math.min(3*density,size*.08f)),eyeFrameBottom-14*density);
        near(VoiceReviewFaceGeometry.reserve(size,14*density,4*density,Math.min(3*density,size*.08f)),VoiceReviewFaceGeometry.mouthHeight(size)+28*density);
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
    VoiceReviewFaceGeometry base=VoiceReviewFaceGeometry.calculate(50,200,100,70,14,4,3);
    near(base.width,32.2f);near(base.height,16.8f);
    near(base.top+base.height,VoiceReviewFaceGeometry.eyeFrameBottom(100,4,3)-14);
    for(float viewport:new float[]{240,400,720})for(float progress:new float[]{0,.3f,1}) {
      VoiceMouthGroupGeometry resting=VoiceMouthGroupGeometry.calculate(base,viewport,false,.68f,.32f);
      VoiceMouthGroupGeometry yawning=VoiceMouthGroupGeometry.calculate(base,viewport,false,.68f,.80f);
      near(resting.top,yawning.top);near(resting.left,yawning.left);near(resting.width,yawning.width);
      if(yawning.height<resting.height || yawning.top+yawning.height>base.top+base.height+.001f)throw new AssertionError("yawn must expand downward within bounds");
      for(char c:new char[]{'a','o','e','l','w','t','u','m','f'}) {
        VoiceMouthPose pose=VoiceMouthPose.forCharacter(c);
        VoiceMouthGroupGeometry g=VoiceMouthGroupGeometry.calculate(base,viewport,false,pose.width,pose.height);
        if(g.width>base.width+.001f || g.height>base.height+.001f || g.innerWidth()<0 || g.innerHeight()<0)throw new AssertionError("viseme bounds");
        near(g.inset,Math.min(viewport*2.5f/70.66972f,Math.min(base.width,base.height)/3f));
        near(g.innerLeft()-g.left,g.inset);near(g.innerTop()-g.top,g.inset);
        near(g.left+g.width-g.innerLeft()-g.innerWidth(),g.inset);
        near(g.top+g.height-g.innerTop()-g.innerHeight(),g.inset);
      }
    }
    for(float viewport:new float[]{240,400,720}) {
      VoiceMouthGroupGeometry[] phases=new VoiceMouthGroupGeometry[8];
      float[] times={0,.10f,.25f,.42f,.60f,.75f,.90f,1};
      for(int i=0;i<times.length;i++){
        phases[i]=VoiceMouthGroupGeometry.yawn(base,viewport,times[i]);
        near(phases[i].top,base.top);near(phases[i].left+phases[i].width/2,base.left+base.width/2);
        if(phases[i].top+phases[i].height>base.top+base.height+.001f)throw new AssertionError("yawn panel bound");
      }
      float gap=phases[0].inset;
      near(phases[0].width,Math.min(base.width,base.width*.68f+2*gap));near(phases[0].height,Math.min(base.height,base.height*.32f+2*gap));
      VoiceMouthGroupGeometry uShape=VoiceMouthGroupGeometry.calculate(base,viewport,false,VoiceMouthPose.forCharacter('u'));
      VoiceMouthGroupGeometry oShape=VoiceMouthGroupGeometry.calculate(base,viewport,false,VoiceMouthPose.forCharacter('o'));
      near(phases[1].width,uShape.width);near(phases[1].height,uShape.height);
      near(phases[2].width,oShape.width);near(phases[2].height,oShape.height);near(phases[2].innerWidth(),phases[2].innerHeight());
      near(phases[3].width,base.width);near(phases[3].height,base.height);
      near(phases[4].width,base.width);near(phases[4].height,base.height);
      near(phases[5].width,oShape.width);near(phases[5].height,oShape.height);
      near(phases[6].width,uShape.width);near(phases[6].height,uShape.height);
      near(phases[0].width,phases[7].width);near(phases[0].height,phases[7].height);
      VoiceMouthGroupGeometry fullStart=VoiceMouthGroupGeometry.yawn(base,viewport,0,true),fullEnd=VoiceMouthGroupGeometry.yawn(base,viewport,1,true);
      near(fullStart.width,base.width);near(fullStart.height,base.height);near(fullEnd.width,base.width);near(fullEnd.height,base.height);
      VoiceMouthGroupGeometry fullO=VoiceMouthGroupGeometry.yawn(base,viewport,.25f,true);near(fullO.innerWidth(),fullO.innerHeight());
      VoiceMouthGroupGeometry o=VoiceMouthGroupGeometry.calculate(base,viewport,false,VoiceMouthPose.forCharacter('o'));
      near(o.innerWidth(),o.innerHeight());near(o.innerTop(),base.top+o.inset);
      VoiceMouthGroupGeometry a=VoiceMouthGroupGeometry.calculate(base,viewport,false,VoiceMouthPose.forCharacter('a'));
      VoiceMouthGroupGeometry m=VoiceMouthGroupGeometry.calculate(base,viewport,false,VoiceMouthPose.forCharacter('m'));
      VoiceMouthGroupGeometry idle=VoiceMouthGroupGeometry.idle(base,viewport);near(m.width,idle.width);near(m.height,idle.height);
      near(a.innerTop(),m.innerTop());if(a.innerHeight()<m.innerHeight())throw new AssertionError("open down");
      VoiceMouthGroupGeometry u=VoiceMouthGroupGeometry.calculate(base,viewport,false,VoiceMouthPose.forCharacter('u'));
      if(u.innerWidth()>u.innerHeight()+.001f)throw new AssertionError("U oval");
    }
    float frameMargin=400*5f/70.66972f;
    VoiceReviewTrackGeometry wide=VoiceReviewTrackGeometry.calculate(100,200,260,200,70,2,400,frameMargin);
    near(wide.left,frameMargin);near(wide.right,400-frameMargin);near(wide.top,200-35+Math.min(6,70*.08f));near(wide.bottom,200+35-Math.min(6,70*.08f));
    VoiceReviewTrackGeometry halfway=VoiceReviewTrackGeometry.calculate(100,200,260,200,70,2,400,frameMargin,200,0.5f);
    near(halfway.left,(200-35+Math.min(6,70*.08f)+frameMargin)/2f);
    near(halfway.right,(200+35-Math.min(6,70*.08f)+400-frameMargin)/2f);
    VoiceReviewTrackGeometry start=VoiceReviewTrackGeometry.calculate(100,200,260,200,70,2,400,frameMargin,200,0f);
    near(start.left,200-35+Math.min(6,70*.08f));near(start.right,200+35-Math.min(6,70*.08f));
    VoiceReviewTrackGeometry end=VoiceReviewTrackGeometry.calculate(100,200,260,200,70,2,400,frameMargin,200,1f);
    near(end.left,wide.left);near(end.right,wide.right);
    System.out.println("Compact mouth sits 2.5 model mm above the restored eye-frame bottom; controls and visemes stay within bounds");
  }
}
