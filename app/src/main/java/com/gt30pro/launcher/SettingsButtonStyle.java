package com.gt30pro.launcher;

import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;

/** Settings controls keep their dimensions; pressed/selected surfaces remain recessed. */
final class SettingsButtonStyle {
    private SettingsButtonStyle() { }
    static void apply(View view,AppUi ui) {
        float density=view.getResources().getDisplayMetrics().density;
        StateListDrawable states=new StateListDrawable();
        Drawable pressed=new SettingsRaisedDrawable(density,ui.control,ui.dark,true);
        states.addState(new int[]{android.R.attr.state_pressed},pressed);
        states.addState(new int[]{android.R.attr.state_focused,android.R.attr.state_selected},focused(density,ui,true));
        states.addState(new int[]{android.R.attr.state_selected},new SettingsRaisedDrawable(density,ui.control,ui.dark,true));
        states.addState(new int[]{android.R.attr.state_focused},focused(density,ui,false));
        states.addState(new int[]{},new SettingsRaisedDrawable(density,ui.control,ui.dark,false));
        view.setStateListAnimator(null);view.setElevation(0);view.setTranslationZ(0);view.setForeground(null);
        view.setBackgroundTintList(null);view.setLayerType(View.LAYER_TYPE_SOFTWARE,null);view.setBackground(states);
    }
    private static Drawable focused(float density,AppUi ui,boolean selected) {
        GradientDrawable ring=new GradientDrawable();ring.setColor(android.graphics.Color.TRANSPARENT);
        ring.setCornerRadius(24f*density);ring.setStroke(Math.max(1,Math.round(2*density)),ui.ink);
        Drawable plate=selected?new SettingsRaisedDrawable(density,ui.control,ui.dark,true):new SettingsRaisedDrawable(density,ui.control,ui.dark,false);
        LayerDrawable layers=new LayerDrawable(new Drawable[]{plate,ring});int inset=Math.round(5*density);layers.setLayerInset(1,inset,inset,inset,inset);return layers;
    }
}
