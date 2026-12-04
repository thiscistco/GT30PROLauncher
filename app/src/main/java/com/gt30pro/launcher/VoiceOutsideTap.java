package com.gt30pro.launcher;
/** A captured outside gesture only cancels on a single stationary tap. */
final class VoiceOutsideTap {
    private float x,y,slop;
    private int pointer;
    private boolean captured,moved;
    void begin(float x,float y,int pointer,float slop){this.x=x;this.y=y;this.pointer=pointer;this.slop=slop;captured=true;moved=false;}
    boolean captured(){return captured;}
    void observe(float x,float y,boolean multi){if(multi || !VoiceMouthHitGeometry.tap(x-this.x,y-this.y,slop))moved=true;}
    boolean finish(float x,float y,int pointer,boolean sameSession,boolean inside){
        observe(x,y,false);boolean cancel=captured && !moved && this.pointer==pointer && sameSession && !inside;clear();return cancel;
    }
    void clear(){captured=false;moved=false;}
}
