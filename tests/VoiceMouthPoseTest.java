package com.gt30pro.launcher;
public final class VoiceMouthPoseTest {
    static void same(char a,char b){VoiceMouthPose x=VoiceMouthPose.forCharacter(a),y=VoiceMouthPose.forCharacter(b);if(x.width!=y.width || x.height!=y.height || x.aspect!=y.aspect)throw new AssertionError(a+" and "+b);}
    public static void main(String[] args){
        for(char c='A';c<='Z';c++){
            VoiceMouthPose p=VoiceMouthPose.forCharacter(c);if(p.width<=0 || p.width>1 || p.height<=0 || p.height>1)throw new AssertionError("bounds "+c);
            same(c,Character.toLowerCase(c));
        }
        same('c','j');same('j','x');same('g','k');same('k','h');same('d','z');same('s','z');same('l','n');same('w','r');same('t','s');same('u','q');same('m','b');same('b','p');same('f','v');
        if(VoiceMouthPose.forCharacter('m').height>=VoiceMouthPose.forCharacter('a').height)throw new AssertionError("closed lips");
        if(VoiceMouthPose.forCharacter('o').width==VoiceMouthPose.forCharacter('u').width)throw new AssertionError("distinct rounded shapes");
        if(VoiceMouthPose.forCharacter('o').aspect!=1f || VoiceMouthPose.forCharacter('u').aspect>=1f)throw new AssertionError("O circle and U oval");
        if(VoiceMouthPose.rest().width!=VoiceMouthPose.forCharacter('m').width || VoiceMouthPose.rest().height!=VoiceMouthPose.forCharacter('m').height)throw new AssertionError("idle = closed lips");
        if(VoiceMouthPose.forCharacter(' ').height!=VoiceMouthPose.forCharacter('m').height)throw new AssertionError("pause closes lips");
        VoiceMouthPose r=VoiceMouthPose.yawn(0),down=VoiceMouthPose.yawn(.25f),wide=VoiceMouthPose.yawn(.55f),deep=VoiceMouthPose.yawn(.8f),end=VoiceMouthPose.yawn(1);
        if(Math.abs(down.width-r.width)>.0001f || down.height<=r.height || wide.width<=down.width || Math.abs(wide.height-down.height)>.0001f || Math.abs(deep.width-wide.width)>.0001f || deep.height<=wide.height || Math.abs(end.width-r.width)>.0001f || Math.abs(end.height-r.height)>.0001f)throw new AssertionError("yawn phases");
        System.out.println("Approximate viseme groups and dimensions OK");
    }
}
