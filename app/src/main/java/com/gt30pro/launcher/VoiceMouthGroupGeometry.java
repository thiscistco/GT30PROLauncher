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
    /** Restore the pre-v373 idle frame dimensions exactly. */
    static VoiceMouthGroupGeometry idle(VoiceReviewFaceGeometry slot,float viewportWidth){
        float gap=Math.max(0f,Math.min(viewportWidth*2.5f/70.66972f,Math.min(slot.width,slot.height)/2f));
        float w=Math.min(slot.width,slot.width*.68f+2*gap),h=Math.min(slot.height,slot.height*.32f+2*gap);
        return new VoiceMouthGroupGeometry(slot.left+(slot.width-w)/2f,slot.top,w,h,gap);
    }
    /** Silent approximation of h-o-aaaa-m, all frames remain top-anchored. */
    static VoiceMouthGroupGeometry yawn(VoiceReviewFaceGeometry slot,float viewportWidth,float progress){return yawn(slot,viewportWidth,progress,false);}
    static VoiceMouthGroupGeometry yawn(VoiceReviewFaceGeometry slot,float viewportWidth,float progress,boolean fullRest){
        float[] times={0f,.10f,.26f,.48f,.70f,.90f,1f};
        VoiceMouthGroupGeometry rest=fullRest?calculate(slot,viewportWidth,true,.68f,.32f):idle(slot,viewportWidth), h=calculate(slot,viewportWidth,false,VoiceMouthPose.forCharacter('h')),
            o=calculate(slot,viewportWidth,false,VoiceMouthPose.forCharacter('o')), a=calculate(slot,viewportWidth,false,VoiceMouthPose.forCharacter('a')),
            m=calculate(slot,viewportWidth,false,VoiceMouthPose.forCharacter('m'));
        VoiceMouthGroupGeometry[] frames={rest,h,o,a,a,m,rest};
        float p=Math.max(0f,Math.min(1f,progress));int i=0;
        while(i<times.length-2 && p>times[i+1])i++;
        float t=(p-times[i])/(times[i+1]-times[i]);
        float w=frames[i].width+(frames[i+1].width-frames[i].width)*t;
        float height=frames[i].height+(frames[i+1].height-frames[i].height)*t;
        return new VoiceMouthGroupGeometry(slot.left+(slot.width-w)/2f,slot.top,w,height,rest.inset);
    }
    float innerLeft(){return left+inset;}
    float innerTop(){return top+inset;}
    float innerWidth(){return Math.max(0f,width-2*inset);}
    float innerHeight(){return Math.max(0f,height-2*inset);}
}
