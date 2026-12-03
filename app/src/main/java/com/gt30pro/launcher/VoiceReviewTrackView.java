package com.gt30pro.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.graphics.Paint;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

/** Non-interactive eye frame and mouth, drawn above the text surface. */
final class VoiceReviewTrackView extends View {
    private final ViewGroup panel;
    private final View no,yes;
    private final TextView text;
    private boolean dark;
    private boolean idleEnabled,hasTyping,editing;
    private String spoken,greeting;
    private VoiceExpression.Kind expression=VoiceExpression.Kind.NEUTRAL,shownExpression=null;
    void setExpression(VoiceExpression.Kind value){expression=value;updateEyes();invalidate();}
    private void updateEyes(){
        VoiceExpression.Kind visible=editing || greeting!=null?VoiceExpression.Kind.NEUTRAL:expression;
        if(visible==shownExpression)return;shownExpression=visible;
        if(no instanceof VoiceReviewEyeButton)((VoiceReviewEyeButton)no).setExpression(visible,false);
        if(yes instanceof VoiceReviewEyeButton)((VoiceReviewEyeButton)yes).setExpression(visible,true);
    }
    private int speechIndex;
    private float idleAmount;
    private VoiceMouthPose pose=VoiceMouthPose.forCharacter(' ');
    private android.animation.ValueAnimator idleAnimator;
    private final Runnable speechTick=new Runnable(){public void run(){
        if(spoken==null || !isShown() || !android.animation.ValueAnimator.areAnimatorsEnabled())return;
        if(speechIndex<spoken.length())pose=VoiceMouthPose.forCharacter(spoken.charAt(speechIndex++));
        else pose=VoiceMouthPose.forCharacter(' ');
        invalidate();postDelayed(this,110);
    }};
    private final Runnable idleTick=() -> {
        if(!canIdle())return;
        idleAnimator=android.animation.ValueAnimator.ofFloat(0f,1f,1f,0f);idleAnimator.setDuration(1800);
        idleAnimator.addUpdateListener(a -> {idleAmount=(Float)a.getAnimatedValue();invalidate();});
        idleAnimator.addListener(new android.animation.AnimatorListenerAdapter(){
            boolean cancelled;
            @Override public void onAnimationCancel(android.animation.Animator a){cancelled=true;}
            @Override public void onAnimationEnd(android.animation.Animator a){idleAnimator=null;idleAmount=0;invalidate();if(!cancelled && canIdle())postDelayed(idleTick,8000);}
        });idleAnimator.start();
    };
    private boolean canIdle(){return idleEnabled && !hasTyping && spoken==null && greeting==null && !editing && isShown() && getWindowVisibility()==View.VISIBLE && android.animation.ValueAnimator.areAnimatorsEnabled();}
    private void scheduleIdle(){
        removeCallbacks(idleTick);if(idleAnimator!=null){android.animation.ValueAnimator a=idleAnimator;idleAnimator=null;a.cancel();}
        idleAmount=0;invalidate();if(canIdle())postDelayed(idleTick,8000);
    }
    void setIdleEnabled(boolean enabled){idleEnabled=enabled;scheduleIdle();}
    void setGreeting(boolean show){greeting=show?"pripun ndoro":null;updateEyes();scheduleIdle();if(mouthChanged!=null)mouthChanged.run();invalidate();}
    void beginSpeech(String value){spoken=value;speechIndex=0;removeCallbacks(speechTick);scheduleIdle();if(spoken!=null && android.animation.ValueAnimator.areAnimatorsEnabled())post(speechTick);}
    void speechRange(int start){if(spoken!=null)speechIndex=Math.max(0,Math.min(start,spoken.length()));}
    void endSpeech(){spoken=null;removeCallbacks(speechTick);pose=VoiceMouthPose.forCharacter(' ');scheduleIdle();invalidate();}
    private float mouthProgress;
    private android.animation.ValueAnimator mouthAnimator;
    private Runnable mouthChanged;
    void setMouthChanged(Runnable callback){mouthChanged=callback;}
    float mouthProgress(){return editing?.35f+.65f*mouthProgress:Math.max(mouthProgress,greeting!=null?.35f:0f);}
    boolean isEditing(){return editing;}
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
        if(text.getVisibility()!=View.VISIBLE || text.getScaleY()<=0f)return;
        // The mouth is attached to the text/head, not the eye switch. It is
        // transformed with the text reveal and does not intercept input.
        float bottom=text.getTop()+text.getHeight();
        float lift=Math.min(0f,text.getTop()+(bottom-panel.getTop()-panel.getHeight())-panel.getTop());
        float finalNoX=panel.getLeft()+no.getLeft()+no.getWidth()/2f;
        float finalYesX=panel.getLeft()+yes.getLeft()+yes.getWidth()/2f;
        float margin=Math.round(getWidth()*(2.5f/70.66972f));
        float inset=Math.min(3*density,no.getWidth()*.08f);
        VoiceReviewFaceGeometry face=VoiceReviewFaceGeometry.calculate(finalNoX,finalYesX,panel.getTop()+lift+panel.getHeight(),no.getWidth(),margin,panel.getPaddingBottom(),inset);
        float maxWidth=Math.abs(finalYesX-finalNoX)+no.getWidth()-2*inset;
        face=editing ? VoiceReviewFaceGeometry.expandInput(face,maxWidth,bottom,2*margin,mouthProgress())
            : VoiceReviewFaceGeometry.expand(face,maxWidth,bottom,2*margin,text.getLineHeight(),8*density,mouthProgress());
        boolean full=editing || greeting!=null || (hasTyping && spoken==null);
        float lipW=spoken==null?.68f:pose.width;
        float lipH=spoken==null?.32f+idleAmount*.48f:pose.height;
        VoiceMouthGroupGeometry group=VoiceMouthGroupGeometry.calculate(face,getWidth(),full,lipW,lipH);
        float scale=Math.max(0f,Math.min(1f,text.getScaleY()));
        float x=group.left,y=bottom+(group.top-bottom)*scale,w=group.width,h=group.height*scale;
        float lipInset=group.inset, verticalInset=group.inset*scale;
        if(w<=0f || h<=0f)return;
        RectF outer=new RectF(x,y,x+w,y+h);
        float iw=Math.max(0,w-2*lipInset),ih=Math.max(0,h-2*verticalInset);
        RectF inner=new RectF(x+lipInset,y+verticalInset,x+w-lipInset,y+h-verticalInset);
        // A single group: both switch frames share a shape and grow downwards.
        if(editing){
            float radius=Math.min(12*density,ih/2f);
            VoiceToggleDrawable.drawTrack(canvas,outer,density,dark,null,dark?0xFF22262B:0xFFD3D7DF,radius+lipInset);
            VoiceToggleDrawable.drawTrack(canvas,inner,density*.4f,dark,null,0xFF000000,radius);
        } else if(greeting==null && expression!=VoiceExpression.Kind.NEUTRAL && expression!=VoiceExpression.Kind.SURPRISED && iw>0 && ih>0) {
            float radius=Math.min(iw,ih)/2f,small=radius*.3f;
            boolean inverted=expression==VoiceExpression.Kind.SAD;
            float top=inverted?radius:small,base=inverted?small:radius;
            float[] innerRadii={top,top,top,top,base,base,base,base};
            float[] outerRadii={top+lipInset,top+lipInset,top+lipInset,top+lipInset,base+lipInset,base+lipInset,base+lipInset,base+lipInset};
            VoiceToggleDrawable.drawTrack(canvas,outer,density,dark,null,dark?0xFF22262B:0xFFD3D7DF,outerRadii);
            VoiceToggleDrawable.drawTrack(canvas,inner,density*.4f,dark,null,0xFF000000,innerRadii);
        } else {
            VoiceToggleDrawable.drawTrack(canvas,outer,density,dark,null);
            VoiceToggleDrawable.drawTrack(canvas,inner,density*.4f,dark,null,0xFF000000);
        }
        if(!editing && greeting==null && expression!=VoiceExpression.Kind.NEUTRAL && iw>4 && ih>4) {
            // Stylized expression inside the lips; both frames remain concentric.
            int saved=canvas.save();android.graphics.Path clip=new android.graphics.Path();
            clip.addRoundRect(inner,ih/2f,ih/2f,android.graphics.Path.Direction.CW);canvas.clipPath(clip);
            Paint mark=new Paint(Paint.ANTI_ALIAS_FLAG);mark.setColor(0xFFF6E8E8);
            mark.setStyle(Paint.Style.STROKE);mark.setStrokeCap(Paint.Cap.ROUND);mark.setStrokeWidth(Math.max(1f,Math.min(iw,ih)*.10f));
            android.graphics.Path curve=new android.graphics.Path();float cx=inner.centerX(),cy=inner.centerY();
            if(expression==VoiceExpression.Kind.SAD || expression==VoiceExpression.Kind.ANGRY){
                curve.moveTo(inner.left+iw*.23f,cy+ih*.20f);curve.quadTo(cx,cy-ih*.22f,inner.right-iw*.23f,cy+ih*.20f);
            } else if(expression==VoiceExpression.Kind.SURPRISED){
                canvas.drawOval(new RectF(cx-iw*.10f,cy-ih*.19f,cx+iw*.10f,cy+ih*.19f),mark);
            } else {
                curve.moveTo(inner.left+iw*.20f,cy-ih*.05f);curve.quadTo(cx,cy+ih*.34f,inner.right-iw*.20f,cy-ih*.05f);
            }
            canvas.drawPath(curve,mark);canvas.restoreToCount(saved);
        }
        if(greeting!=null && iw>1 && ih>1) {
            Paint label=new Paint(Paint.ANTI_ALIAS_FLAG);label.setColor(0xFFFFFFFF);label.setTextAlign(Paint.Align.CENTER);
            label.setTypeface(android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.BOLD));
            label.setTextSize(Math.min(ih*.65f,12*density));float measured=label.measureText(greeting);
            if(measured>iw*.88f)label.setTextSize(label.getTextSize()*iw*.88f/measured);
            canvas.drawText(greeting,x+w/2f,y+h/2f-(label.ascent()+label.descent())/2f,label);
        }
    }
}
