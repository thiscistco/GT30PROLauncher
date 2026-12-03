package com.gt30pro.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.widget.ImageView;

/** 2D mascot artwork with a fixed soft shadow and gentle vertical floating motion. */
final class VoiceRobotView extends ImageView {
    private ValueAnimator idle, entrance;
    private boolean entrancePending, entranceBelow;
    private float entranceOffset;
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
    /** Called only when the mascot becomes visible, before its first layout. */
    void prepareEntrance() {
        if(entrance!=null) {entrance.cancel();entrance=null;}
        entrancePending=true; entranceOffset=0f;
    }
    void syncMotion(boolean below) {
        entranceBelow=below;
        boolean enabled=getVisibility()==View.VISIBLE && ValueAnimator.areAnimatorsEnabled();
        if(!enabled) { stopMotion();return; }
        if(entrancePending && getWidth()>0 && getHeight()>0) {
            entrancePending=false;
            entranceOffset=VoiceMascotEntrance.offset(0f,getHeight(),getResources().getDisplayMetrics().density,entranceBelow);
            ValueAnimator anim=ValueAnimator.ofFloat(0f,1f);entrance=anim;
            anim.setDuration(480);anim.setInterpolator(new android.view.animation.LinearInterpolator());
            anim.addUpdateListener(a -> {
                entranceOffset=VoiceMascotEntrance.offset((Float)a.getAnimatedValue(),getHeight(),getResources().getDisplayMetrics().density,entranceBelow);
                invalidate();
            });
            anim.addListener(new android.animation.AnimatorListenerAdapter() {
                private boolean canceled;
                @Override public void onAnimationCancel(android.animation.Animator a) {canceled=true;}
                @Override public void onAnimationEnd(android.animation.Animator a) {
                    if(entrance==anim)entrance=null;
                    if(!canceled) {entranceOffset=0f;invalidate();syncMotion(entranceBelow);}
                }
            });
            anim.start();return;
        }
        if(entrancePending || entrance!=null || idle!=null)return;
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
        boolean changed=entrance!=null || entrancePending || entranceOffset!=0f || idle!=null || blinking || lift!=0f;
        if(entrance!=null) {ValueAnimator anim=entrance;entrance=null;anim.cancel();}
        entrancePending=false;entranceOffset=0f;
        if(idle!=null) {idle.cancel();idle=null;}
        if(blinking) {blinking=false;setImageResource(expression);}
        lift=0f;if(changed)invalidate();
    }
    @Override protected void onDraw(Canvas canvas) {
        float w=getWidth(),h=getHeight();
        canvas.save();
        canvas.clipRect(0,0,w,h);
        // The stationary shadow fades in as the head clears the panel edge.
        float visible=h<=0?1f:Math.max(0f,Math.min(1f,1f-Math.abs(entranceOffset)/h));
        shadow.setAlpha(Math.round(0x68*visible));
        canvas.drawOval(w*.23f,h*.91f,w*.77f,h*.96f,shadow);
        canvas.translate(w*.08f,entranceOffset-2*getResources().getDisplayMetrics().density*lift);
        canvas.scale(.84f,.84f);
        super.onDraw(canvas);
        canvas.restore();
    }
}
