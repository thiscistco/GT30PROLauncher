package com.gt30pro.launcher;

public class ClockMarkerGeometryTest {
    private static void close(double actual, double expected) { if(Math.abs(actual-expected)>0.0001) throw new AssertionError(actual+" != "+expected); }
    public static void main(String[] args) {
        close(ClockMarkerGeometry.hourDegrees(0,0,0),0); close(ClockMarkerGeometry.minuteDegrees(0,0),0); close(ClockMarkerGeometry.secondDegrees(0),0);
        close(ClockMarkerGeometry.hourDegrees(3,15,30),97.75); close(ClockMarkerGeometry.minuteDegrees(15,30),93); close(ClockMarkerGeometry.secondDegrees(30),180);
        close(ClockMarkerGeometry.hourDegrees(15,15,30),97.75); close(ClockMarkerGeometry.hourDegrees(999,59,59),119.9916666667);
        close(ClockMarkerGeometry.minuteDegrees(59,59),359.9); close(ClockMarkerGeometry.secondDegrees(59),354);
        close(ClockMarkerGeometry.edge(76,100,0),76); close(ClockMarkerGeometry.edge(76,100,1),84); close(ClockMarkerGeometry.edge(76,100,2),92); close(ClockMarkerGeometry.edge(76,100,3),100);
        System.out.println("Marker angles and equal radial thirds OK");
    }
}
