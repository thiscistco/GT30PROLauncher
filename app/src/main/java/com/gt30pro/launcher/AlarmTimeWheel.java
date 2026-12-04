package com.gt30pro.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.Locale;

/** Centered value with partially visible neighbors, distance-sensitive cyclic scrolling. */
public final class AlarmTimeWheel extends View {
    private final int max;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private int value, appliedSteps;
    private float displayPosition, targetPosition, downY;
    private VelocityTracker velocity;
    private ValueAnimator animator;
    public AlarmTimeWheel(Context context,int max,int value,String label,int color,Typeface font) {
        super(context); this.max=max; this.value=value; displayPosition=targetPosition=value;
        paint.setColor(color); paint.setTypeface(font); paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(25*getResources().getDisplayMetrics().scaledDensity);
        setFocusable(true); setContentDescription(label); setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }
    public int getValue() { return value; }
    /** Replace the selection without a gesture, for saved timer presets. */
    public void setValue(int next) {
        if(animator!=null) animator.cancel();
        value=Math.max(0,Math.min(max,next)); displayPosition=targetPosition=value;
        invalidate(); sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED);
    }
    private String format(int n) { return String.format(Locale.US,"%02d",n); }
    private void change(int delta) {
        if(delta==0) return;
        if(animator!=null) animator.cancel();
        value=AlarmWheelMotion.wrap(value,delta,max); targetPosition+=delta;
        final float start=displayPosition, end=targetPosition;
        if(!ValueAnimator.areAnimatorsEnabled()) { displayPosition=targetPosition=value; invalidate(); }
        else {
            animator=ValueAnimator.ofFloat(0,1); animator.setDuration(Math.min(420,120+45*Math.abs(delta)));
            animator.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
            animator.addUpdateListener(a -> {
                float fraction=(float)a.getAnimatedValue(); displayPosition=start+(end-start)*fraction;
                if(fraction>=1f) displayPosition=targetPosition=value;
                invalidate();
            }); animator.start();
        }
        sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED);
    }
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c); c.save(); c.clipRect(0,0,getWidth(),getHeight());
        float baseline=getHeight()/2f-(paint.ascent()+paint.descent())/2f;
        int whole=(int)Math.floor(displayPosition); float fraction=displayPosition-whole;
        int current=AlarmWheelMotion.wrap(0,whole,max);
        float step=getHeight()/2f;
        for(int offset=-2;offset<=2;offset++) {
            paint.setAlpha(offset==0 ? 255 : 125);
            c.drawText(format(AlarmWheelMotion.wrap(current,offset,max)),getWidth()/2f,baseline+(offset-fraction)*step,paint);
        }
        paint.setAlpha(255);
        c.restore();
        if(isFocused()) {
            Paint outline=new Paint(Paint.ANTI_ALIAS_FLAG); outline.setColor(paint.getColor()); outline.setStyle(Paint.Style.STROKE); outline.setStrokeWidth(2*getResources().getDisplayMetrics().density);
            float inset=2*getResources().getDisplayMetrics().density;
            c.drawRoundRect(inset,inset,getWidth()-inset,getHeight()-inset,inset*2,inset*2,outline);
        }
    }
    private void recycleVelocity() { if(velocity!=null) { velocity.recycle(); velocity=null; } }
    @Override public boolean onTouchEvent(MotionEvent event) {
        float density=getResources().getDisplayMetrics().density;
        switch(event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downY=event.getY(); appliedSteps=0; recycleVelocity(); velocity=VelocityTracker.obtain(); velocity.addMovement(event);
                getParent().requestDisallowInterceptTouchEvent(true); return true;
            case MotionEvent.ACTION_MOVE: {
                if(velocity!=null) velocity.addMovement(event);
                int steps=AlarmWheelMotion.distanceSteps((downY-event.getY())/density,false);
                change(steps-appliedSteps); appliedSteps=steps; return true;
            }
            case MotionEvent.ACTION_UP: {
                if(velocity!=null) velocity.addMovement(event);
                float distance=(downY-event.getY())/density;
                int steps=AlarmWheelMotion.distanceSteps(distance,true);
                float speed=0;
                if(velocity!=null) { velocity.computeCurrentVelocity(1000); speed=-velocity.getYVelocity()/density; }
                int direction=steps>0?1:steps<0?-1:0;
                int total=steps+AlarmWheelMotion.flingSteps(speed,direction);
                change(total-appliedSteps); recycleVelocity(); getParent().requestDisallowInterceptTouchEvent(false);
                if(steps==0 && appliedSteps==0) performClick();
                appliedSteps=0; return true;
            }
            case MotionEvent.ACTION_CANCEL: change(-appliedSteps); recycleVelocity(); appliedSteps=0; getParent().requestDisallowInterceptTouchEvent(false); return true;
            default: return true;
        }
    }
    @Override protected void onDetachedFromWindow() { recycleVelocity(); if(animator!=null) animator.cancel(); super.onDetachedFromWindow(); }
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
