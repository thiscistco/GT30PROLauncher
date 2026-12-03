package com.gt30pro.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.view.ViewGroup;

/** Non-interactive frame drawn behind the animated cross and check. */
final class VoiceReviewTrackView extends View {
    private final ViewGroup panel;
    private final View no,yes;
    private boolean dark;
    private int mouthColor;
    VoiceReviewTrackView(Context context,ViewGroup panel) {
        super(context);this.panel=panel;
        no=panel.findViewWithTag("voice_review_no");yes=panel.findViewWithTag("voice_review_yes");
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        setClickable(false);setFocusable(false);setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        refreshTheme();
    }
    void refreshTheme(){AppUi ui=new AppUi(getContext(),true);dark=ui.dark;mouthColor=ui.ink;invalidate();}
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
        // The mouth is separate from the eyes and has no action or touch target.
        float finalDistance=Math.abs((yes.getLeft()+yes.getWidth()/2f)-(no.getLeft()+no.getWidth()/2f));
        VoiceReviewFaceGeometry face=VoiceReviewFaceGeometry.calculate(nx,ny,yx,yy,no.getWidth(),finalDistance);
        if(face.opacity>0f) {
            Paint mouth=new Paint(Paint.ANTI_ALIAS_FLAG);mouth.setColor(mouthColor);
            mouth.setAlpha(Math.round(255*face.opacity));mouth.setStyle(Paint.Style.STROKE);
            mouth.setStrokeWidth(face.width*(2.2f/24f));mouth.setStrokeCap(Paint.Cap.ROUND);mouth.setStrokeJoin(Paint.Join.ROUND);
            Path smile=new Path();smile.moveTo(face.left+face.width*(2f/24f),face.top+face.height*.25f);
            smile.quadTo(face.left+face.width*.5f,face.top+face.height,face.left+face.width*(22f/24f),face.top+face.height*.25f);
            canvas.drawPath(smile,mouth);
        }
    }
}
