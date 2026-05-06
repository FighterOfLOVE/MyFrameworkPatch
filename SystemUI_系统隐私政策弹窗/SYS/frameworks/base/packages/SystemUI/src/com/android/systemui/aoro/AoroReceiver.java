/**
 * Create by lrj
 */
package com.android.systemui.aoro;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.util.Log;

public class AoroReceiver extends BroadcastReceiver {
    private static final String TAG = "AoroReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if ("android.intent.action.BOOT_COMPLETED".equals(intent.getAction())) {
            if (Settings.Global.getInt(context.getContentResolver(), "privacy_policy_confirmation", 0) == 0) {
                Intent policyIntent = new Intent(context, PrivacyPolicyConfirmActivity.class);
                policyIntent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                    Intent.FLAG_ACTIVITY_CLEAR_TOP |
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                );
                context.startActivity(policyIntent);
            }
        }
    }
}