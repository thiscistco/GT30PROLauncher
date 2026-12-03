package com.gt30pro.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.widget.ImageView;

/** 2D mascot artwork with a fixed soft shadow and gentle vertical floating motion. */
final class VoiceRobotView extends ImageView {
    private ValueAnimator idle;
    private int expression=R.drawable.voice_robot;
    private boolean blinking;
    private float lift;
    private final Paint shadow=new Paint(Paint.ANTI_ALIAS_FLAG);
    VoiceRobotView(Context context) {
        super(context);
        setScaleType(ScaleType.FIT_CENTER);setImageResource(expression);
        setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        shadow.setColor(0x68000000);
        shadow.setShadowLayer(5*getResources().getDisplayMetrics().density,0,2*getResources().getDisplayMetrics().density,0x66000000);
        setScaleX(.90f);setScaleY(.90f);
        setCameraDistance(1200*getResources().getDisplayMetrics().density);
    }
    void setExpression(int resource) {
        expression=resource;if(!blinking)setImageResource(expression);
    }
    void syncMotion() {
        boolean enabled=getVisibility()==View.VISIBLE && ValueAnimator.areAnimatorsEnabled();
        if(!enabled) { stopMotion();return; }
        if(idle!=null)return;
        idle=ValueAnimator.ofFloat(0f,1f);idle.setDuration(8000);idle.setRepeatCount(ValueAnimator.INFINITE);
        idle.setInterpolator(new android.view.animation.LinearInterpolator());
        idle.addUpdateListener(a -> {
            float phase=(Float)a.getAnimatedValue();
            lift=VoiceRobotMotion.lift(phase);invalidate();
            boolean close=VoiceRobotMotion.blink(phase);
            if(close!=blinking) {blinking=close;setImageResource(close?R.drawable.voice_robot_thinking:expression);}
        });
        idle.start();
    }
    void stopMotion() {
        if(idle!=null) {idle.cancel();idle=null;}
        if(blinking) {blinking=false;setImageResource(expression);}
        lift=0f;invalidate();
    }
    @Override protected void onDraw(Canvas canvas) {
        float w=getWidth(),h=getHeight();
        canvas.drawOval(w*.23f,h*.91f,w*.77f,h*.96f,shadow);
        canvas.save();
        canvas.translate(w*.08f,-2*getResources().getDisplayMetrics().density*lift);
        canvas.scale(.84f,.84f);
        super.onDraw(canvas);
        canvas.restore();
    }
}
