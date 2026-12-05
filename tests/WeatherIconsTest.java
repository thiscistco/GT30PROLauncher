package com.gt30pro.launcher;
public class WeatherIconsTest {
    private static void check(boolean value) { if (!value) throw new AssertionError(); }
    private static void kind(String expected,int code,boolean day) { check(expected.equals(WeatherIcons.kindFor(code,day))); }
    public static void main(String[] args) {
        kind("unknown",-1,true);
        kind("sun",0,true);
        kind("moon",0,false);
        kind("moon",1,false);
        kind("cloud",3,true);
        kind("fog",45,true);
        kind("fog",48,true);
        kind("rain",61,true);
        kind("snow",71,true);
        kind("snow",85,true);
        kind("storm",95,true);
        check(WeatherIcons.description(0,true).equals("Cerah"));
        check(WeatherIcons.description(0,false).equals("Cerah malam"));
        System.out.println("Android rounded-line weather mapping: OK");
    }
}
