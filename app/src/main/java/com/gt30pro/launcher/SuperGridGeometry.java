package com.gt30pro.launcher;

/** Six equally spaced visible plates with per-column touch bounds covering the row. */
final class SuperGridGeometry {
    static final int COLUMNS=6;
    final int plate, rowHeight;
    final int[] left=new int[COLUMNS], start=new int[COLUMNS], width=new int[COLUMNS];
    SuperGridGeometry(int available, int target, float density) {
        available=Math.max(COLUMNS,available); target=Math.max(1,target);
        int size=Math.max(1,Math.min(target,available/COLUMNS));
        float headerInset=ClockShadowGeometry.inset(density,target,target);
        while(size>1 && available< COLUMNS*size+2*(headerInset-ClockShadowGeometry.inset(density,size,size))) size--;
        plate=size; rowHeight=Math.max(size,(available+COLUMNS-1)/COLUMNS);
        float ideal=headerInset-ClockShadowGeometry.inset(density,size,size);
        float margin=Math.max(0,Math.min(ideal,(available-COLUMNS*size)/2f));
        for(int i=0;i<COLUMNS;i++) left[i]=Math.round(margin+i*(available-size-2*margin)/(COLUMNS-1));
        for(int i=1;i<COLUMNS;i++) start[i]=Math.round((left[i-1]+size+left[i])/2f);
        for(int i=0;i<COLUMNS;i++) width[i]=(i==COLUMNS-1?available:start[i+1])-start[i];
    }
}
