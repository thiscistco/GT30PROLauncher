package com.gt30pro.launcher;

import android.graphics.drawable.StateListDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Raised voice plates stay inside the unchanged touch bounds. */
final class VoiceButtonStyle {
    private VoiceButtonStyle() { }
    static int voiceIconInset(int size) { return Math.max(0,Math.round(size*(18f/76f))); }
    static void applyVoice(View view,AppUi ui) {
        float density=view.getResources().getDisplayMetrics().density;
        StateListDrawable states=new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed},new VoiceToggleDrawable(density,ui.control,ui.dark,true));
        GradientDrawable focus=new GradientDrawable();focus.setShape(GradientDrawable.RECTANGLE);focus.setCornerRadius(1000f);
        focus.setColor(android.graphics.Color.TRANSPARENT);focus.setStroke(Math.max(1,Math.round(2*density)),ui.ink);
        LayerDrawable focused=new LayerDrawable(new Drawable[]{new VoiceToggleDrawable(density,ui.control,ui.dark,false),focus});
        int x=Math.round(3*density),y=Math.round(12*density);focused.setLayerInset(1,x,y,x,y);
        states.addState(new int[]{android.R.attr.state_focused},focused);
        states.addState(new int[]{},new VoiceToggleDrawable(density,ui.control,ui.dark,false));
        view.setStateListAnimator(null);view.setElevation(0);view.setTranslationZ(0);view.setForeground(null);
        view.setBackgroundTintList(null);view.setLayerType(View.LAYER_TYPE_SOFTWARE,null);view.setBackground(states);
    }
    static void apply(View view,AppUi ui) {
        float density=view.getResources().getDisplayMetrics().density;
        StateListDrawable states=new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed},new ClockSurfaceDrawable(density,ui.control,ui.dark,true,false,36f,null,true,false));
        GradientDrawable focus=new GradientDrawable();focus.setShape(GradientDrawable.OVAL);focus.setColor(android.graphics.Color.TRANSPARENT);
        focus.setStroke(Math.max(1,Math.round(2*density)),ui.ink);
        LayerDrawable focused=new LayerDrawable(new Drawable[]{new VoiceRaisedDrawable(density,ui.control,ui.dark),focus});
        int inset=Math.round(3*density);focused.setLayerInset(1,inset,inset,inset,inset);
        states.addState(new int[]{android.R.attr.state_focused},focused);
        states.addState(new int[]{},new VoiceRaisedDrawable(density,ui.control,ui.dark));
        view.setStateListAnimator(null);view.setElevation(0);view.setTranslationZ(0);view.setForeground(null);
        view.setBackgroundTintList(null);view.setLayerType(View.LAYER_TYPE_SOFTWARE,null);view.setBackground(states);
    }
}
