package com.gt30pro.launcher;
public class VoicePanelGeometryTest {
    public static void main(String[] args) {
        for(int width:new int[]{240,320,480,720,1080}) for(int density:new int[]{1,2,3}) {
            int size=56*density, margin=24*density, buttonLeft=width-margin-size;
            if(buttonLeft<48*density) continue;
            int right=buttonLeft-12*density;
            int left=VoicePanelGeometry.left(width,buttonLeft,size,4*density,4*density,right,48*density);
            if(right-left>=48*density && right-48*density>=margin && left!=margin) throw new AssertionError("non-symmetric margins");
            if(left<0 || left>right) throw new AssertionError("invalid box");
        }
        int left=VoicePanelGeometry.left(320,130,48,0,4,112,48);
        if(left!=64) throw new AssertionError("centered home control needs usable textbox");
        if(VoicePanelGeometry.left(100,45,48,0,4,5,48)!=0) throw new AssertionError("narrow clamp");
        System.out.println("Voice textbox: symmetric drawn margins and constrained fallback OK");
    }
}
