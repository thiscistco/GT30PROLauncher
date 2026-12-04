package com.gt30pro.launcher;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/** Size selector symbol: the same filled circle at three perceptible sizes. */
final class SettingsSizeIcon extends Drawable {
    private final int color,index;private int alpha=255;private ColorFilter filter;
    SettingsSizeIcon(int color,int index){this.color=color;this.index=index;}
    @Override public void draw(Canvas c){Rect b=getBounds();Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);p.setAlpha(alpha);p.setColorFilter(filter);float radius=Math.min(b.width(),b.height())*(.22f+index*.11f);c.drawCircle(b.exactCenterX(),b.exactCenterY(),radius,p);}
    @Override public void setAlpha(int v){alpha=v;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter v){filter=v;invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
