/*
 * Created by lrenjie
 */

package com.android.settings.fingerprint;

import android.content.Context;

import com.android.settings.R;
import com.android.settings.biometrics.fingerprint.FingerprintStatusPreferenceController;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.core.AbstractPreferenceController;
import com.android.settingslib.core.lifecycle.Lifecycle;
import com.android.settingslib.search.SearchIndexable;

import java.util.ArrayList;
import java.util.List;

@SearchIndexable(forTarget = SearchIndexable.ALL & ~SearchIndexable.ARC)
public class FingerprintDashboardFragment extends DashboardFragment {
    private static final String TAG = "FingerprintDashboardFragment";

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
        return R.xml.fingerprint_settings;
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        final Lifecycle lifecycle = getSettingsLifecycle();
        //controllers.add(new FingerprintStatusPreferenceController(context, "fingerprint_management"));
        return controllers;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
        new BaseSearchIndexProvider(R.xml.fingerprint_settings) {
            @Override
            public List<AbstractPreferenceController> createPreferenceControllers(
                    Context context) {
                final List<AbstractPreferenceController> controllers = new ArrayList<>();
                return controllers;
            }

            @Override
            protected boolean isPageSearchEnabled(Context context) {
                return true;
            }
        };
}
