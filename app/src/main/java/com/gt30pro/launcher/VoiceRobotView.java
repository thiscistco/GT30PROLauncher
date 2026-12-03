package com.gt30pro.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.widget.ImageView;

/** 2D artwork with a restrained perspective illusion and optional idle motion. */
final class VoiceRobotView extends ImageView {
    private ValueAnimator idle;
    private int expression=R.drawable.voice_robot;
    private boolean blinking;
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
            float sway=VoiceRobotMotion.sway(phase), lift=VoiceRobotMotion.lift(phase);
            setRotationY(-7*sway);setRotationX(2*sway);setRotation(-3*sway);
            setScaleX(.90f+.03f*lift);setScaleY(.90f+.03f*lift);
            setTranslationY(-2*getResources().getDisplayMetrics().density*lift);
            boolean close=VoiceRobotMotion.blink(phase);
            if(close!=blinking) {blinking=close;setImageResource(close?R.drawable.voice_robot_thinking:expression);}
        });
        idle.start();
    }
    void stopMotion() {
        if(idle!=null) {idle.cancel();idle=null;}
        if(blinking) {blinking=false;setImageResource(expression);}
        setRotation(0);setRotationX(0);setRotationY(0);setTranslationY(0);setScaleX(.90f);setScaleY(.90f);
    }
    @Override protected void onDraw(Canvas canvas) {
        float w=getWidth(),h=getHeight();
        canvas.drawOval(w*.23f,h*.84f,w*.77f,h*.92f,shadow);
        super.onDraw(canvas);
    }
}
