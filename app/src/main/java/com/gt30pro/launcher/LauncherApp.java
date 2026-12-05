package com.gt30pro.launcher;

/** Application entry point used to retain diagnostics across Activity crashes. */
public final class LauncherApp extends android.app.Application {
    @Override public void onCreate() {
        super.onCreate();
        CrashLog.install(this);
    }
}