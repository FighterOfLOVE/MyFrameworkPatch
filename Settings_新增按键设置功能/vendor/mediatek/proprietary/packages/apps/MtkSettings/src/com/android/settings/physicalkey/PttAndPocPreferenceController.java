/*
 * Created by lrenjie
 */

package com.android.settings.physicalkey;

import android.content.Context;
import android.provider.Settings;
import android.util.Log;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

public class PttAndPocPreferenceController extends TogglePreferenceController {

    private static final String TAG = "PttAndPocPreferenceController";
    private static final String KEY_PTT_POC = "key_ptt_poc";

    public PttAndPocPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public boolean isChecked() {
        boolean flag = Settings.Global.getInt(mContext.getContentResolver(), KEY_PTT_POC, 1) != 0;
        Log.d(TAG, "isChecked =" + flag);
        return flag;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        boolean flag = Settings.Global.putInt(mContext.getContentResolver(), KEY_PTT_POC, isChecked ? 1 : 0);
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
    }
}
