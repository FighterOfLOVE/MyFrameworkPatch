package com.android.settings.tiantong;

import androidx.preference.Preference;

import android.content.Context;
import android.content.Intent;
import android.content.ComponentName;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

public class tiantongTutorialController extends BasePreferenceController {

    public tiantongTutorialController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public CharSequence getSummary() {
        return mContext.getString(R.string.tiantong_tutorial_summary);
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (android.text.TextUtils.equals(getPreferenceKey(), preference.getKey())) {
            Intent broadcastIntent = new Intent("com.aoro.APP_START_ACTION");
            broadcastIntent.setComponent(new ComponentName("com.android.systemui", "com.android.systemui.aoro.AoroReceiver"));
            mContext.sendBroadcast(broadcastIntent);
            return true;
        }
        return false;
    }
}
