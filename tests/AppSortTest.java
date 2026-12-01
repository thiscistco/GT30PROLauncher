package com.gt30pro.launcher;
public class AppSortTest {
    public static void main(String[] args) {
        if(AppSort.compare("Browser","p/b",0,"Kamera","p/k",10,false)>=0) throw new AssertionError("alphabetical ignores counts");
        if(AppSort.compare("Browser","p/b",0,"Kamera","p/k",10,true)<=0) throw new AssertionError("frequent first");
        if(AppSort.compare("Browser","p/b",3,"Kamera","p/k",3,true)>=0) throw new AssertionError("tie alphabetical");
        if(AppSort.compare("Sama","p/a",0,"Sama","p/b",0,true)>=0) throw new AssertionError("stable component tie");
        if(AppSort.compare("A","p/a",Long.MAX_VALUE,"Z","p/z",0,true)>=0) throw new AssertionError("large counts");
        if(AppSort.compareFavorites("Z","p/z",true,"A","p/a",false)>=0) throw new AssertionError("favorite first");
        if(AppSort.compareFavorites("A","p/a",true,"Z","p/z",true)>=0) throw new AssertionError("favorites alphabetical");
        if(AppSort.compareFavorites("A","p/a",false,"Z","p/z",false)>=0) throw new AssertionError("others alphabetical");
        if(AppSort.compareFavorites("same","p/a",true,"same","p/b",true)>=0) throw new AssertionError("favorite stable tie");
        if(AppSort.compareFavorites("A","p/a",true,0,"Z","p/z",true,10,true)<=0) throw new AssertionError("frequency inside favorite group");
        if(AppSort.compareFavorites("Z","p/z",true,0,"A","p/a",false,10,true)>=0) throw new AssertionError("favorite group before frequency");
        System.out.println("App sorting: alphabetical, launcher frequency and stable ties OK");
    }
}
