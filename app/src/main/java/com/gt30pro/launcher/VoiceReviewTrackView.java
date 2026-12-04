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
    private boolean idleEnabled,hasTyping,editing,inputPreview,touchActive,userSpeaking;
    private String spoken,greeting;
    private float inputLevel,inputPhase,inputPitch;
    private VoiceExpression.Kind expression=VoiceExpression.Kind.NEUTRAL,shownExpression=null;
    void setExpression(VoiceExpression.Kind value){expression=value;updateEyes();invalidate();}
    private void updateEyes(){
        VoiceExpression.Kind visible=editing || greeting!=null?VoiceExpression.Kind.NEUTRAL:expression;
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
    private boolean canIdle(){return idleEnabled && !touchActive && !userSpeaking && spoken==null && greeting==null && !editing && isShown() && getWindowVisibility()==View.VISIBLE && android.animation.ValueAnimator.areAnimatorsEnabled();}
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
    private float mouthProgress;
    private android.animation.ValueAnimator mouthAnimator;
    void setMouthChanged(Runnable callback){mouthChanged=callback;}
    float mouthProgress(){return (editing || inputPreview)?.35f+.65f*mouthProgress:Math.max(mouthProgress,greeting!=null?.35f:0f);}
    boolean isEditing(){return editing;}
    void setInputPreview(boolean value){if(inputPreview==value)return;inputPreview=value;scheduleIdle();if(mouthChanged!=null)mouthChanged.run();invalidate();}
    boolean hasInputPreview(){return inputPreview && !editing;}
    boolean showsInputPreview(){return inputPreview && !editing && idleAnimator==null && greeting==null && spoken==null;}
    void syncMouthPosition(){if(mouthChanged!=null)mouthChanged.run();}
    void setEditing(boolean value){editing=value;updateEyes();scheduleIdle();if(mouthChanged!=null)mouthChanged.run();invalidate();}
    void setMouthText(String value) {
        boolean typing=value!=null && !value.isEmpty();if(hasTyping!=typing){hasTyping=typing;scheduleIdle();}
        float target=VoiceReviewFaceGeometry.progress(value);
        if(mouthAnimator!=null){mouthAnimator.cancel();mouthAnimator=null;}
        if(Math.abs(target-mouthProgress)<.001f)return;
        if(!isShown() || !android.animation.ValueAnimator.areAnimatorsEnabled()) {applyMouth(target);return;}
        mouthAnimator=android.animation.ValueAnimator.ofFloat(mouthProgress,target);
        mouthAnimator.setDuration(180);
        mouthAnimator.addUpdateListener(a -> applyMouth((Float)a.getAnimatedValue()));
        mouthAnimator.start();
    }
    private void applyMouth(float value){mouthProgress=value;if(mouthChanged!=null)mouthChanged.run();invalidate();}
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
        boolean full=editing || greeting!=null || (hasTyping && spoken==null);
        if(idleAnimator!=null && !editing && greeting==null && spoken==null)
            return VoiceMouthGroupGeometry.yawn(face,viewportWidth,idleAmount,hasTyping);
        if(full)return VoiceMouthGroupGeometry.calculate(face,viewportWidth,true,.68f,.32f);
        if(spoken!=null)return VoiceMouthGroupGeometry.calculate(face,viewportWidth,false,pose);
        return VoiceMouthGroupGeometry.idle(face,viewportWidth);
    }
    /** One source of truth for both the painted black frame and its native text views. */
    VoiceMouthPlacement currentMouth(){
        if(panel.getVisibility()!=View.VISIBLE || no.getWidth()<=0 || yes.getWidth()<=0 || text.getVisibility()!=View.VISIBLE || text.getScaleY()<=0f)return null;
        float density=getResources().getDisplayMetrics().density;
        float bottom=text.getTop()+text.getHeight();
        float lift=Math.min(0f,text.getTop()+(bottom-panel.getTop()-panel.getHeight())-panel.getTop());
        float nx=panel.getLeft()+no.getLeft()+no.getWidth()/2f, yx=panel.getLeft()+yes.getLeft()+yes.getWidth()/2f;
        float margin=Math.round(getWidth()*(2.5f/70.66972f));
        float inset=Math.min(3*density,no.getWidth()*.08f);
        VoiceReviewFaceGeometry face=VoiceReviewFaceGeometry.calculate(nx,yx,panel.getTop()+lift+panel.getHeight(),no.getWidth(),margin,panel.getPaddingBottom(),inset);
        float maxWidth=Math.abs(yx-nx)+no.getWidth()-2*inset;
        face=(editing || inputPreview) ? VoiceReviewFaceGeometry.expandInput(face,maxWidth,bottom,2*margin,mouthProgress())
            : VoiceReviewFaceGeometry.expand(face,maxWidth,bottom,2*margin,text.getLineHeight(),8*density,mouthProgress());
        return new VoiceMouthPlacement(visualMouth(face,getWidth()),bottom,text.getScaleY());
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
        VoiceReviewTrackGeometry r=VoiceReviewTrackGeometry.calculate(nx,ny,yx,yy,no.getWidth(),density);
        VoiceToggleDrawable.drawTrack(canvas,new RectF(r.left,r.top,r.right,r.bottom),density,dark,null);
        VoiceMouthPlacement placement=currentMouth();
        if(placement==null || placement.width<=0f || placement.height<=0f)return;
        float x=placement.left,y=placement.top,w=placement.width,h=placement.height;
        float lipInset=placement.insetX,verticalInset=placement.insetY;
        RectF outer=new RectF(x,y,x+w,y+h);
        float iw=Math.max(0,w-2*lipInset),ih=Math.max(0,h-2*verticalInset);
        RectF inner=new RectF(x+lipInset,y+verticalInset,x+w-lipInset,y+h-verticalInset);
        // A single group: both switch frames share a shape and grow downwards.
        if(editing || showsInputPreview()){
            float radius=Math.min(12*density,ih/2f);
            if(!editing && userSpeaking && inputLevel>0f && spoken==null && android.animation.ValueAnimator.areAnimatorsEnabled())
                VoiceToggleDrawable.drawWaveFrame(canvas,outer,density,dark,dark?0xFF22262B:0xFFD3D7DF,verticalInset,inputPhase,inputPitch);
            else VoiceToggleDrawable.drawTrack(canvas,outer,density,dark,null,dark?0xFF22262B:0xFFD3D7DF,radius+lipInset);
            VoiceToggleDrawable.drawTrack(canvas,inner,density*.4f,dark,null,0xFF000000,radius);
        } else if(userSpeaking && inputLevel>0f && spoken==null && android.animation.ValueAnimator.areAnimatorsEnabled()){
            VoiceToggleDrawable.drawWaveTrack(canvas,outer,density,dark,dark?0xFF22262B:0xFFD3D7DF,inputLevel,inputPhase,inputPitch);
            VoiceToggleDrawable.drawWaveTrack(canvas,inner,density*.4f,dark,0xFF000000,inputLevel,inputPhase,inputPitch);
        } else if(greeting==null && spoken==null && idleAnimator==null && expression==VoiceExpression.Kind.CONFUSED && iw>0 && ih>0){
            VoiceToggleDrawable.drawZigzagTrack(canvas,outer,density,dark,dark?0xFF22262B:0xFFD3D7DF);
            VoiceToggleDrawable.drawZigzagTrack(canvas,inner,density*.4f,dark,0xFF000000);
        } else if(greeting==null && spoken==null && idleAnimator==null && (expression==VoiceExpression.Kind.HAPPY || expression==VoiceExpression.Kind.LOVE || expression==VoiceExpression.Kind.SAD || expression==VoiceExpression.Kind.ANGRY || expression==VoiceExpression.Kind.FEAR || expression==VoiceExpression.Kind.LAUGH || expression==VoiceExpression.Kind.GUILT) && iw>0 && ih>0) {
            // The lips themselves curve, rather than an extra mark inside them.
            boolean frown=expression==VoiceExpression.Kind.SAD || expression==VoiceExpression.Kind.ANGRY || expression==VoiceExpression.Kind.FEAR || expression==VoiceExpression.Kind.GUILT;
            VoiceToggleDrawable.drawCurvedTrack(canvas,outer,density,dark,dark?0xFF22262B:0xFFD3D7DF,frown);
            VoiceToggleDrawable.drawCurvedTrack(canvas,inner,density*.4f,dark,0xFF000000,frown);
        } else {
            VoiceToggleDrawable.drawTrack(canvas,outer,density,dark,null);
            VoiceToggleDrawable.drawTrack(canvas,inner,density*.4f,dark,null,0xFF000000);
        }

    }
}
