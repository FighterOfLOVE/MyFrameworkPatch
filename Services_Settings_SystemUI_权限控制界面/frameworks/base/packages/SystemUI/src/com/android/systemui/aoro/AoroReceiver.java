/**
 * Create by lrenjie
 */
package com.android.systemui.aoro;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.hardware.usb.UsbManager;
import android.net.Uri;
import android.provider.Settings;
import android.util.Log;

public class AoroReceiver extends BroadcastReceiver {
    private static final String TAG = "AoroReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();

        if ("android.provider.Telephony.SECRET_CODE".equals(action)) {
            Uri uri = intent.getData();
            if (uri == null) {
                return;
            }
            String permissonControlSecretcode = Settings.Global.getString(context.getContentResolver(), "permisson_control_secretcode");
            if (permissonControlSecretcode.equals(uri.getHost())) {
                Intent settingsIntent = new Intent("android.settings.action.PermissionSettings");
                settingsIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(settingsIntent);
            }
        }
    }
}