package com.gt30pro.launcher;
public final class VoiceMouthPoseTest {
    static void same(char a,char b){VoiceMouthPose x=VoiceMouthPose.forCharacter(a),y=VoiceMouthPose.forCharacter(b);if(x.width!=y.width || x.height!=y.height)throw new AssertionError(a+" and "+b);}
    public static void main(String[] args){
        for(char c:new char[]{'A','O','E','L','N','W','R','T','S','U','Q','M','B','P','F','V',' '}){
            VoiceMouthPose p=VoiceMouthPose.forCharacter(c);if(p.width<=0 || p.width>1 || p.height<=0 || p.height>1)throw new AssertionError("bounds "+c);
            same(c,Character.toLowerCase(c));
        }
        same('l','n');same('w','r');same('t','s');same('u','q');same('m','b');same('b','p');same('f','v');
        if(VoiceMouthPose.forCharacter('m').height>=VoiceMouthPose.forCharacter('a').height)throw new AssertionError("closed lips");
        if(VoiceMouthPose.forCharacter('o').width==VoiceMouthPose.forCharacter('u').width)throw new AssertionError("distinct rounded shapes");
        System.out.println("Approximate viseme groups and dimensions OK");
    }
}
