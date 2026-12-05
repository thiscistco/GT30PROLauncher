package com.gt30pro.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** A tiny rounded-line charging mark. */
final class BatteryBoltView extends View {
    static final float WIDTH_MM = 2.8125f;
    static final float HEIGHT_MM = 3.9375f;
    private final android.graphics.drawable.Drawable bolt;

    BatteryBoltView(Context context) {
        super(context);
        bolt=context.getDrawable(R.drawable.ic_battery_bolt).mutate();
        bolt.setTint(0xFFFFFFFF);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        setClickable(false);
    }

    void setColor(int color) {
        bolt.setTint(color);
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        bolt.setBounds(0,0,getWidth(),getHeight());
        bolt.draw(canvas);
    }
}
