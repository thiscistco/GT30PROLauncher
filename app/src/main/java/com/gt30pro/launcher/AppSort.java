package com.gt30pro.launcher;
import java.text.Collator;
import java.util.Locale;
/** Frequency counts only launches through this launcher, then falls back to label and component. */
final class AppSort {
    static int compare(String a,String aid,long ac,String b,String bid,long bc,boolean frequent) {
        if(frequent && ac!=bc) return Long.compare(bc,ac);
        int byName=Collator.getInstance(new Locale("id","ID")).compare(a,b);
        return byName!=0?byName:aid.compareTo(bid);
    }
    static int compareFavorites(String a,String aid,boolean af,String b,String bid,boolean bf) {
        return compareFavorites(a,aid,af,0,b,bid,bf,0,false);
    }
    static int compareFavorites(String a,String aid,boolean af,long ac,String b,String bid,boolean bf,long bc,boolean frequent) {
        if(af!=bf) return af?-1:1;
        return compare(a,aid,ac,b,bid,bc,frequent);
    }
    private AppSort() {}
}
