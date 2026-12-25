/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.smartkey;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreference;

import com.android.settings.core.BasePreferenceController;
import com.android.settingslib.core.lifecycle.LifecycleObserver;
import com.android.settingslib.core.lifecycle.events.OnPause;
import com.android.settingslib.core.lifecycle.events.OnResume;

import java.util.Map;
import java.util.Set;

public class SmartKeySwitchPreferenceController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener, LifecycleObserver, OnResume, OnPause {

    private final ContentResolver mContentResolver;
    private final String mFunction;
    private final ContentObserver mContentObserver;
    private PreferenceScreen mScreen;

    public SmartKeySwitchPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
        mContentResolver = context.getContentResolver();
        mFunction = SmartKeyUtils.functionForPrefKey(preferenceKey);
        mContentObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean selfChange) {
                refreshFromSettings();
            }
        };
    }

    @Override
    public int getAvailabilityStatus() {
        return mFunction == null ? UNSUPPORTED_ON_DEVICE : AVAILABLE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mScreen = screen;
        final Preference preference = screen.findPreference(getPreferenceKey());
        if (preference != null) {
            preference.setOnPreferenceChangeListener(this);
        }
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (preference instanceof SwitchPreference && mFunction != null) {
            ((SwitchPreference) preference).setChecked(
                    SmartKeyUtils.isFunctionSelected(mContentResolver, mFunction));
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (mFunction == null) {
            return false;
        }
        final boolean enabled = (Boolean) newValue;
        final Set<String> values =
                SmartKeyUtils.setFunctionEnabled(mContentResolver, mFunction, enabled);
        refreshSiblingSwitches(values);
        refreshSosNumberVisibility(values);
        return true;
    }

    @Override
    public void onResume() {
        for (String key : SmartKeyUtils.FUNCTION_GLOBAL_KEYS) {
            mContentResolver.registerContentObserver(
                    Settings.Global.getUriFor(key),
                    false /* notifyForDescendants */,
                    mContentObserver);
        }
    }

    @Override
    public void onPause() {
        mContentResolver.unregisterContentObserver(mContentObserver);
    }

    private void refreshFromSettings() {
        if (mScreen == null) {
            return;
        }
        final Set<String> values = SmartKeyUtils.getEnabledFunctions(mContentResolver);
        refreshSiblingSwitches(values);
        refreshSosNumberVisibility(values);
    }

    private void refreshSiblingSwitches(Set<String> values) {
        if (mScreen == null) {
            return;
        }
        for (Map.Entry<String, String> entry : SmartKeyUtils.PREF_KEY_TO_FUNCTION.entrySet()) {
            final Preference pref = mScreen.findPreference(entry.getKey());
            if (pref instanceof SwitchPreference) {
                ((SwitchPreference) pref).setChecked(values.contains(entry.getValue()));
            }
        }
    }

    private void refreshSosNumberVisibility(Set<String> values) {
        if (mScreen == null) {
            return;
        }
        final Preference sosNumber = mScreen.findPreference(SmartKeyUtils.KEY_SOS_NUMBER);
        if (sosNumber != null) {
            sosNumber.setVisible(values.contains(SmartKeyUtils.FUNCTION_SOS));
        }
    }
}
