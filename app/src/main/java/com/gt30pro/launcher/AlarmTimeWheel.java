package com.gt30pro.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.Locale;

/** A single visible value, with cyclic swipe and accessible increment/decrement actions. */
public final class AlarmTimeWheel extends View {
    private final int max;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private int value, previous, direction;
    private float progress=1, downY;
    private ValueAnimator animator;
    public AlarmTimeWheel(Context context,int max,int value,String label,int color,Typeface font) {
        super(context); this.max=max; this.value=value;
        paint.setColor(color); paint.setTypeface(font); paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(25*getResources().getDisplayMetrics().scaledDensity);
        setFocusable(true); setContentDescription(label); setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }
    public int getValue() { return value; }
    private String format(int n) { return String.format(Locale.US,"%02d",n); }
    private void change(int delta) {
        if(animator!=null) animator.cancel();
        previous=value; value=(value+delta+max+1)%(max+1); direction=delta; progress=0;
        animator=ValueAnimator.ofFloat(0,1); animator.setDuration(180);
        animator.addUpdateListener(a -> { progress=(float)a.getAnimatedValue(); invalidate(); }); animator.start();
        sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED);
    }
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c); c.save(); c.clipRect(0,0,getWidth(),getHeight());
        float baseline=getHeight()/2f-(paint.ascent()+paint.descent())/2f;
        float distance=getHeight();
        if(progress<1) c.drawText(format(previous),getWidth()/2f,baseline-direction*progress*distance,paint);
        c.drawText(format(value),getWidth()/2f,baseline+direction*(1-progress)*distance,paint); c.restore();
        if(isFocused()) {
            Paint outline=new Paint(Paint.ANTI_ALIAS_FLAG); outline.setColor(paint.getColor()); outline.setStyle(Paint.Style.STROKE); outline.setStrokeWidth(2*getResources().getDisplayMetrics().density);
            float inset=2*getResources().getDisplayMetrics().density;
            c.drawRoundRect(inset,inset,getWidth()-inset,getHeight()-inset,inset*2,inset*2,outline);
        }
    }
    @Override public boolean onTouchEvent(MotionEvent event) {
        switch(event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: downY=event.getY(); getParent().requestDisallowInterceptTouchEvent(true); return true;
            case MotionEvent.ACTION_UP:
                getParent().requestDisallowInterceptTouchEvent(false);
                float distance=downY-event.getY();
                if(Math.abs(distance)>12*getResources().getDisplayMetrics().density) change(distance>0?1:-1); else performClick();
                return true;
            case MotionEvent.ACTION_CANCEL: getParent().requestDisallowInterceptTouchEvent(false); return true;
            default: return true;
        }
    }
    @Override public boolean performClick() { super.performClick(); return true; }
    @Override public boolean onKeyDown(int key,KeyEvent event) {
        if(key==KeyEvent.KEYCODE_DPAD_UP || key==KeyEvent.KEYCODE_DPAD_DOWN) { change(key==KeyEvent.KEYCODE_DPAD_UP?1:-1); return true; }
        return super.onKeyDown(key,event);
    }
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info); info.setClassName("android.widget.NumberPicker");
        info.setText(format(value)); info.setScrollable(true);
        info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT,0,max,value));
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD); info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }
    @Override public boolean performAccessibilityAction(int action,Bundle args) {
        if(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD || action==AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) { change(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD?1:-1); return true; }
        return super.performAccessibilityAction(action,args);
    }
}
