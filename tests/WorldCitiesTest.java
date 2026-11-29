package com.gt30pro.launcher;

public final class WorldCitiesTest {
    private static void check(boolean value,String label) { if(!value) throw new AssertionError(label); }
    public static void main(String[] args) {
        boolean[] saved=WorldCities.parse("0,3,4,7,9,10,11",12);
        for(int i : new int[]{0,3,4,7,9,10,11}) check(saved[i],"keep previously stored city "+i);
        check(WorldCities.serialize(saved).equals("0,3,4,7,9,10,11"),"stable saved indices");
        boolean[] all=WorldCities.parse("0,1,2,3,4,5,6,7,8,9,10,11",12);
        for(boolean on:all) check(on,"all cities can be selected");
        check(WorldCities.serialize(all).equals("0,1,2,3,4,5,6,7,8,9,10,11"),"all cities saved");
        check(WorldCities.serialize(WorldCities.parse(" -1, 2,2, 11,12,foo,99999999999999,,",12)).equals("2,11"),"invalid and duplicate indices");
        check(WorldCities.serialize(WorldCities.parse("",12)).isEmpty(),"no selections");
        check(WorldCities.serialize(WorldCities.parse(null,12)).isEmpty(),"null selection");
        for(int mask=0;mask<4096;mask++) { boolean[] x=new boolean[12];for(int j=0;j<12;j++)x[j]=(mask&(1<<j))!=0; boolean[] y=WorldCities.parse(WorldCities.serialize(x),12);for(int j=0;j<12;j++)check(x[j]==y[j],"round trip "+mask); }
        System.out.println("World cities: unlimited selection, old stored indices, invalid data and all round trips OK");
    }
}
