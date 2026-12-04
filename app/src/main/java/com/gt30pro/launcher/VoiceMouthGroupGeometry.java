package com.gt30pro.launcher;

/** Two concentric switch tracks: the inner black track defines the lip shape. */
final class VoiceMouthGroupGeometry {
    final float left,top,width,height,inset;
    private VoiceMouthGroupGeometry(float left,float top,float width,float height,float inset){
        this.left=left;this.top=top;this.width=width;this.height=height;this.inset=inset;
    }
    static VoiceMouthGroupGeometry calculate(VoiceReviewFaceGeometry slot,float viewportWidth,boolean full,float lipWidth,float lipHeight){
        // Preserve 2.5 model millimetres whenever both dimensions can fit it.
        float gap=Math.max(0f,Math.min(viewportWidth*2.5f/70.66972f,Math.min(slot.width,slot.height)/2f));
        float availableW=Math.max(0f,slot.width-2*gap),availableH=Math.max(0f,slot.height-2*gap);
        float w=full?slot.width:2*gap+availableW*Math.max(0f,Math.min(1f,lipWidth));
        float h=full?slot.height:2*gap+availableH*Math.max(0f,Math.min(1f,lipHeight));
        gap=Math.min(gap,Math.min(w,h)/2f);
        return new VoiceMouthGroupGeometry(slot.left+(slot.width-w)/2f,slot.top,w,h,gap);
    }
    static VoiceMouthGroupGeometry calculate(VoiceReviewFaceGeometry slot,float viewportWidth,boolean full,VoiceMouthPose pose){
        if(full || pose.aspect<=0f)return calculate(slot,viewportWidth,full,pose.width,pose.height);
        float gap=Math.max(0f,Math.min(viewportWidth*2.5f/70.66972f,Math.min(slot.width,slot.height)/2f));
        float availableW=Math.max(0f,slot.width-2*gap),availableH=Math.max(0f,slot.height-2*gap);
        float innerH=Math.min(availableH*pose.height,availableW/pose.aspect);
        float w=innerH*pose.aspect+2*gap,h=innerH+2*gap;
        return new VoiceMouthGroupGeometry(slot.left+(slot.width-w)/2f,slot.top,w,h,gap);
    }
    float innerLeft(){return left+inset;}
    float innerTop(){return top+inset;}
    float innerWidth(){return Math.max(0f,width-2*inset);}
    float innerHeight(){return Math.max(0f,height-2*inset);}
}
