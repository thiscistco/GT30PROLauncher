package com.gt30pro.launcher;

import android.content.Context;
import android.content.res.AssetManager;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.io.InputStream;
import java.io.SequenceInputStream;

/** Keep the offline WebView dock aligned to the independently positioned native voice control. */
final class SharedDockStyles {
    private SharedDockStyles() {}
    static InputStream open(Context context, String path) throws IOException {
        AssetManager assets=context.getAssets();
        InputStream base=assets.open("super-app"+path);
        if (!"/super-app.css".equals(path)) return base;
        try {
            String icon=SharedAppearance.choice(context,SharedAppearance.ICON);
            String font=SharedAppearance.choice(context,SharedAppearance.FONT);
            android.util.DisplayMetrics metrics=context.getResources().getDisplayMetrics();
            float density=metrics.density>0f?metrics.density:1f;
            String searchMargin=String.format(java.util.Locale.US,"%.3f",SharedSearchGeometry.searchMarginPixels(metrics)/density);
            String css="\n:root { --button-scale:"+SharedAppearance.scale(icon)+"; --icon-scale:"+SharedAppearance.scale(icon)+"; --font-scale:"+SharedAppearance.scale(font)+"; --search-side-margin:"+searchMargin+"px; }\n";
            return new SequenceInputStream(new SequenceInputStream(base,assets.open("super-app/super-app-android.css")),new ByteArrayInputStream(css.getBytes(StandardCharsets.UTF_8)));
        }
        catch (IOException failure) { base.close(); throw failure; }
    }
}
