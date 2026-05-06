/*
 * Created by lrenjie
 */

package com.android.settings.physicalkey;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.provider.Settings;
import android.util.Log;

import com.android.settings.R;
import com.android.settings.widget.RadioButtonPickerFragment;
import com.android.settingslib.widget.CandidateInfo;

import java.util.ArrayList;
import java.util.List;

public class CustomKeySettings extends RadioButtonPickerFragment {

    private static final String TAG = "CustomKeySettings";

    private Context mContext;

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        mContext = context;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.custom_key_settings;
    }

    @Override
    public int getMetricsCategory() {
        return 0;
    }

    @Override
    protected List<? extends CandidateInfo> getCandidates() {
        final String[] entries = entries();
        final int[] values = keys();
        final List<CustomKeyCandidateInfo> candidates = new ArrayList<>();

        if (entries == null || entries.length <= 0) return null;
        if (values == null || values.length != entries.length) {
            throw new IllegalArgumentException("Entries and values must be of the same length.");
        }

        for (int i = 0; i < entries.length; i++) {
            candidates.add(new CustomKeyCandidateInfo(entries[i], values[i]));
        }

        return candidates;
    }

    private String[] entries() {
        return getResources().getStringArray(R.array.custom_key_entries);
    }

    private int[] keys() {
        return getResources().getIntArray(R.array.custom_key_values);
    }

    @Override
    protected String getDefaultKey() {
        int key = Settings.Global.getInt(mContext.getContentResolver(), "key_aya601_customization", 1);
        return String.valueOf(key);
    }

    @Override
    protected boolean setDefaultKey(String key) {
        try {
            int keyValue = Integer.parseInt(key);
            Settings.Global.putInt(mContext.getContentResolver(), "key_aya601_customization", keyValue);
            return true;
        } catch (NumberFormatException e) {
            Log.e(TAG, "Invalid key format: " + key, e);
            return false;
        }
    }

    @Override
    protected void onSelectionPerformed(boolean success) {
        super.onSelectionPerformed(success);

        getActivity().finish();
    }

    private final class CustomKeyCandidateInfo extends CandidateInfo {
        private final String name;
        private final int key;

        CustomKeyCandidateInfo(String title, int value) {
            super(true);

            name = title;
            key = value;
        }

        @Override
        public CharSequence loadLabel() {
            return name;
        }

        @Override
        public Drawable loadIcon() {
            return null;
        }

        @Override
        public String getKey() {
            return String.valueOf(key);
        }
    }
}
