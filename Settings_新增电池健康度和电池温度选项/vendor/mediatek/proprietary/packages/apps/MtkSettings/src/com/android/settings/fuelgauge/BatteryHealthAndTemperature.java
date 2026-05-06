/*
 * add by lrenjie
 */

package com.android.settings.fuelgauge;

import android.content.Context;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.core.AbstractPreferenceController;
import com.android.settingslib.core.lifecycle.Lifecycle;
import com.android.settingslib.search.SearchIndexable;

import java.util.ArrayList;
import java.util.List;

import android.app.settings.SettingsEnums;

@SearchIndexable
public class BatteryHealthAndTemperature extends DashboardFragment {

    public static final String TAG = "BatteryHealthAndTemperature";

    @Override
    public int getMetricsCategory() {
        return 0;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.battery_health_and_temperature;
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        return buildPreferenceControllers(context, getSettingsLifecycle());
    }

    private static List<AbstractPreferenceController> buildPreferenceControllers(
            Context context, Lifecycle lifecycle) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        return controllers;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
        new BaseSearchIndexProvider(R.xml.battery_health_and_temperature) {
            @Override
            public List<AbstractPreferenceController> createPreferenceControllers(
                    Context context) {
                return buildPreferenceControllers(context, null);
            }
        };
}
