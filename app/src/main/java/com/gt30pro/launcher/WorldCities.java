package com.gt30pro.launcher;

/** Persistent city indices, independent of display order and without a selection cap. */
final class WorldCities {
    static boolean[] parse(String saved, int cityCount) {
        boolean[] selected=new boolean[Math.max(0,cityCount)];
        if(saved==null) return selected;
        for(String value : saved.split(",")) try {
            int index=Integer.parseInt(value.trim());
            if(index>=0 && index<selected.length) selected[index]=true;
        } catch(NumberFormatException ignored) { }
        return selected;
    }
    static String serialize(boolean[] selected) {
        StringBuilder result=new StringBuilder();
        for(int i=0;i<selected.length;i++) if(selected[i]) { if(result.length()>0) result.append(','); result.append(i); }
        return result.toString();
    }
    private WorldCities() {}
}
