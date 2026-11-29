package com.gt30pro.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ScrollView;

/** Pinned flat track and draggable raised thumb for the city list. */
final class CityScrollIndicator extends View {
    private final ScrollView scroll;
    private final AppUi ui;
    private final float density;
    private float grabOffset;
    CityScrollIndicator(Context context, ScrollView scroll, AppUi ui) {
        super(context); this.scroll=scroll; this.ui=ui; density=getResources().getDisplayMetrics().density;
        setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        // ScrollView remains the accessible scrolling control; this is a visual/touch affordance.
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        scroll.setOnScrollChangeListener((v,x,y,oldX,oldY)->invalidate());
        scroll.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->invalidate());
    }
    private int contentHeight() { return scroll.getChildCount()==0 ? 0 : scroll.getChildAt(0).getHeight(); }
    private int viewportHeight() { return Math.max(0,scroll.getHeight()-scroll.getPaddingTop()-scroll.getPaddingBottom()); }
    private float top() { return Math.min(4*density,getHeight()/2f); }
    private float trackHeight() { return Math.max(0,getHeight()-2*top()); }
    private int maximum() { return CityScrollGeometry.maxScroll(contentHeight(),viewportHeight()); }
    private float thumbHeight() { return CityScrollGeometry.thumbSize(contentHeight(),viewportHeight(),trackHeight(),32*density); }
    private float thumbTop() { return top()+CityScrollGeometry.thumbOffset(scroll.getScrollY(),maximum(),trackHeight(),thumbHeight()); }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if(maximum()<=0) return;
        float xInset=Math.min(4*density,getWidth()/4f), t=top(), height=trackHeight();
        RectF track=new RectF(xInset,t,getWidth()-xInset,t+height);
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG); paint.setColor(ui.dark ? 0xFF343434 : 0xFFC9C9C9);
        canvas.drawRoundRect(track,track.width()/2,track.width()/2,paint);
        float inset=Math.min(2*density,track.width()/4f), y=thumbTop(), thumb=thumbHeight();
        RectF handle=new RectF(track.left+inset,y+inset,track.right-inset,Math.max(y+inset,y+thumb-inset));
        ClockSurfaceDrawable.drawPlate(canvas,handle,handle.width()/2,ui.control,ui.dark,false,density,true,null);
    }
    @Override public boolean onTouchEvent(MotionEvent event) {
        if(maximum()<=0) return false;
        switch(event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                float y=event.getY(), thumbTop=thumbTop(), height=thumbHeight();
                grabOffset=(y>=thumbTop && y<=thumbTop+height) ? y-thumbTop : height/2;
                getParent().requestDisallowInterceptTouchEvent(true);
                scrollToTouch(y); return true;
            case MotionEvent.ACTION_MOVE: scrollToTouch(event.getY()); return true;
            case MotionEvent.ACTION_UP: scrollToTouch(event.getY()); performClick(); return true;
            case MotionEvent.ACTION_CANCEL: return true;
            default: return false;
        }
    }
    private void scrollToTouch(float y) {
        scroll.scrollTo(scroll.getScrollX(),CityScrollGeometry.scrollForOffset(y-top()-grabOffset,maximum(),trackHeight(),thumbHeight()));
        invalidate();
    }
    @Override public boolean performClick() { super.performClick(); return true; }
}
