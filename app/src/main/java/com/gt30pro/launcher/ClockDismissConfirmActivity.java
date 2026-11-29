package com.gt30pro.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowManager;

/** Notification stop is confirmed without silencing the active alarm on cancellation. */
public final class ClockDismissConfirmActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        setTheme(android.R.style.Theme_Translucent_NoTitleBar);
        super.onCreate(state);
        if(Build.VERSION.SDK_INT>=27) { setShowWhenLocked(true); setTurnScreenOn(true); }
        else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        int id=getIntent().getIntExtra("id",0);
        AppUi ui=new AppUi(this);
        AlertDialog dialog=ui.dialog(this)
                .setMessage(id==0 ? "Hentikan pemberitahuan timer?" : "Hentikan alarm ini?")
                .setNegativeButton("Batal",(d,w)->finish())
                .setPositiveButton("Hentikan",(d,w)->{
                    NotificationManager manager=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
                    manager.cancel(id==0 ? 2000000 : 1000000+id);
                    finish();
                }).show();
        if(dialog.getWindow()!=null) {
            dialog.getWindow().getDecorView().setLayerType(android.view.View.LAYER_TYPE_SOFTWARE,null);
            dialog.getWindow().setBackgroundDrawable(new ClockSurfaceDrawable(getResources().getDisplayMetrics().density,ui.card,ui.dark,false,true));
        }
        dialog.setOnCancelListener(d->finish());
    }
}
