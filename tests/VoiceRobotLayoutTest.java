package com.gt30pro.launcher;
public final class VoiceRobotLayoutTest {
    public static void main(String[] args) {
        for(float density:new float[]{.75f,1f,1.25f,2f,2.75f,3f})for(float scale:new float[]{.8f,1f,1.1f})for(int dpWidth:new int[]{320,360,600}) {
            int w=Math.round(dpWidth*density),h=Math.round(760*density),size=Math.round(76*density*scale);
            int pw=size+Math.round(8*density),ph=3*size+Math.round(16*density),gap=Math.round(8*density);
            for(int x:new int[]{gap,(w-size)/2,w-size-gap})for(int y:new int[]{gap,h/2-size/2,h-size-gap}) {
                VoiceReviewLayout p=VoiceReviewLayout.calculate(w,h,x,y,size,pw,ph,size,gap,pw+Math.round(60*density));
                VoiceRobotLayout r=VoiceRobotLayout.calculate(w,h,p.textLeft,p.textTop,p.textWidth,p.textHeight,density);
                if(r.left<0 || r.top<0 || r.left+r.width>w || r.top+r.height>h)throw new AssertionError("outside window");
                if(r.height>0 && !(r.top+r.height<=p.textTop || r.top>=p.textTop+p.textHeight))throw new AssertionError("overlapping text");
                int wanted=Math.round(Math.min(Math.round(180*density),w)*391f/480f);
                if(p.textTop-gap>=wanted && r.below)throw new AssertionError("must prefer above when it fits");
                if(p.textTop-gap<wanted && h-p.textTop-p.textHeight-gap>=wanted && !r.below)throw new AssertionError("fallback below");
            }
        }
        VoiceRobotLayout cramped=VoiceRobotLayout.calculate(320,300,0,90,260,130,1f);
        if(cramped.height>82 || cramped.height<=0)throw new AssertionError("shrink to available space");
        System.out.println("Robot floats outside the panel, falls back below and shrinks on constrained screens");
    }
}
