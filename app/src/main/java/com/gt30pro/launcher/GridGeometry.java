package com.gt30pro.launcher;

import android.util.DisplayMetrics;
import android.util.TypedValue;

/**
 * Fitted grid shared by the Super App module grid and the App Drawer.
 *
 * Buttons are sized so the visible gap between any two neighbours is exactly
 * 5 mm on both axes. The first row sits exactly 5 mm below the search bar and
 * the grid holds a fixed 5 mm screen-side margin; the last row ends at least
 * 5 mm above the page-switch frame (exactly 5 mm when the grid is
 * height-constrained). A shadow pad extends beyond the plate block on every
 * side so raised-plate shadows at the outer edges are never clipped; the
 * plates themselves stay pinned to the 5 mm anchors.
 */
final class GridGeometry {
    static final float GAP_MM=5f;
    static final float EDGE_MM=SharedSearchGeometry.EDGE_MM;
    static final int COLUMNS_MIN=5, COLUMNS_MAX=8, COLUMNS_DEFAULT=6;
    static final int ROWS_MIN=7, ROWS_MAX=12, ROWS_DEFAULT=9;
    /** Shadow room extending beyond the plate block on every side (dp). */
    static final float SHADOW_PAD_DP=10f;

    private GridGeometry() { }

    static int clampColumns(int value) { return Math.max(COLUMNS_MIN, Math.min(COLUMNS_MAX, value)); }
    static int clampRows(int value) { return Math.max(ROWS_MIN, Math.min(ROWS_MAX, value)); }

    /** Exact physical 5 mm in pixels, with a density-only fallback. */
    static float gapPx(DisplayMetrics metrics) {
        if(metrics==null) return 1f;
        float px=TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_MM, GAP_MM, metrics);
        if(px>0f) return px;
        return GAP_MM*(metrics.density*160f/25.4f);
    }
    static int shadowPadPx(DisplayMetrics metrics) {
        return Math.max(1, Math.round(SHADOW_PAD_DP * (metrics==null ? 1f : metrics.density)));
    }

    /** Exact physical screen-edge clearance, like the 5 mm grid gap. */
    static float edgePx(DisplayMetrics metrics) {
        if(metrics==null) return 1f;
        return SharedSearchGeometry.physicalMm(metrics, EDGE_MM);
    }

    /** Largest whole-pixel square plate that fits span plates and span-1 gaps in availablePx. */
    static int plateForSpan(int availablePx, int span, int gapPx) {
        int s=Math.max(1, span), gap=Math.max(0, gapPx);
        return Math.max(1, (Math.max(1, availablePx) - (s - 1) * gap) / s);
    }

    /** Resolved geometry for one grid. All values are pixels. */
    static final class Placement {
        final int columns, rows, plate, gap, pad, blockWidth, blockHeight, width, height, left, top;
        private Placement(int columns,int rows,int plate,int gap,int pad,int blockWidth,int blockHeight,int width,int height,int left,int top) {
            this.columns=columns; this.rows=rows; this.plate=plate; this.gap=gap; this.pad=pad;
            this.blockWidth=blockWidth; this.blockHeight=blockHeight;
            this.width=width; this.height=height; this.left=left; this.top=top;
        }
        /** Pixel origin of the plate in cell (col,row), relative to the placement bounds. */
        int originX(int col) { return pad + col * (plate + gap); }
        int originY(int row) { return pad + row * (plate + gap); }
        /** Nearest cell to the given plate-center coordinates, clamped to the grid. */
        int cellColumn(float x) { return clampCell(Math.round((x - pad - plate / 2f) / (plate + gap)), columns); }
        int cellRow(float y) { return clampCell(Math.round((y - pad - plate / 2f) / (plate + gap)), rows); }
        int cellIndex(int col, int row) { return row * columns + col; }
        int cellCount() { return columns * rows; }
        private static int clampCell(float value, int span) {
            int cell=Math.round(value);
            return Math.max(0, Math.min(span - 1, cell));
        }
    }

    /** Fit the grid into the given area; plates pin to the area edges. */
    static Placement place(int areaWidth, int areaHeight, int columns, int rows, DisplayMetrics metrics) {
        int cols=clampColumns(columns), count=clampRows(rows);
        int gap=Math.max(1, Math.round(gapPx(metrics)));
        int pad=shadowPadPx(metrics);
        // Plates fit the full area: the 5 mm edge anchors are exact on the
        // sides and top, the shadow pad only extends the viewport.
        int plate=Math.max(1, Math.min(plateForSpan(areaWidth, cols, gap), plateForSpan(areaHeight, count, gap)));
        int blockWidth=cols * plate + (cols - 1) * gap, blockHeight=count * plate + (count - 1) * gap;
        int width=blockWidth + 2 * pad, height=blockHeight + 2 * pad;
        // The block is centered horizontally when it under-fills the area
        // (height-constrained); the shadow pad may extend past the area on
        // either side without moving the plates off the 5 mm anchors. The
        // block is top-anchored: the first row sits exactly 5 mm below the
        // search bar and any leftover height stays above the 5 mm reserve
        // for the page-switch frame.
        int left=(Math.max(0, areaWidth) - blockWidth) / 2 - pad;
        int top=-pad;
        return new Placement(cols, count, plate, gap, pad, blockWidth, blockHeight, width, height, left, top);
    }

    /** Shared bounds of the grid area below the search field. */
    static final class Bounds {
        final int left, top, width, height;
        private Bounds(int left,int top,int width,int height) { this.left=left; this.top=top; this.width=width; this.height=height; }
    }

    /** Grid area below the search bar: 5 mm screen-side margins, the first row
     * exactly 5 mm under the search bar and at least 5 mm reserved above the
     * page-switch frame. */
    static Bounds area(android.content.Context context, int viewportWidth, int contentHeight) {
        DisplayMetrics metrics=context.getResources().getDisplayMetrics();
        float density=metrics.density, scale=SharedAppearance.iconScale(context);
        SharedSearchGeometry geometry=new SharedSearchGeometry(Math.max(1, viewportWidth), metrics, scale);
        int viewWidth=Math.max(1, viewportWidth);
        int left=Math.max(1, Math.round(edgePx(metrics)));
        int top=geometry.gridTop;
        int width=Math.max(1, viewWidth - 2 * left);
        int switchReserve=Math.round(PageSwitchGeometry.frameTopFromBottom(viewWidth, density, scale) + edgePx(metrics));
        int height=Math.max(1, contentHeight - top - switchReserve);
        return new Bounds(left, top, width, height);
    }
}
