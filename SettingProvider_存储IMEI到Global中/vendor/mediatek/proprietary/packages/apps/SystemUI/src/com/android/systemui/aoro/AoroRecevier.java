/*
 * Created by lrenjie
 */

package com.android.systemui.aoro;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.util.Log;

public class AoroRecevier extends BroadcastReceiver {
    private static final String TAG = "AoroRecevier";
    private TelephonyManager mTelephonyManager;
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_SIM_STATE_CHANGED.equals(intent.getAction())) {
            mTelephonyManager = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);

            int slotIndex = intent.getIntExtra("android.telephony.extra.SLOT_INDEX", -1);
            int simState = mTelephonyManager.getSimState(slotIndex);
            Log.d(TAG, "slotIndex=" + slotIndex + ", simState=" + simState);
            if (simState == TelephonyManager.SIM_STATE_READY) {
                saveImeiToSettings(context, slotIndex);
            } else if (simState == TelephonyManager.SIM_STATE_ABSENT) {
                clearImeiFromSettings(context, slotIndex);
            }
        }
    }

    private void saveImeiToSettings(Context context, int slotIndex) {
        try {
            String imei = mTelephonyManager.getImei(slotIndex);
            if (imei != null && !imei.isEmpty()) {
                String key = "device_imei_" + slotIndex;
                Settings.Global.putString(context.getContentResolver(), key, imei);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error:", e);
        }
    }
    
    private void clearImeiFromSettings(Context context, int slotIndex) {
        try {
            String key = "device_imei_" + slotIndex;
            Settings.Global.putString(context.getContentResolver(), key, null);
        } catch (Exception e) {
            Log.e(TAG, "Error:", e);
        }
    }
    
}