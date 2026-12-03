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
    private int mouthBase,mouthSmile;
    VoiceReviewTrackView(Context context,ViewGroup panel,TextView text) {
        super(context);this.panel=panel;this.text=text;
        no=panel.findViewWithTag("voice_review_no");yes=panel.findViewWithTag("voice_review_yes");
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        setClickable(false);setFocusable(false);setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        refreshTheme();
    }
    void refreshTheme(){
        AppUi ui=new AppUi(getContext(),true);dark=ui.dark;mouthBase=ui.border;
        mouthSmile=dark?0xFFE7A5A5:0xFF9A5151;invalidate();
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
        // Normalized coordinates match the preview SVG, including the gently
        // dipped upper edge and the separate rounded smile stroke.
        canvas.save();canvas.translate(x,y);canvas.scale(w/100f,h/32f);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(mouthBase);
        Path base=new Path();base.moveTo(16,2);
        base.cubicTo(22,2,22,6,50,6);base.cubicTo(78,6,78,2,84,2);
        base.cubicTo(94,2,99,8,99,16);base.cubicTo(99,27,90,31,50,31);
        base.cubicTo(10,31,1,27,1,16);base.cubicTo(1,8,6,2,16,2);base.close();
        canvas.drawPath(base,p);
        p.setColor(mouthSmile);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3.7f);
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        Path smile=new Path();smile.moveTo(15,15);smile.cubicTo(24,21,76,21,85,15);
        canvas.drawPath(smile,p);canvas.restore();
    }
}
