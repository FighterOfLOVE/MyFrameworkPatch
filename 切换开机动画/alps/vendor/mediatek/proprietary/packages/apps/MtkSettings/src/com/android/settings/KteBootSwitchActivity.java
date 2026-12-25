package com.android.settings;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

public class KteBootSwitchActivity extends SettingsActivity {

    private static final String TAG = "KteBootSwitch";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Intent intent = getIntent();
        Log.i(TAG, "KTE_BOOTSWITCH Activity onCreate intent=" + intent);
        if (intent != null) {
            intent.setAction(null);
            intent.putExtra(EXTRA_SHOW_FRAGMENT, KteBootSwitchFragment.class.getName());
            intent.putExtra(EXTRA_SHOW_FRAGMENT_TITLE_RESID, R.string.boot_switch);
        }
        super.onCreate(savedInstanceState);
        Log.i(TAG, "KTE_BOOTSWITCH Activity onCreate done");
    }

    @Override
    protected boolean isValidFragment(String fragmentName) {
        return KteBootSwitchFragment.class.getName().equals(fragmentName)
                || super.isValidFragment(fragmentName);
    }
}
