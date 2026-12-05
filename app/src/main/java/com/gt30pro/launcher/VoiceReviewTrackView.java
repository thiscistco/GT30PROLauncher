package com.gt30pro.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

/** Non-interactive eye frame and mouth, drawn above the text surface. */
final class VoiceReviewTrackView extends View {
    private final ViewGroup panel;
    private final View no,yes;
    private final TextView text;
    private boolean dark;
    private boolean idleEnabled,hasText,touchActive,userSpeaking;
    private float mouthProgress;
    private android.animation.ValueAnimator mouthAnimator;
    private String spoken,greeting;
    private float inputLevel,inputPhase,inputPitch;
    private float revealAnchorX,revealProgress=1f;
    private float openFrameLeft=Float.NaN,openFrameTop=Float.NaN,openFrameRight=Float.NaN,openFrameBottom=Float.NaN;
    void setRevealAnchor(float value){revealAnchorX=value;invalidate();}
    void setRevealProgress(float value){revealProgress=Math.max(0f,Math.min(1f,value));invalidate();}
    void setOpenFrame(float left,float top,float right,float bottom){
        if(openFrameLeft==left && openFrameTop==top && openFrameRight==right && openFrameBottom==bottom)return;
        openFrameLeft=left;openFrameTop=top;openFrameRight=right;openFrameBottom=bottom;invalidate();
    }
    private VoiceExpression.Kind expression=VoiceExpression.Kind.NEUTRAL,shownExpression=null;
    void setExpression(VoiceExpression.Kind value){expression=value;updateEyes();invalidate();}
    private void updateEyes(){
        VoiceExpression.Kind visible=greeting!=null?VoiceExpression.Kind.NEUTRAL:expression;
        if(visible==shownExpression)return;shownExpression=visible;
        if(no instanceof VoiceReviewEyeButton)((VoiceReviewEyeButton)no).setExpression(visible,false);
        if(yes instanceof VoiceReviewEyeButton)((VoiceReviewEyeButton)yes).setExpression(visible,true);
    }
    private VoiceSpeechSyllables.Cursor speechCursor;
    private float idleAmount;
    private Runnable mouthChanged;
    private VoiceMouthPose pose=VoiceMouthPose.forCharacter(' ');
    private android.animation.ValueAnimator idleAnimator;
    private final Runnable speechTick=new Runnable(){public void run(){
        if(spoken==null || !isShown() || !android.animation.ValueAnimator.areAnimatorsEnabled())return;
        VoiceSpeechSyllables.Step step=speechCursor==null?null:speechCursor.next();
        pose=VoiceMouthPose.forCharacter(step==null?' ':step.vowel);
        if(step!=null && step.partial && step.vowel!=' ')pose=pose.partial();
        invalidate();postDelayed(this,100);
    }};
    private final Runnable idleTick=() -> {
        if(!canIdle())return;
        pauseEyesForYawn();
        idleAnimator=android.animation.ValueAnimator.ofFloat(0f,1f);idleAnimator.setDuration(1800);
        idleAnimator.setInterpolator(new android.view.animation.LinearInterpolator());
        idleAnimator.addUpdateListener(a -> {idleAmount=(Float)a.getAnimatedValue();if(mouthChanged!=null)mouthChanged.run();invalidate();});
        idleAnimator.addListener(new android.animation.AnimatorListenerAdapter(){
            boolean cancelled;
            @Override public void onAnimationCancel(android.animation.Animator a){cancelled=true;}
            @Override public void onAnimationEnd(android.animation.Animator a){idleAnimator=null;idleAmount=0;if(mouthChanged!=null)mouthChanged.run();invalidate();if(!cancelled && canIdle()){for(View eye:new View[]{no,yes})if(eye instanceof VoiceReviewEyeButton)((VoiceReviewEyeButton)eye).blinkAfterYawn();postDelayed(idleTick,8200);}}
        });idleAnimator.start();
    };
    private void pauseEyesForYawn(){for(View eye:new View[]{no,yes})if(eye instanceof VoiceReviewEyeButton)((VoiceReviewEyeButton)eye).pauseForYawn();}
    private boolean canIdle(){return idleEnabled && !touchActive && !userSpeaking && spoken==null && greeting==null && isShown() && getWindowVisibility()==View.VISIBLE && android.animation.ValueAnimator.areAnimatorsEnabled();}
    private void scheduleIdle(){
        removeCallbacks(idleTick);if(idleAnimator!=null){android.animation.ValueAnimator a=idleAnimator;idleAnimator=null;a.cancel();}
        for(View eye:new View[]{no,yes})if(eye instanceof VoiceReviewEyeButton)((VoiceReviewEyeButton)eye).cancelYawnBlink();
        idleAmount=0;if(mouthChanged!=null)mouthChanged.run();invalidate();if(canIdle())postDelayed(idleTick,10000);
    }
    void setTouchActive(boolean value){if(touchActive!=value){touchActive=value;scheduleIdle();}}
    void setUserSpeaking(boolean value){if(userSpeaking!=value){userSpeaking=value;scheduleIdle();}}
    void setInputPitch(float pitch){
        if(Float.isNaN(pitch) || pitch<0f){resetInputPitch();return;}
        inputPitch=Math.max(0f,Math.min(1f,pitch));inputLevel=.8f;
        inputPhase=(inputPhase+.22f+inputPitch*.6f)%(float)(2*Math.PI);invalidate();
    }
    void resetInputPitch(){inputLevel=0;invalidate();}
    void noteInteraction(){scheduleIdle();}
    void setIdleEnabled(boolean enabled){idleEnabled=enabled;if(!enabled)touchActive=false;scheduleIdle();}
    void setGreeting(boolean show){if((greeting!=null)==show)return;greeting=show?"pripun ndoro":null;updateEyes();scheduleIdle();if(mouthChanged!=null)mouthChanged.run();invalidate();}
    void beginSpeech(String value){spoken=value;speechCursor=new VoiceSpeechSyllables.Cursor(value);removeCallbacks(speechTick);scheduleIdle();if(spoken!=null && android.animation.ValueAnimator.areAnimatorsEnabled())post(speechTick);}
    void speechRange(int start,int end){if(spoken!=null && speechCursor!=null){speechCursor.seek(start,end);removeCallbacks(speechTick);if(android.animation.ValueAnimator.areAnimatorsEnabled())post(speechTick);}}
    void endSpeech(){spoken=null;speechCursor=null;removeCallbacks(speechTick);pose=VoiceMouthPose.forCharacter(' ');scheduleIdle();invalidate();}
    void setMouthChanged(Runnable callback){mouthChanged=callback;}
    void syncMouthPosition(){if(mouthChanged!=null)mouthChanged.run();}
    void setMouthText(String value) {
        boolean present=value!=null && !value.trim().isEmpty();
        if(hasText!=present){hasText=present;scheduleIdle();}
        float target=present?1f:0f;
        if(mouthAnimator!=null){mouthAnimator.cancel();mouthAnimator=null;}
        if(!android.animation.ValueAnimator.areAnimatorsEnabled() || Math.abs(target-mouthProgress)<.001f){
            mouthProgress=target;if(mouthChanged!=null)mouthChanged.run();invalidate();return;
        }
        mouthAnimator=android.animation.ValueAnimator.ofFloat(mouthProgress,target);
        mouthAnimator.setDuration(180);
        mouthAnimator.addUpdateListener(a -> {mouthProgress=(Float)a.getAnimatedValue();if(mouthChanged!=null)mouthChanged.run();invalidate();});
        mouthAnimator.addListener(new android.animation.AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(android.animation.Animator a){if(mouthAnimator==a)mouthAnimator=null;}
        });
        mouthAnimator.start();
    }
    @Override public void onVisibilityAggregated(boolean visible){super.onVisibilityAggregated(visible);scheduleIdle();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);scheduleIdle();}
    @Override protected void onDetachedFromWindow(){idleEnabled=false;endSpeech();scheduleIdle();if(mouthAnimator!=null){mouthAnimator.cancel();mouthAnimator=null;}super.onDetachedFromWindow();}
    VoiceReviewTrackView(Context context,ViewGroup panel,TextView text) {
        super(context);this.panel=panel;this.text=text;
        no=panel.findViewWithTag("voice_review_no");yes=panel.findViewWithTag("voice_review_yes");
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        setClickable(false);setFocusable(false);setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        refreshTheme();
    }
    void refreshTheme(){
        AppUi ui=new AppUi(getContext(),true);dark=ui.dark;
        invalidate();
    }
    VoiceMouthGroupGeometry visualMouth(VoiceReviewFaceGeometry face,float viewportWidth){
        boolean full=greeting!=null || (hasText && spoken==null);
        if(idleAnimator!=null && greeting==null && spoken==null)
            return VoiceMouthGroupGeometry.yawn(face,viewportWidth,idleAmount,hasText);
        if(full)return VoiceMouthGroupGeometry.calculate(face,viewportWidth,true,.68f,.32f);
        if(spoken!=null)return VoiceMouthGroupGeometry.calculate(face,viewportWidth,false,pose);
        return VoiceMouthGroupGeometry.idle(face,viewportWidth);
    }
    private VoiceReviewFaceGeometry baseFace(){
        float density=getResources().getDisplayMetrics().density;
        float nx=panel.getLeft()+no.getLeft()+no.getWidth()/2f, yx=panel.getLeft()+yes.getLeft()+yes.getWidth()/2f;
        float margin=getWidth()*(2.5f/70.66972f);
        float inset=Math.min(3*density,no.getWidth()*.08f);
        float panelBottom=panel.getTop()+panel.getTranslationY()+panel.getHeight();
        float frameBottom=Float.isNaN(openFrameBottom)?panelBottom-panel.getPaddingBottom()-inset:openFrameBottom;
        return VoiceReviewFaceGeometry.calculateAtFrameBottom(nx,yx,frameBottom,no.getWidth(),margin);
    }
    /** Small animated mouth inside the restored eye frame. */
    VoiceMouthPlacement currentMouth(){
        if(panel.getVisibility()!=View.VISIBLE || no.getWidth()<=0 || yes.getWidth()<=0 || text.getVisibility()!=View.VISIBLE || text.getScaleY()<=0f)return null;
        float bottom=text.getTop()+text.getHeight();
        return new VoiceMouthPlacement(visualMouth(baseFace(),getWidth()),bottom,text.getScaleY());
    }
    /** Expanded black mouth that carries recognized text and replies. */
    private VoiceMouthPlacement currentTextMouth(){
        if(!hasText || mouthProgress<=0f || text.getWidth()<=0 || text.getHeight()<=0)return null;
        VoiceReviewFaceGeometry face=baseFace().expandTo(text.getLeft(),text.getTop(),text.getWidth(),text.getHeight(),mouthProgress);
        float bottom=text.getTop()+text.getHeight();
        return new VoiceMouthPlacement(VoiceMouthGroupGeometry.calculate(face,getWidth(),true,.68f,.32f),bottom,text.getScaleY());
    }
    private void drawFrame(android.graphics.Canvas canvas,VoiceMouthPlacement placement,float density,boolean animated){
        float x=placement.left,y=placement.top,w=placement.width,h=placement.height;
        float lipInset=placement.insetX,verticalInset=placement.insetY;
        RectF outer=new RectF(x,y,x+w,y+h);
        float iw=Math.max(0,w-2*lipInset),ih=Math.max(0,h-2*verticalInset);
        RectF inner=new RectF(x+lipInset,y+verticalInset,x+w-lipInset,y+h-verticalInset);
        if(!animated){
            VoiceToggleDrawable.drawTrack(canvas,outer,density,dark,null);
            VoiceToggleDrawable.drawTrack(canvas,inner,density*.4f,dark,null,0xFF000000);
            return;
        }
        if(userSpeaking && inputLevel>0f && spoken==null && android.animation.ValueAnimator.areAnimatorsEnabled()){
            VoiceToggleDrawable.drawWaveTrack(canvas,outer,density,dark,dark?0xFF22262B:0xFFD3D7DF,inputLevel,inputPhase,inputPitch);
            VoiceToggleDrawable.drawWaveTrack(canvas,inner,density*.4f,dark,0xFF000000,inputLevel,inputPhase,inputPitch);
        } else if(greeting==null && spoken==null && idleAnimator==null && expression==VoiceExpression.Kind.CONFUSED && iw>0 && ih>0){
            VoiceToggleDrawable.drawZigzagTrack(canvas,outer,density,dark,dark?0xFF22262B:0xFFD3D7DF);
            VoiceToggleDrawable.drawZigzagTrack(canvas,inner,density*.4f,dark,0xFF000000);
        } else if(greeting==null && spoken==null && idleAnimator==null && (expression==VoiceExpression.Kind.HAPPY || expression==VoiceExpression.Kind.LOVE || expression==VoiceExpression.Kind.SAD || expression==VoiceExpression.Kind.ANGRY || expression==VoiceExpression.Kind.FEAR || expression==VoiceExpression.Kind.LAUGH || expression==VoiceExpression.Kind.GUILT) && iw>0 && ih>0) {
            boolean frown=expression==VoiceExpression.Kind.SAD || expression==VoiceExpression.Kind.ANGRY || expression==VoiceExpression.Kind.FEAR || expression==VoiceExpression.Kind.GUILT;
            VoiceToggleDrawable.drawCurvedTrack(canvas,outer,density,dark,dark?0xFF22262B:0xFFD3D7DF,frown);
            VoiceToggleDrawable.drawCurvedTrack(canvas,inner,density*.4f,dark,0xFF000000,frown);
        } else {
            VoiceToggleDrawable.drawTrack(canvas,outer,density,dark,null);
            VoiceToggleDrawable.drawTrack(canvas,inner,density*.4f,dark,null,0xFF000000);
        }
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if(panel.getVisibility()!=View.VISIBLE || no.getWidth()<=0 || yes.getWidth()<=0)return;
        float px=panel.getLeft()+panel.getTranslationX(),py=panel.getTop()+panel.getTranslationY();
        float nx=px+no.getLeft()+no.getTranslationX()+no.getWidth()/2f;
        float ny=py+no.getTop()+no.getTranslationY()+no.getHeight()/2f;
        float yx=px+yes.getLeft()+yes.getTranslationX()+yes.getWidth()/2f;
        float yy=py+yes.getTop()+yes.getTranslationY()+yes.getHeight()/2f;
        float density=getResources().getDisplayMetrics().density;
        float frameMargin=getWidth()*(5f/70.66972f);
        float fallbackInset=Math.min(3*density,no.getWidth()*.08f);
        float fallbackLeft=Math.min(nx,yx)-no.getWidth()/2f+fallbackInset;
        float fallbackRight=Math.max(nx,yx)+no.getWidth()/2f-fallbackInset;
        VoiceReviewTrackGeometry r=VoiceReviewTrackGeometry.calculate(nx,ny,yx,yy,no.getWidth(),density,getWidth(),frameMargin,revealAnchorX,revealProgress,
                Float.isNaN(openFrameLeft)?fallbackLeft:openFrameLeft,
                Float.isNaN(openFrameTop)?ny-no.getHeight()/2f+fallbackInset:openFrameTop,
                Float.isNaN(openFrameRight)?fallbackRight:openFrameRight,
                Float.isNaN(openFrameBottom)?ny+no.getHeight()/2f-fallbackInset:openFrameBottom);
        VoiceMouthPlacement textMouth=currentTextMouth();
        // The expanded black text mouth sits behind the restored eye frame.
        if(textMouth!=null && textMouth.width>0f && textMouth.height>0f)drawFrame(canvas,textMouth,density,false);
        VoiceToggleDrawable.drawTrack(canvas,new RectF(r.left,r.top,r.right,r.bottom),density,dark,null,dark?0xFF22262B:0xFFD3D7DF,false);
        VoiceMouthPlacement placement=currentMouth();
        if(placement==null || placement.width<=0f || placement.height<=0f)return;
        drawFrame(canvas,placement,density,true);
    }
}
