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
        float w=full?slot.width:Math.min(slot.width,Math.max(0f,slot.width*lipWidth+2*gap));
        float h=full?slot.height:Math.min(slot.height,Math.max(0f,slot.height*lipHeight+2*gap));
        gap=Math.min(gap,Math.min(w,h)/2f);
        return new VoiceMouthGroupGeometry(slot.left+(slot.width-w)/2f,slot.top,w,h,gap);
    }
    float innerLeft(){return left+inset;}
    float innerTop(){return top+inset;}
    float innerWidth(){return Math.max(0f,width-2*inset);}
    float innerHeight(){return Math.max(0f,height-2*inset);}
}
