package com.gt30pro.launcher;

/** Shared drawer grid: five columns and seven rows maximum, fewer when narrow/short. */
final class DrawerGridGeometry {
    /** Equal grid gap and per-side item padding for app buttons, at Medium scale. */
    static final float ITEM_GAP_DP=6f;
    static final float ITEM_PADDING_DP=4f;
    static int columns(int available,int column,int gap){
        if(available<=0)return 1;
        int width=Math.max(1,column),spacing=Math.max(0,gap);
        return Math.max(1,Math.min(5,(available+spacing)/(width+spacing)));
    }
    static int rows(int available,int rowHeight,int gap){return Math.max(1,Math.min(7,(Math.max(0,available)+Math.max(0,gap))/(Math.max(1,rowHeight)+Math.max(0,gap))));}
    /** Match the visible vertical plate gap to the horizontal gap after the
     * grid stretches its columns to fill the available width. Item padding is
     * part of the visible gap on both axes, so only the grid's own spacing is
     * corrected here. */
    static int matchingVerticalGap(int available,int columns,int plate,int itemPadding,int horizontalGap){
        int gap=Math.max(0,horizontalGap),padding=Math.max(0,itemPadding);
        if(columns<=1)return gap;
        int width=Math.max(0,available),columnWidth=(width-gap*(columns-1))/columns;
        int horizontalPlateGap=Math.max(0,columnWidth-Math.max(0,plate)+gap);
        return Math.max(0,horizontalPlateGap-2*padding);
    }
    private DrawerGridGeometry(){}
}
