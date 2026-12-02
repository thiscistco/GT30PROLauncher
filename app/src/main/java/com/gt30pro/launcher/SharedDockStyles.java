package com.gt30pro.launcher;

import android.content.res.AssetManager;
import java.io.IOException;
import java.io.InputStream;
import java.io.SequenceInputStream;

/** Keep the offline WebView dock aligned to the independently positioned native voice control. */
final class SharedDockStyles {
    private SharedDockStyles() {}
    static InputStream open(AssetManager assets, String path) throws IOException {
        InputStream base=assets.open("super-app"+path);
        if (!"/super-app.css".equals(path)) return base;
        try { return new SequenceInputStream(base,assets.open("super-app/super-app-android.css")); }
        catch (IOException failure) { base.close(); throw failure; }
    }
}
