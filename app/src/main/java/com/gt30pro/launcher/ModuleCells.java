package com.gt30pro.launcher;

import java.util.Arrays;
import java.util.List;

/**
 * Sparse, persisted positions of module tiles in the Super App grid.
 *
 * Saved as "id:cell,id:cell" where cell = row * columns + column. Unknown ids,
 * duplicate cells and out-of-range cells are discarded; modules missing from
 * the saved string are placed on the lowest free cells in the default order.
 * This keeps every assignment valid when the grid dimensions change.
 */
final class ModuleCells {
    private ModuleCells() { }

    /** Resolve the saved positions into a cell -> module index array (-1 = empty). */
    static int[] resolve(String saved, List<String> modules, int cellCount) {
        int count=Math.max(1, cellCount);
        int[] cells=new int[count];
        Arrays.fill(cells, -1);
        if(saved!=null && !saved.isEmpty()) {
            for(String part : saved.split(",")) {
                int split=part.indexOf(':');
                if(split<=0 || split==part.length()-1) continue;
                String id=part.substring(0, split);
                int module=modules.indexOf(id);
                if(module<0) continue;
                Integer cell=parse(part.substring(split + 1));
                if(cell==null || cell<0 || cell>=count || cells[cell]!=-1) continue;
                cells[cell]=module;
            }
        }
        boolean[] placed=new boolean[modules.size()];
        for(int cell : cells) if(cell>=0) placed[cell]=true;
        for(int module=0; module<modules.size(); module++) {
            if(placed[module]) continue;
            for(int cell=0; cell<count; cell++) if(cells[cell]==-1) { cells[cell]=module; placed[module]=true; break; }
            if(!placed[module]) break; // more modules than cells: leave them unplaced
        }
        return cells;
    }

    /** Serialize a cell assignment back to the persisted format. */
    static String serialize(int[] cells, List<String> modules) {
        if(cells==null) return "";
        StringBuilder out=new StringBuilder();
        for(int cell=0; cell<cells.length; cell++) {
            int module=cells[cell];
            if(module<0 || module>=modules.size()) continue;
            if(out.length()>0) out.append(',');
            out.append(modules.get(module)).append(':').append(cell);
        }
        return out.toString();
    }

    /** Move moduleIndex to targetCell, swapping with the occupant when needed. */
    static int[] move(int[] cells, int moduleIndex, int targetCell) {
        int[] next=cells.clone();
        int source=-1;
        for(int cell=0; cell<next.length; cell++) if(next[cell]==moduleIndex) { source=cell; break; }
        if(targetCell<0 || targetCell>=next.length || source==targetCell) return next;
        int occupant=next[targetCell];
        if(source>=0) next[source]=occupant;
        next[targetCell]=moduleIndex;
        return next;
    }

    private static Integer parse(String value) {
        try { return Integer.valueOf(value.trim()); }
        catch(NumberFormatException e) { return null; }
    }
}
