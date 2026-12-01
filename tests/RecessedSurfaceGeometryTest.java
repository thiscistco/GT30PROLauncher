package com.gt30pro.launcher;
public class RecessedSurfaceGeometryTest {
    private static void check(boolean ok,String message) { if(!ok) throw new AssertionError(message); }
    public static void main(String[] args) {
        for(float density:new float[]{.75f,1f,1.5f,2f,3f,4f})
            for(float width:new float[]{4f,12f,16f,24f,40f,48f,56f,200f})
                for(float height:new float[]{4f,12f,16f,24f,40f,48f,56f,200f}) {
                    float w=width*density,h=height*density;
                    float depth=RecessedSurfaceGeometry.depth(density,w,h);
                    check(depth>0 && depth<=4f*density && depth<=Math.min(w,h)*.20f+.001f,"bounded edge gradient");
                    check(2*depth<Math.min(w,h),"center is untouched");
                }
        check(RecessedSurfaceGeometry.depth(1,0,12)==0,"empty plate");
        check(RecessedSurfaceGeometry.depth(1,40,40)==4,"normal plate edge depth");
        int light=RecessedSurfaceGeometry.shadow(false),dark=RecessedSurfaceGeometry.shadow(true);
        check((light>>>24)>=0x80 && (dark>>>24)>=0xB0,"strong dark inner shadow");
        check((RecessedSurfaceGeometry.highlight(false)>>>24)>=0xD0 && (RecessedSurfaceGeometry.highlight(true)>>>24)>=0x80,"visible inner highlight");
        System.out.println("Recessed inner shading stays inside small/large plates in both themes, with an unobscured center");
    }
}
