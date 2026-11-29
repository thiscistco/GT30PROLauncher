package com.gt30pro.launcher;
public final class CityScrollGeometryTest {
    private static void near(float actual,float expected) { if(Math.abs(actual-expected)>.02f) throw new AssertionError(actual+" != "+expected); }
    public static void main(String[] args) {
        int max=CityScrollGeometry.maxScroll(1000,200);
        if(max!=800) throw new AssertionError("scroll range");
        float thumb=CityScrollGeometry.thumbSize(1000,200,200,32);
        near(thumb,40); near(CityScrollGeometry.thumbOffset(0,max,200,thumb),0);
        near(CityScrollGeometry.thumbOffset(400,max,200,thumb),80); near(CityScrollGeometry.thumbOffset(800,max,200,thumb),160);
        if(CityScrollGeometry.scrollForOffset(80,max,200,thumb)!=400 || CityScrollGeometry.scrollForOffset(200,max,200,thumb)!=800 || CityScrollGeometry.scrollForOffset(-10,max,200,thumb)!=0) throw new AssertionError("drag mapping");
        near(CityScrollGeometry.thumbSize(10000,100,100,32),32);
        near(CityScrollGeometry.thumbSize(100,200,100,32),100);
        near(CityScrollGeometry.thumbSize(100,200,0,32),0);
        if(CityScrollGeometry.scrollForOffset(5,0,100,100)!=0) throw new AssertionError("unscrollable");
        for(int view:new int[]{10,60,200,800}) for(int content:new int[]{0,50,500,2000}) {
            int range=CityScrollGeometry.maxScroll(content,view); float h=CityScrollGeometry.thumbSize(content,view,view,32);
            if(h<0 || h>view) throw new AssertionError("thumb bound");
            if(range>0 && h<view) {
                for(int y:new int[]{0,range/2,range}) {
                    float position=CityScrollGeometry.thumbOffset(y,range,view,h);
                    if(Math.abs(CityScrollGeometry.scrollForOffset(position,range,view,h)-y)>1) throw new AssertionError("drag roundtrip");
                }
            }
        }
        System.out.println("City scrollbar: sizing, bounds, drag, scrolling and tiny viewport OK");
    }
}
