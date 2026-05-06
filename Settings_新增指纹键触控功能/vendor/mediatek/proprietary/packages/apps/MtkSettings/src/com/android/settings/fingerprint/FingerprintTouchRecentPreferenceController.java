/*
 * Created by lrenjie
 */

package com.android.settings.fingerprint;

import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

public class FingerprintTouchRecentPreferenceController extends TogglePreferenceController {

    private static final String TAG = "FingerprintTouchRecentPreferenceController";
    private static final String TOUCH_HOME = "fingerprint_touch_home";
    private static final String TOUCH_RECENT = "fingerprint_touch_recent";
    private static final String TOUCH_CAMERA = "fingerprint_touch_camera";
    private static final String TOUCH_ANSWER = "fingerprint_touch_answer";

    private Preference mPreference;

    private SettingsObserver mSettingsObserver;

    public FingerprintTouchRecentPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);

        if (mSettingsObserver == null) {
            mSettingsObserver = new SettingsObserver();
        }
        mContext.getContentResolver().registerContentObserver(
                Settings.Global.getUriFor(TOUCH_RECENT), 
                false, 
                mSettingsObserver
        );
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        Log.d(TAG, "displayPreference");
        if (isAvailable()) {
            mPreference = screen.findPreference(getPreferenceKey());
        }
    }

    @Override
    public boolean isChecked() {
        boolean flag = Settings.Global.getInt(mContext.getContentResolver(), TOUCH_RECENT, 0) != 0;
        Log.d(TAG, "isChecked =" + flag);
        return flag;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        if(isChecked){
            Settings.Global.putInt(mContext.getContentResolver(), TOUCH_HOME, 0);
            Settings.Global.putInt(mContext.getContentResolver(), TOUCH_CAMERA, 0);
            Settings.Global.putInt(mContext.getContentResolver(), TOUCH_ANSWER, 0);
        }
        boolean flag = Settings.Global.putInt(mContext.getContentResolver(), TOUCH_RECENT, isChecked ? 1 : 0);
        Log.d(TAG, "setChecked =" + flag);
        return flag;
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        preference.setEnabled(getAvailabilityStatus() != DISABLED_DEPENDENT_SETTING);
    }

    private class SettingsObserver extends ContentObserver {
        public SettingsObserver() {
            super(new Handler(Looper.getMainLooper()));
        }

        @Override
        public void onChange(boolean selfChange) {
            super.onChange(selfChange);
            if(mPreference != null)
                updateState(mPreference);
        }
    }
}
