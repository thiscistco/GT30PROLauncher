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
    VoiceReviewFaceGeometry base=VoiceReviewFaceGeometry.calculate(50,200,100,70,14,4,3);
    near(VoiceReviewFaceGeometry.progress(""),0f);
    near(VoiceReviewFaceGeometry.progress("12345678"),.05f);
    near(VoiceReviewFaceGeometry.progress("😀"),1f/160f);
    near(VoiceReviewFaceGeometry.progress(new String(new char[200]).replace('\0','x')),1f);
    VoiceReviewFaceGeometry half=VoiceReviewFaceGeometry.expand(base,214,350,28,25,8,.5f);
    VoiceReviewFaceGeometry max=VoiceReviewFaceGeometry.expand(base,214,350,28,25,8,1f);
    if(!(half.width>base.width && half.height>base.height && max.width>half.width && max.height>half.height))throw new AssertionError("growth");
    near(max.width,214);near(max.left+max.width/2,base.left+base.width/2);near(max.top,base.top);
    if(max.top+max.height>350-28 || max.top+max.height+8+25>350)throw new AssertionError("bounds");
    VoiceReviewFaceGeometry cramped=VoiceReviewFaceGeometry.expand(base,214,base.top+20,28,25,8,1);
    near(cramped.height,0);
    for(float p:new float[]{0,.35f,.5f,1}) {
      VoiceReviewFaceGeometry input=VoiceReviewFaceGeometry.expandInput(base,214,350,28,p);
      if(input.top+input.height>350-28+.001f || input.width>214+.001f)throw new AssertionError("input bounds");
      VoiceMouthGroupGeometry group=VoiceMouthGroupGeometry.calculate(input,400,true,.68f,.32f);
      if(group.innerLeft()<input.left || group.innerTop()<input.top
          || group.innerLeft()+group.innerWidth()>input.left+input.width+.001f
          || group.innerTop()+group.innerHeight()>input.top+input.height+.001f)throw new AssertionError("editor outside inner mouth");
      near(group.inset,Math.min(400f*2.5f/70.66972f,Math.min(input.width,input.height)/2f));
      near(group.innerLeft()-group.left,group.inset);near(group.innerTop()-group.top,group.inset);
      near(group.left+group.width-(group.innerLeft()+group.innerWidth()),group.inset);
      near(group.top+group.height-(group.innerTop()+group.innerHeight()),group.inset);
    }
    VoiceReviewFaceGeometry inputMax=VoiceReviewFaceGeometry.expandInput(base,214,350,28,1);
    near(inputMax.height,350-28-base.top);near(inputMax.width,214);
    VoiceReviewFaceGeometry inputCramped=VoiceReviewFaceGeometry.expandInput(base,214,base.top+20,28,1);
    near(inputCramped.height,0);
    for(float viewport:new float[]{240,400,720})for(float progress:new float[]{0,.3f,1}) {
      VoiceReviewFaceGeometry slot=VoiceReviewFaceGeometry.expand(base,214,350,28,25,8,progress);
      VoiceMouthGroupGeometry resting=VoiceMouthGroupGeometry.calculate(slot,viewport,false,.68f,.32f);
      VoiceMouthGroupGeometry yawning=VoiceMouthGroupGeometry.calculate(slot,viewport,false,.68f,.80f);
      near(resting.top,yawning.top);near(resting.left,yawning.left);near(resting.width,yawning.width);
      if(yawning.height<resting.height || yawning.top+yawning.height>slot.top+slot.height+.001f)throw new AssertionError("yawn must expand downward within bounds");
      for(char c:new char[]{'a','o','e','l','w','t','u','m','f'}) {
        VoiceMouthPose pose=VoiceMouthPose.forCharacter(c);
        VoiceMouthGroupGeometry g=VoiceMouthGroupGeometry.calculate(slot,viewport,false,pose.width,pose.height);
        if(g.width>slot.width+.001f || g.height>slot.height+.001f || g.innerWidth()<0 || g.innerHeight()<0)throw new AssertionError("viseme bounds");
        near(g.inset,Math.min(viewport*2.5f/70.66972f,Math.min(slot.width,slot.height)/2f));
        near(g.innerLeft()-g.left,g.inset);near(g.innerTop()-g.top,g.inset);
        near(g.left+g.width-g.innerLeft()-g.innerWidth(),g.inset);
        near(g.top+g.height-g.innerTop()-g.innerHeight(),g.inset);
      }
    }
    for(float viewport:new float[]{240,400,720})for(float progress:new float[]{0,.3f,1}) {
      VoiceReviewFaceGeometry slot=VoiceReviewFaceGeometry.expand(base,214,350,28,25,8,progress);
      VoiceMouthGroupGeometry[] phases=new VoiceMouthGroupGeometry[8];
      float[] times={0,.10f,.25f,.42f,.60f,.75f,.90f,1};
      for(int i=0;i<times.length;i++){
        phases[i]=VoiceMouthGroupGeometry.yawn(slot,viewport,times[i]);
        near(phases[i].top,slot.top);near(phases[i].left+phases[i].width/2,slot.left+slot.width/2);
        if(phases[i].top+phases[i].height>slot.top+slot.height+.001f)throw new AssertionError("yawn panel bound");
      }
      float gap=phases[0].inset;
      near(phases[0].width,Math.min(slot.width,slot.width*.68f+2*gap));near(phases[0].height,Math.min(slot.height,slot.height*.32f+2*gap));
      VoiceMouthGroupGeometry uShape=VoiceMouthGroupGeometry.calculate(slot,viewport,false,VoiceMouthPose.forCharacter('u'));
      VoiceMouthGroupGeometry oShape=VoiceMouthGroupGeometry.calculate(slot,viewport,false,VoiceMouthPose.forCharacter('o'));
      near(phases[1].width,uShape.width);near(phases[1].height,uShape.height);
      near(phases[2].width,oShape.width);near(phases[2].height,oShape.height);near(phases[2].innerWidth(),phases[2].innerHeight());
      near(phases[3].width,slot.width);near(phases[3].height,slot.height);
      near(phases[4].width,slot.width);near(phases[4].height,slot.height);
      near(phases[5].width,oShape.width);near(phases[5].height,oShape.height);
      near(phases[6].width,uShape.width);near(phases[6].height,uShape.height);
      near(phases[0].width,phases[7].width);near(phases[0].height,phases[7].height);
      VoiceMouthGroupGeometry fullStart=VoiceMouthGroupGeometry.yawn(slot,viewport,0,true),fullEnd=VoiceMouthGroupGeometry.yawn(slot,viewport,1,true);
      near(fullStart.width,slot.width);near(fullStart.height,slot.height);near(fullEnd.width,slot.width);near(fullEnd.height,slot.height);
      VoiceMouthGroupGeometry fullO=VoiceMouthGroupGeometry.yawn(slot,viewport,.25f,true);near(fullO.innerWidth(),fullO.innerHeight());
      VoiceMouthGroupGeometry o=VoiceMouthGroupGeometry.calculate(slot,viewport,false,VoiceMouthPose.forCharacter('o'));
      near(o.innerWidth(),o.innerHeight());near(o.innerTop(),slot.top+o.inset);
      VoiceMouthGroupGeometry a=VoiceMouthGroupGeometry.calculate(slot,viewport,false,VoiceMouthPose.forCharacter('a'));
      VoiceMouthGroupGeometry m=VoiceMouthGroupGeometry.calculate(slot,viewport,false,VoiceMouthPose.forCharacter('m'));
      VoiceMouthGroupGeometry idle=VoiceMouthGroupGeometry.idle(slot,viewport);near(m.width,idle.width);near(m.height,idle.height);
      near(a.innerTop(),m.innerTop());if(a.innerHeight()<m.innerHeight())throw new AssertionError("open down");
      VoiceMouthGroupGeometry u=VoiceMouthGroupGeometry.calculate(slot,viewport,false,VoiceMouthPose.forCharacter('u'));
      if(u.innerWidth()>u.innerHeight()+.001f)throw new AssertionError("U oval");
    }
    System.out.println("Round starting frame expands with controls and mouth remains inside readable bounds");
  }
}
