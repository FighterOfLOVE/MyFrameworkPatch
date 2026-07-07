package com.android.systemui.aoro;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class AoroReceiver extends BroadcastReceiver {
    private static final String TAG = "AoroReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        if ("com.aoro.APP_START_ACTION".equals(intent.getAction())) {
            NavigationTutorialDialog.show(context);
        }
    }
}
