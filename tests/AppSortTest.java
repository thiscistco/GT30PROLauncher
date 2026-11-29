package com.gt30pro.launcher;
public class AppSortTest {
    public static void main(String[] args) {
        if(AppSort.compare("Browser","p/b",0,"Kamera","p/k",10,false)>=0) throw new AssertionError("alphabetical ignores counts");
        if(AppSort.compare("Browser","p/b",0,"Kamera","p/k",10,true)<=0) throw new AssertionError("frequent first");
        if(AppSort.compare("Browser","p/b",3,"Kamera","p/k",3,true)>=0) throw new AssertionError("tie alphabetical");
        if(AppSort.compare("Sama","p/a",0,"Sama","p/b",0,true)>=0) throw new AssertionError("stable component tie");
        if(AppSort.compare("A","p/a",Long.MAX_VALUE,"Z","p/z",0,true)>=0) throw new AssertionError("large counts");
        System.out.println("App sorting: alphabetical, launcher frequency and stable ties OK");
    }
}
