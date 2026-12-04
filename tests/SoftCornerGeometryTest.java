package com.gt30pro.launcher;
public final class SoftCornerGeometryTest {
    private static void close(float value,float expected) { if(Math.abs(value-expected)>.001f) throw new AssertionError(value+" != "+expected); }
    public static void main(String[] args) {
        for(float density:new float[]{.75f,1f,1.5f,2f,3f,4f}) {
            for(float side:new float[]{0,8,16,24,32,48}) close(SoftCornerGeometry.radius(side*density,density),side*density*.25f);
            for(float side:new float[]{48,64,100,240,600}) close(SoftCornerGeometry.radius(side*density,density),12*density);
            // Each axis is measured independently; small/very narrow plates never over-round.
            close(SoftCornerGeometry.radius(24*density,density),6*density);
            close(SoftCornerGeometry.radius(120*density,density),12*density);
            close(SoftCornerGeometry.radius(-1,density),0);
        }
        System.out.println("Proportional, bounded corner geometry across sizes and densities OK");
    }
}
