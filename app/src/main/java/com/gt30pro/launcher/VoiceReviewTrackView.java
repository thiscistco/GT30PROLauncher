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
    private float mouthProgress;
    private android.animation.ValueAnimator mouthAnimator;
    private Runnable mouthChanged;
    void setMouthChanged(Runnable callback){mouthChanged=callback;}
    float mouthProgress(){return mouthProgress;}
    void setMouthText(String value) {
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
    @Override protected void onDetachedFromWindow(){if(mouthAnimator!=null){mouthAnimator.cancel();mouthAnimator=null;}super.onDetachedFromWindow();}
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
        face=VoiceReviewFaceGeometry.expand(face,Math.abs(finalYesX-finalNoX)+no.getWidth()-2*inset,
            bottom,2*margin,text.getLineHeight(),8*density,mouthProgress);
        float scale=Math.max(0f,Math.min(1f,text.getScaleY()));
        float x=face.left,y=bottom+(face.top-bottom)*scale,w=face.width,h=face.height*scale;
        if(w<=0f || h<=0f)return;
        // The mouth uses the same recessed switch track and shadows as the eyes.
        VoiceToggleDrawable.drawTrack(canvas,new RectF(x,y,x+w,y+h),density,dark,null);
        // Black inner switch is decorative, not a control.
        float iw=w*.68f,ih=h*.32f;
        VoiceToggleDrawable.drawTrack(canvas,new RectF(x+(w-iw)/2f,y+(h-ih)/2f,x+(w+iw)/2f,y+(h+ih)/2f),density*.4f,dark,null,0xFF000000);
    }
}
