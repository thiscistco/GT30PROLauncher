package com.gt30pro.launcher;

/** Shared drawer grid: five columns and seven rows maximum, fewer when narrow/short. */
final class DrawerGridGeometry {
    static int columns(int available,int column,int gap){
        if(available<=0)return 1;
        int width=Math.max(1,column),spacing=Math.max(0,gap);
        return Math.max(1,Math.min(5,(available+spacing)/(width+spacing)));
    }
    static int rows(int available,int rowHeight,int gap){return Math.max(1,Math.min(7,(Math.max(0,available)+Math.max(0,gap))/(Math.max(1,rowHeight)+Math.max(0,gap))));}
    private DrawerGridGeometry(){}
}
