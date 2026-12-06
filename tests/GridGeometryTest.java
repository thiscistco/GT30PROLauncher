package com.gt30pro.launcher;

import java.util.Arrays;
import java.util.List;
import java.util.ArrayList;

/** Shared grid geometry for the Super App module grid and the App Drawer. */
public final class GridGeometryTest {
    private static void ok(boolean value,String message){if(!value)throw new AssertionError(message);}

    private static android.util.DisplayMetrics metrics(float density,float xdpi) {
        android.util.DisplayMetrics m=new android.util.DisplayMetrics(); m.density=density; m.xdpi=xdpi; return m;
    }

    public static void main(String[] args) {
        // Constants and clamps
        ok(GridGeometry.GAP_MM==5f,"5 mm gap");
        ok(GridGeometry.COLUMNS_MIN==5 && GridGeometry.COLUMNS_MAX==8 && GridGeometry.COLUMNS_DEFAULT==6,"columns 5-8 default 6");
        ok(GridGeometry.ROWS_MIN==7 && GridGeometry.ROWS_MAX==12 && GridGeometry.ROWS_DEFAULT==9,"rows 7-12 default 9");
        ok(GridGeometry.clampColumns(1)==5 && GridGeometry.clampColumns(6)==6 && GridGeometry.clampColumns(99)==8,"column clamp");
        ok(GridGeometry.clampRows(1)==7 && GridGeometry.clampRows(9)==9 && GridGeometry.clampRows(99)==12,"row clamp");
        // 5 mm gap resolves to physical pixels
        android.util.DisplayMetrics physical=metrics(2f,320f); // 320 px per inch -> 63 px per 5 mm
        ok(Math.abs(GridGeometry.gapPx(physical)-5f*320f/25.4f)<.01f,"gap uses xdpi");
        ok(Math.abs(GridGeometry.edgePx(physical)-5f*320f/25.4f)<.01f,"edge uses xdpi");
        ok(GridGeometry.EDGE_MM==5f && GridGeometry.EDGE_MM==GridGeometry.GAP_MM,"edge is 5 mm like the gap");
        // Plate fills width, gap honored, block centered
        for(int columns=GridGeometry.COLUMNS_MIN;columns<=GridGeometry.COLUMNS_MAX;columns++)for(int rows=GridGeometry.ROWS_MIN;rows<=GridGeometry.ROWS_MAX;rows++){
            GridGeometry.Placement p=GridGeometry.place(720,1280,columns,rows,physical);
            ok(p.columns==columns && p.rows==rows,"counts honored "+columns+"x"+rows);
            int gap=Math.round(GridGeometry.gapPx(physical));
            ok(p.gap==gap,"gap rounded");
            int pad=GridGeometry.shadowPadPx(physical);
            int expected=Math.max(1,Math.min((720-(columns-1)*gap)/columns,(1280-(rows-1)*gap)/rows));
            ok(p.plate==expected,"plate fits the full area, not the shadow pad");
            ok(columns*p.plate+(columns-1)*p.gap==p.blockWidth,"block width exact");
            ok(rows*p.plate+(rows-1)*p.gap==p.blockHeight,"block height exact");
            ok(p.left==(720-p.blockWidth)/2-p.pad,"horizontal center when the height binds");
            ok(p.top==-p.pad,"top anchored: shadow pad extends above the plates");
            ok(p.originX(0)+p.left==(720-p.blockWidth)/2 && p.originY(0)+p.top==0,"plates pinned to the area anchors");
            ok(p.originX(0)==p.pad && p.originX(columns-1)+p.plate<=p.pad+p.blockWidth,"origins inside block");
            ok(p.cellIndex(columns-1,rows-1)==rows*columns-1,"last cell index");
            ok(p.cellCount()==columns*rows,"cell count");
        }
        // Cell lookup round-trips plate centers
        GridGeometry.Placement p=GridGeometry.place(720,1280,6,9,physical);
        for(int cell=0;cell<p.cellCount();cell++) {
            int col=cell%p.columns,row=cell/p.columns;
            float cx=p.originX(col)+p.plate/2f, cy=p.originY(row)+p.plate/2f;
            ok(p.cellColumn(cx)==col && p.cellRow(cy)==row,"cell round-trip "+cell);
            ok(p.cellIndex(p.cellColumn(cx),p.cellRow(cy))==cell,"cell index round-trip "+cell);
        }
        // Edge centers clamp to edge cells
        ok(p.cellColumn(-500)==0 && p.cellColumn(99999)==p.columns-1,"column clamp at edges");
        ok(p.cellRow(-500)==0 && p.cellRow(99999)==p.rows-1,"row clamp at edges");
        // Shadow pad reserved on every side without moving the plates
        ok(p.pad==GridGeometry.shadowPadPx(physical),"pad reserved");
        ok(p.width==p.blockWidth+2*p.pad && p.height==p.blockHeight+2*p.pad,"placement extends shadow room");
        // ModuleCells persistence round-trips and repairs
        List<String> modules=Arrays.asList("clock","calendar","weather","timetable","notes","farm");
        int[] cells=ModuleCells.resolve(null,modules,54);
        ok(cells.length==54,"cell array sized");
        for(int i=0;i<modules.size();i++)ok(cells[i]==i,"default order fills lowest cells");
        int[] moved=ModuleCells.move(cells,0,13);
        ok(moved[13]==0 && moved[0]==-1,"move to empty cell");
        int[] swapped=ModuleCells.move(cells,0,1);
        ok(swapped[1]==0 && swapped[0]==1,"move swaps occupant");
        String saved=ModuleCells.serialize(swapped,modules);
        int[] restored=ModuleCells.resolve(saved,modules,54);
        ok(restored[1]==0 && restored[0]==1,"serialize round-trip");
        int[] damaged=ModuleCells.resolve("farm:2,clock:2,zzz:1,weather:99",modules,54);
        ok(damaged[2]>=0,"duplicate cells resolved");
        for(int i=0;i<modules.size();i++) {
            boolean found=false; for(int cell : damaged) if(cell==i) found=true;
            ok(found,"all modules placed after damage repair");
        }
        int[] shrunk=ModuleCells.resolve(saved,modules,6*7);
        ok(shrunk.length==42,"shrunk grid re-resolved");
        System.out.println("Grid geometry, cells persistence and module placement OK");
    }
}
