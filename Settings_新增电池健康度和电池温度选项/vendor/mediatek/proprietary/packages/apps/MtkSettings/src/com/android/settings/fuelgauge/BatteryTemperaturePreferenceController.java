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

public class BatteryTemperaturePreferenceController extends BasePreferenceController {

    public BatteryTemperaturePreferenceController(Context context, String preferenceKey) {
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
            int temperature = batteryStatus.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
            if(temperature > 300)
                return mContext.getString(R.string.battery_temperature_status_high);
            else
                return mContext.getString(R.string.battery_temperature_status_low);
        }
        return mContext.getString(R.string.battery_temperature_status_low);
    }
}
