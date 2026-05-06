/**
 * create by lrenjie
 */
package com.android.settings.ethernet;

import android.content.Context;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.Preference;
import androidx.preference.SwitchPreference;

import com.android.settings.core.BasePreferenceController;
import com.android.settings.overlay.FeatureFactory;
import android.os.SystemProperties;

public class EtherentCoexistenceController extends BasePreferenceController implements
        Preference.OnPreferenceChangeListener {

    private static final String VIEW_KEY = "etherent_coexistence";

    public EtherentCoexistenceController(Context context) {
        super(context, VIEW_KEY);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean isSliceable() {
        return TextUtils.equals(getPreferenceKey(), VIEW_KEY);
    }

    @Override
    public boolean isPublicSlice() {
        return true;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        ((SwitchPreference) preference).setChecked("1".equals(SystemProperties.get("persist.sys.etherent_coexistence", "0")));
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        final boolean vBool = (Boolean) newValue;
        SystemProperties.set("persist.sys.etherent_coexistence", vBool ? "1" : "0");
        return true;
    }
}