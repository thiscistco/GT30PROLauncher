package com.gt30pro.launcher;

/** Exact rendered mouth bounds in the common parent coordinate space. */
final class VoiceMouthPlacement {
    final float left,top,width,height,insetX,insetY;
    VoiceMouthPlacement(VoiceMouthGroupGeometry group,float textBottom,float scale){
        float s=Math.max(0f,Math.min(1f,scale));
        left=group.left;top=textBottom+(group.top-textBottom)*s;
        width=group.width;height=group.height*s;insetX=group.inset;insetY=group.inset*s;
    }
    int innerLeft(){return (int)Math.ceil(left+insetX);}
    int innerTop(){return (int)Math.ceil(top+insetY);}
    int innerRight(){return (int)Math.floor(left+width-insetX);}
    int innerBottom(){return (int)Math.floor(top+height-insetY);}
    int innerWidth(){return Math.max(0,innerRight()-innerLeft());}
    int innerHeight(){return Math.max(0,innerBottom()-innerTop());}
}
