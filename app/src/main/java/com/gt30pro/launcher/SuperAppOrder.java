package com.gt30pro.launcher;
import java.text.Collator;
/** Frequency first when selected; all ties deterministic and alphabetical. */
final class SuperAppOrder {
    static int compare(Collator collator,boolean frequent,String a,String aid,long ac,String b,String bid,long bc) {
        if(frequent) { int count=Long.compare(Math.max(0,bc),Math.max(0,ac)); if(count!=0)return count; }
        int name=collator.compare(a,b); return name!=0?name:aid.compareTo(bid);
    }
    private SuperAppOrder() {}
}
