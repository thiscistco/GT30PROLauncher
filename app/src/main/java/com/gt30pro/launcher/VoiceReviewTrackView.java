package com.gt30pro.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

/** Non-interactive eye frame and mouth, drawn above the text surface. */
final class VoiceReviewTrackView extends View {
    private final ViewGroup panel;
    private final View no,yes;
    private final TextView text;
    private boolean dark;
    private int mouthRim,mouthInterior,mouthTongue;
    VoiceReviewTrackView(Context context,ViewGroup panel,TextView text) {
        super(context);this.panel=panel;this.text=text;
        no=panel.findViewWithTag("voice_review_no");yes=panel.findViewWithTag("voice_review_yes");
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        setClickable(false);setFocusable(false);setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        refreshTheme();
    }
    void refreshTheme(){
        AppUi ui=new AppUi(getContext(),true);dark=ui.dark;mouthRim=ui.border;
        mouthInterior=dark?0xFF15191D:ui.muted;mouthTongue=dark?0xFFE7A5A5:0xFF9A5151;invalidate();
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
        VoiceReviewFaceGeometry face=VoiceReviewFaceGeometry.calculate(finalNoX,finalYesX,panel.getTop()+lift+panel.getHeight(),no.getWidth());
        float scale=Math.max(0f,Math.min(1f,text.getScaleY()));
        float x=face.left,y=bottom+(face.top-bottom)*scale,w=face.width,h=face.height*scale;
        if(w<=0f || h<=0f)return;
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(mouthRim);
        RectF rim=new RectF(x+w*.01f,y+h*.03125f,x+w*.99f,y+h*.96875f);
        canvas.drawRoundRect(rim,w*.15f,h*.46875f,p);
        p.setColor(mouthInterior);
        RectF inside=new RectF(x+w*.04f,y+h*.125f,x+w*.96f,y+h*.875f);
        canvas.drawRoundRect(inside,w*.12f,h*.375f,p);
        p.setColor(mouthTongue);Path tongue=new Path();
        tongue.moveTo(x+w*.37f,y+h*.875f);
        tongue.cubicTo(x+w*.39f,y+h*.625f,x+w*.45f,y+h*.594f,x+w*.50f,y+h*.75f);
        tongue.cubicTo(x+w*.55f,y+h*.594f,x+w*.61f,y+h*.625f,x+w*.63f,y+h*.875f);
        tongue.close();canvas.drawPath(tongue,p);
    }
}
