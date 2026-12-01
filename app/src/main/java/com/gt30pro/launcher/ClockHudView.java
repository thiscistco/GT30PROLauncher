package com.gt30pro.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;
import java.util.Calendar;
import java.util.Locale;

/** Local digital time in a circular dial; the marker advances once per second. */
final class ClockHudView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Typeface doto;
    private final int ink, muted, border, card, accent;
    private final boolean dark, refined;
    private String value = "00:00:00";
    private long hour;
    private int minute, second;
    private boolean editorOpen, lineMarker, compact;
    private long timerFinish;
    private String nextAlarm="";

    ClockHudView(Context context, AppUi ui, Typeface font) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE,null); dark=ui.dark; refined=ui.refined;
        doto=font; ink=ui.ink; muted=ui.muted; border=ui.refined ? ui.border : (ui.dark ? Color.WHITE : ui.border); card=ui.card; accent=ui.accent;
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        setTime(Calendar.getInstance());
    }
    void setTime(Calendar time) {
        int h=time.get(Calendar.HOUR_OF_DAY), m=time.get(Calendar.MINUTE), s=time.get(Calendar.SECOND);
        value=String.format(Locale.US,"%02d:%02d:%02d",h,m,s);
        hour=h; minute=m; second=s;
        setContentDescription("Jam " + value + (nextAlarm.isEmpty() ? "" : ", alarm terdekat " + nextAlarm));
        invalidate();
    }
    void setLineMarker(boolean line) { if(lineMarker!=line) { lineMarker=line; invalidate(); } }
    void setTimerFinish(long finish) { if(timerFinish!=finish) { timerFinish=finish; invalidate(); } }
    void setNextAlarm(long when) {
        String label="";
        if(when>0) { Calendar c=Calendar.getInstance(); c.setTimeInMillis(when); label=String.format(Locale.US,"%02d:%02d",c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE)); }
        if(!nextAlarm.equals(label)) { nextAlarm=label; invalidate(); }
    }
    void setStopwatch(long elapsedMs, boolean paused) {
        long ms=Math.max(0,elapsedMs), totalSeconds=ms/1000;
        value=String.format(Locale.US,"%02d:%02d:%02d.%03d",totalSeconds/3600,(totalSeconds/60)%60,totalSeconds%60,ms%1000);
        hour=totalSeconds/3600; minute=(int)((totalSeconds/60)%60); second=(int)(totalSeconds%60);
        setContentDescription((paused ? "Stopwatch dijeda " : "Stopwatch ")+value); invalidate();
    }
    void setTimer(long remainingMs, boolean paused) {
        long seconds=Math.max(0,(remainingMs+999)/1000);
        value=String.format(Locale.US,"%02d:%02d:%02d",seconds/3600,(seconds/60)%60,seconds%60);
        hour=seconds/3600; minute=(int)((seconds/60)%60); second=(int)(seconds%60); setContentDescription((paused ? "Timer dijeda " : "Timer ")+value); invalidate();
    }
    // Reserve space for navigation and an inline, scrollable feature panel.
    static float frameGap(int width, int height, float density) {
        return Math.min(8f*density, Math.min(width,height)*.05f);
    }
    static float horizontalFrameGap(int width,float density) {
        int target=Math.round(48f*density);
        return Math.min(Math.max(0f,width/2f),ClockShadowGeometry.inset(density,target,target));
    }
    static float dialSize(int width, int height, float density, boolean editorOpen) {
        float gap=frameGap(width,height,density);
        return Math.max(0f,Math.min(width-2f*gap,height-2f*gap-(editorOpen ? 380f : 220f)*density));
    }
    void setCompact(boolean compact) { this.compact=compact; invalidate(); }
    void setEditorOpen(boolean open) { if (editorOpen != open) { editorOpen=open; invalidate(); } }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float density=getResources().getDisplayMetrics().density;
        float gap=frameGap(getWidth(),getHeight(),density);
        float horizontal=compact ? gap : horizontalFrameGap(getWidth(),density);
        RectF frame=new RectF(horizontal,gap,getWidth()-horizontal,getHeight()-gap);
        if (frame.width() <= 0 || frame.height() <= 0) return;
        if(compact) ClockSurfaceDrawable.drawPlate(canvas,frame,0f,card,dark,true,density,true,null,refined);
        else ClockSurfaceDrawable.drawProportionalPlate(canvas,frame,card,dark,true,density,true,null,refined);
        float size=compact ? Math.min(getWidth(),getHeight()) : dialSize(getWidth(),getHeight(),density,editorOpen);
        if (size <= 0) return;
        float cx=getWidth()/2f, cy=compact ? getHeight()/2f : gap+size/2f, radius=size*.43f;
        float innerRadius=radius*.76f;
        // A recessed outer well surrounds a raised, button-like central disc.
        ClockSurfaceDrawable.drawPlate(canvas,new RectF(cx-radius,cy-radius,cx+radius,cy+radius),radius,card,dark,true,density,true,null,refined);
        ClockSurfaceDrawable.drawPlate(canvas,new RectF(cx-innerRadius,cy-innerRadius,cx+innerRadius,cy+innerRadius),innerRadius,card,dark,false,density,true,null,refined);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        for (int i=0; i<60; i++) {
            double angle=Math.PI * 2 * i/60 - Math.PI/2;
            float inner=radius*(i%5==0 ? .84f : .89f), outer=radius*.94f;
            paint.setColor(i%5==0 ? ink : muted); paint.setStrokeWidth(Math.max(1f,size*(i%5==0 ? .007f : .003f)));
            canvas.drawLine(cx+(float)Math.cos(angle)*inner,cy+(float)Math.sin(angle)*inner,
                    cx+(float)Math.cos(angle)*outer,cy+(float)Math.sin(angle)*outer,paint);
        }
        paint.setColor(accent);
        if(lineMarker) {
            double[] degrees={ClockMarkerGeometry.hourDegrees(hour,minute,second),ClockMarkerGeometry.minuteDegrees(minute,second),ClockMarkerGeometry.secondDegrees(second)};
            float[] widths={Math.max(1.25f*density,size*.01f),Math.max(1.25f*density,size*.01f),Math.max(1.25f*density,size*.01f)};
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeCap(Paint.Cap.ROUND);
            for(int i=0;i<3;i++) {
                double angle=Math.toRadians(degrees[i]-90); float start=ClockMarkerGeometry.edge(innerRadius,radius,i), end=ClockMarkerGeometry.edge(innerRadius,radius,i+1);
                paint.setStrokeWidth(widths[i]); canvas.drawLine(cx+(float)Math.cos(angle)*start,cy+(float)Math.sin(angle)*start,
                        cx+(float)Math.cos(angle)*end,cy+(float)Math.sin(angle)*end,paint);
            }
            paint.setStyle(Paint.Style.FILL);
        } else {
            double angle=Math.PI*2*second/60-Math.PI/2;
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(Math.max(1.25f*density,size*.01f)); paint.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(cx+(float)Math.cos(angle)*innerRadius,cy+(float)Math.sin(angle)*innerRadius,
                    cx+(float)Math.cos(angle)*radius,cy+(float)Math.sin(angle)*radius,paint);
        }
        // Absolute finish time is meaningful only while the timer is running.
        if(timerFinish>0) {
            Calendar end=Calendar.getInstance(); end.setTimeInMillis(timerFinish);
            double angle=Math.toRadians(ClockMarkerGeometry.hourDegrees(end.get(Calendar.HOUR_OF_DAY),end.get(Calendar.MINUTE),end.get(Calendar.SECOND))-90);
            float orbit=innerRadius*.955f, markerRadius=innerRadius*.025f;
            paint.setStyle(Paint.Style.FILL); paint.setColor(accent);
            canvas.drawCircle(cx+(float)Math.cos(angle)*orbit,cy+(float)Math.sin(angle)*orbit,markerRadius,paint);
        }
        paint.setTypeface(doto); paint.setFontVariationSettings("'wght' 800"); paint.setTextSize(size*.105f); paint.setTextAlign(Paint.Align.CENTER);
        float maxWidth=radius*1.30f, width=paint.measureText(value);
        if (width>maxWidth) paint.setTextSize(paint.getTextSize()*maxWidth/width);
        Paint.FontMetrics metrics=paint.getFontMetrics();
        paint.setColor(ink); canvas.drawText(value,cx,cy-(metrics.ascent+metrics.descent)/2f,paint);
        if(!nextAlarm.isEmpty()) {
            paint.setTextSize(size*.055f); String label="Alarm "+nextAlarm;
            float labelWidth=paint.measureText(label); if(labelWidth>maxWidth) paint.setTextSize(paint.getTextSize()*maxWidth/labelWidth);
            paint.setColor(muted); canvas.drawText(label,cx,cy+size*.095f,paint);
        }
    }
}
