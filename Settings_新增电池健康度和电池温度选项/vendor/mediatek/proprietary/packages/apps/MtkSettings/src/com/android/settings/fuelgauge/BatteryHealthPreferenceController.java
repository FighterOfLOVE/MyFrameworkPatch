/*
 * add by lrenjie
 */
package com.android.settings.fuelgauge;

import android.content.Context;
import android.os.Build;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;

public class BatteryHealthPreferenceController extends BasePreferenceController {

    public BatteryHealthPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public CharSequence getSummary() {
        IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batteryStatus = mContext.registerReceiver(null, filter);
        if (batteryStatus != null) {
            int health = batteryStatus.getIntExtra(BatteryManager.EXTRA_HEALTH, -1);
            switch (health) {
                case BatteryManager.BATTERY_HEALTH_UNKNOWN:
                    return mContext.getString(R.string.battery_health_status_good);
                case BatteryManager.BATTERY_HEALTH_GOOD:
                    return mContext.getString(R.string.battery_health_status_excellent);
                case BatteryManager.BATTERY_HEALTH_OVERHEAT:
                    return mContext.getString(R.string.battery_health_status_bad);
                case BatteryManager.BATTERY_HEALTH_DEAD:
                    return mContext.getString(R.string.battery_health_status_bad);
                case BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE:
                    return mContext.getString(R.string.battery_health_status_bad);
                case BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE:
                    return mContext.getString(R.string.battery_health_status_bad);
                case BatteryManager.BATTERY_HEALTH_COLD:
                    return mContext.getString(R.string.battery_health_status_good);
            }
        }
        return mContext.getString(R.string.battery_health_status_excellent);
    }
}
