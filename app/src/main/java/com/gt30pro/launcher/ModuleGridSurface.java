package com.gt30pro.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.Toast;

/**
 * Native Super App module grid. Modules live in a sparse, free-cell grid
 * (hold and drag to move, drop on any cell); positions persist in
 * SharedPreferences and survive theme, grid-size and app updates.
 */
final class ModuleGridSurface {
    private static final String PREFS="super_app", CELLS_KEY="module_cells_v1";
    private final Activity activity;
    private final FrameLayout layer;
    private final AppUi ui;
    private final Runnable cancelPendingSwipe;
    private final java.util.List<Module> modules;
    private int[] cells=new int[0];
    private GridGeometry.Placement placement;
    private boolean visible=true;
    private View dropIndicator;

    private static final class Module {
        final String id, label; final int icon; final Class<?> activity;
        Module(String id,int icon,String label,Class<?> activity) { this.id=id; this.icon=icon; this.label=label; this.activity=activity; }
    }

    ModuleGridSurface(Activity activity, Runnable cancelPendingSwipe) {
        this.activity=activity; this.cancelPendingSwipe=cancelPendingSwipe!=null?cancelPendingSwipe:() -> { };
        ui=new AppUi(activity,true);
        modules=new java.util.ArrayList<>();
        modules.add(new Module("clock",R.drawable.ic_module_clock,"Jam Dunia",ClockActivity.class));
        modules.add(new Module("calendar",R.drawable.ic_module_calendar,"Kalender",CalendarActivity.class));
        modules.add(new Module("weather",R.drawable.ic_weather_sun,"Cuaca",WeatherActivity.class));
        modules.add(new Module("timetable",R.drawable.ic_module_timetable,"Jadwal Mengajar",TimeTableActivity.class));
        modules.add(new Module("notes",R.drawable.ic_module_notes,"Catatan",NotesActivity.class));
        modules.add(new Module("farm",R.drawable.ic_module_farm,"Game",FarmEditorActivity.class));
        FrameLayout content=activity.findViewById(android.R.id.content);
        layer=new FrameLayout(activity); layer.setTag("module_grid"); layer.setClipChildren(false);
        content.addView(layer,new FrameLayout.LayoutParams(-1,-1));
        dropIndicator=new View(activity); dropIndicator.setTag("module_drop_indicator"); dropIndicator.setVisibility(View.GONE);
        android.graphics.drawable.GradientDrawable outline=new android.graphics.drawable.GradientDrawable();
        outline.setColor(android.graphics.Color.TRANSPARENT); outline.setCornerRadius(dp(18));
        outline.setStroke(dp(2), ui.ink);
        dropIndicator.setBackground(outline);
        layer.addView(dropIndicator,new FrameLayout.LayoutParams(1,1));
        for(Module module : modules) layer.addView(createTile(module));
        layer.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob) -> reposition());
        layer.post(this::reposition);
    }

    private int dp(float value) { return Math.round(value * activity.getResources().getDisplayMetrics().density); }
    private java.util.List<String> moduleIds() {
        java.util.List<String> ids=new java.util.ArrayList<>(); for(Module module : modules) ids.add(module.id); return ids;
    }
    private SharedPreferences prefs() { return activity.getSharedPreferences(PREFS,Context.MODE_PRIVATE); }

    private ImageButton createTile(Module module) {
        ImageButton tile=new ImageButton(activity);
        tile.setImageResource(module.icon); tile.setColorFilter(ui.ink);
        tile.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        tile.setContentDescription(module.label); tile.setTooltipText(module.label);
        tile.setTag("module:"+module.id);
        ui.appIconPlate(tile);
        tile.setOnClickListener(v -> openModule(module.activity));
        tile.setOnTouchListener(new TileGesture(module, tile));
        return tile;
    }

    private void openModule(Class<?> target) {
        try { activity.startActivity(new Intent(activity, target)); }
        catch(android.content.ActivityNotFoundException | SecurityException e) { Toast.makeText(activity,"Aplikasi tidak tersedia.",Toast.LENGTH_SHORT).show(); }
    }

    /** Re-read grid dimensions, fit the plates and lay tiles out at their cells. */
    void reposition() {
        int width=layer.getWidth(), height=layer.getHeight();
        if(width<=0 || height<=0) return;
        GridGeometry.Bounds bounds=GridGeometry.area(activity, width, height);
        int columns=SharedAppearance.gridColumns(activity), rows=SharedAppearance.gridRows(activity);
        placement=GridGeometry.place(bounds.width, bounds.height, columns, rows, activity.getResources().getDisplayMetrics());
        int cellCount=placement.cellCount();
        if(cells.length!=cellCount) cells=ModuleCells.resolve(prefs().getString(CELLS_KEY,null), moduleIds(), cellCount);
        else {
            // Grid dimensions changed: re-resolve to discard out-of-range/duplicate cells.
            cells=ModuleCells.resolve(ModuleCells.serialize(cells, moduleIds()), moduleIds(), cellCount);
        }
        for(int module=0; module<modules.size(); module++) {
            ImageButton tile=tile(modules.get(module).id);
            if(tile==null) continue;
            int cell=indexOf(module);
            int x=bounds.left + placement.originX(cell % placement.columns);
            int y=bounds.top + placement.originY(cell / placement.columns);
            place(tile, x, y, placement.plate);
            int pad=Math.max(dp(6), Math.round(placement.plate * .22f));
            tile.setPadding(pad,pad,pad,pad);
        }
        dropIndicator.setVisibility(View.GONE);
    }

    private ImageButton tile(String id) {
        for(int i=0;i<layer.getChildCount();i++) {
            View child=layer.getChildAt(i);
            if(child instanceof ImageButton && ("module:"+id).equals(child.getTag())) return (ImageButton)child;
        }
        return null;
    }
    private int indexOf(int module) {
        for(int cell=0; cell<cells.length; cell++) if(cells[cell]==module) return cell;
        return 0;
    }
    private void place(View view,int left,int top,int size) {
        FrameLayout.LayoutParams params=(FrameLayout.LayoutParams)view.getLayoutParams();
        if(params==null) params=new FrameLayout.LayoutParams(size,size);
        if(params.width!=size || params.height!=size || params.leftMargin!=left || params.topMargin!=top) {
            params.width=size; params.height=size; params.leftMargin=left; params.topMargin=top; view.setLayoutParams(params);
        }
    }
    void destroy() {
        if(layer.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup)layer.getParent()).removeView(layer);
    }
    void setVisible(boolean show) {
        if(visible==show) return;
        visible=show; layer.setVisibility(show?View.VISIBLE:View.GONE);
        if(show) layer.post(this::reposition);
    }
    void onResume() { if(visible) layer.post(this::reposition); }

    private void persist() {
        prefs().edit().putString(CELLS_KEY, ModuleCells.serialize(cells, moduleIds())).apply();
    }

    private void dropAt(ImageButton tile, Module module, float layerCenterX, float layerCenterY) {
        if(placement==null) { cancelDrag(tile); return; }
        GridGeometry.Bounds bounds=GridGeometry.area(activity, layer.getWidth(), layer.getHeight());
        int col=placement.cellColumn(layerCenterX - bounds.left), row=placement.cellRow(layerCenterY - bounds.top);
        int target=placement.cellIndex(col,row);
        cells=ModuleCells.move(cells, modules.indexOf(module), target);
        persist();
        cancelDrag(tile);
        reposition();
    }
    private void cancelDrag(ImageButton tile) {
        tile.setTranslationX(0f); tile.setTranslationY(0f); tile.setTranslationZ(0f); tile.setPressed(false);
        dropIndicator.setVisibility(View.GONE);
    }

    private final class TileGesture implements View.OnTouchListener {
        private final Module module; private final ImageButton tile;
        private final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
        private Runnable longPress; private float downRawX, downRawY, dragOriginX, dragOriginY; private int pointerId=-1; private boolean dragging;
        TileGesture(Module module, ImageButton tile) { this.module=module; this.tile=tile; }
        @Override public boolean onTouch(View view, MotionEvent event) {
            int action=event.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN) {
                pointerId=event.getPointerId(0); downRawX=event.getRawX(); downRawY=event.getRawY();
                FrameLayout.LayoutParams params=(FrameLayout.LayoutParams)tile.getLayoutParams();
                dragOriginX=params.leftMargin; dragOriginY=params.topMargin;
                longPress=() -> beginDrag();
                handler.postDelayed(longPress, ViewConfiguration.getLongPressTimeout());
                return true;
            }
            int index=event.findPointerIndex(pointerId);
            if(index<0) { cancel(); return true; }
            float dx=event.getRawX(index)-downRawX, dy=event.getRawY(index)-downRawY;
            if(action==MotionEvent.ACTION_MOVE) {
                if(!dragging) {
                    if(Math.hypot(dx,dy) > ViewConfiguration.get(activity).getScaledTouchSlop()) { cancelLongPress(); }
                    return true;
                }
                int plate=placement!=null?placement.plate:tile.getWidth();
                float left=clamp(dragOriginX+dx, 0f, Math.max(0, layer.getWidth()-plate));
                float top=clamp(dragOriginY+dy, 0f, Math.max(0, layer.getHeight()-plate));
                tile.setTranslationX(left-dragOriginX); tile.setTranslationY(top-dragOriginY);
                showIndicatorAt(left+plate/2f, top+plate/2f);
                return true;
            }
            if(action==MotionEvent.ACTION_UP) {
                boolean wasDragging=dragging;
                cancelLongPress();
                if(wasDragging) {
                    dragging=false; pointerId=-1;
                    float centerX=dragOriginX + tile.getTranslationX() + tile.getWidth()/2f;
                    float centerY=dragOriginY + tile.getTranslationY() + tile.getHeight()/2f;
                    dropAt(tile, module, centerX, centerY);
                    return true;
                }
                dragging=false; hideIndicator();
                tile.setPressed(false);
                // We consume the gesture, so emit the click ourselves.
                tile.performClick();
                return true;
            }
            if(action==MotionEvent.ACTION_CANCEL) { cancel(); return true; }
            return true;
        }
        private void beginDrag() {
            dragging=true; cancelPendingSwipe.run();
            tile.bringToFront(); tile.setTranslationZ(dp(8));
            tile.setPressed(true);
            if(placement!=null) showIndicatorAt(dragOriginX+placement.plate/2f, dragOriginY+placement.plate/2f);
        }
        private void showIndicatorAt(float centerX, float centerY) {
            if(placement==null) return;
            GridGeometry.Bounds bounds=GridGeometry.area(activity, layer.getWidth(), layer.getHeight());
            int localX=Math.round(centerX - bounds.left), localY=Math.round(centerY - bounds.top);
            int col=placement.cellColumn(localX), row=placement.cellRow(localY);
            int left=bounds.left + placement.originX(col), top=bounds.top + placement.originY(row);
            FrameLayout.LayoutParams params=(FrameLayout.LayoutParams)dropIndicator.getLayoutParams();
            params.width=placement.plate; params.height=placement.plate; params.leftMargin=left; params.topMargin=top;
            dropIndicator.setLayoutParams(params);
            dropIndicator.setVisibility(View.VISIBLE);
        }
        private void hideIndicator() { dropIndicator.setVisibility(View.GONE); }
        private void cancelLongPress() { if(longPress!=null) { handler.removeCallbacks(longPress); longPress=null; } }
        private void cancel() {
            cancelLongPress(); dragging=false; pointerId=-1;
            tile.setTranslationX(0f); tile.setTranslationY(0f); tile.setTranslationZ(0f); tile.setPressed(false); hideIndicator();
        }
        private float clamp(float value,float min,float max) { return Math.max(min, Math.min(max, value)); }
    }
}
