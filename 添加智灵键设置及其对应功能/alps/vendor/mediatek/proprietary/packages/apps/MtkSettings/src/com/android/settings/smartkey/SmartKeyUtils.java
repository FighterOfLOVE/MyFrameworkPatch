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
import android.provider.Settings;
import android.util.ArrayMap;
import android.util.ArraySet;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.Set;

public final class SmartKeyUtils {

    public static final String GLOBAL_KEY_POC = "smart_key_poc";
    public static final String GLOBAL_KEY_FLASHLIGHT = "smart_key_flashlight";
    public static final String GLOBAL_KEY_CAMERA = "smart_key_camera";
    public static final String GLOBAL_KEY_SCREENSHOT = "smart_key_screenshot";
    public static final String GLOBAL_KEY_SOS = "smart_key_sos";
    public static final String KEY_SOS_NUMBER = "smart_key_sos_number";

    public static final String PREF_KEY_POC = "smart_key_poc";
    public static final String PREF_KEY_FLASHLIGHT = "smart_key_flashlight";
    public static final String PREF_KEY_CAMERA = "smart_key_camera";
    public static final String PREF_KEY_SCREENSHOT = "smart_key_screenshot";
    public static final String PREF_KEY_SOS = "smart_key_sos";

    public static final String FUNCTION_POC = "poc";
    public static final String FUNCTION_FLASHLIGHT = "flashlight";
    public static final String FUNCTION_CAMERA = "camera";
    public static final String FUNCTION_SCREENSHOT = "screenshot";
    public static final String FUNCTION_SOS = "sos";

    public static final Map<String, String> PREF_KEY_TO_FUNCTION;

    public static final Map<String, String> FUNCTION_TO_GLOBAL_KEY;

    public static final String[] FUNCTION_GLOBAL_KEYS = {
            GLOBAL_KEY_POC,
            GLOBAL_KEY_FLASHLIGHT,
            GLOBAL_KEY_CAMERA,
            GLOBAL_KEY_SCREENSHOT,
            GLOBAL_KEY_SOS,
    };

    static {
        final Map<String, String> prefMap = new ArrayMap<>();
        prefMap.put(PREF_KEY_POC, FUNCTION_POC);
        prefMap.put(PREF_KEY_FLASHLIGHT, FUNCTION_FLASHLIGHT);
        prefMap.put(PREF_KEY_CAMERA, FUNCTION_CAMERA);
        prefMap.put(PREF_KEY_SCREENSHOT, FUNCTION_SCREENSHOT);
        prefMap.put(PREF_KEY_SOS, FUNCTION_SOS);
        PREF_KEY_TO_FUNCTION = Collections.unmodifiableMap(prefMap);

        final Map<String, String> globalMap = new ArrayMap<>();
        globalMap.put(FUNCTION_POC, GLOBAL_KEY_POC);
        globalMap.put(FUNCTION_FLASHLIGHT, GLOBAL_KEY_FLASHLIGHT);
        globalMap.put(FUNCTION_CAMERA, GLOBAL_KEY_CAMERA);
        globalMap.put(FUNCTION_SCREENSHOT, GLOBAL_KEY_SCREENSHOT);
        globalMap.put(FUNCTION_SOS, GLOBAL_KEY_SOS);
        FUNCTION_TO_GLOBAL_KEY = Collections.unmodifiableMap(globalMap);
    }

    /** Functions that cannot be enabled together. */
    public static final Set<String> EXCLUSIVE_FUNCTIONS = Collections.unmodifiableSet(
            new ArraySet<>(Arrays.asList(
                    FUNCTION_CAMERA, FUNCTION_SCREENSHOT, FUNCTION_SOS)));

    private SmartKeyUtils() {
    }

    public static String functionForPrefKey(String prefKey) {
        return PREF_KEY_TO_FUNCTION.get(prefKey);
    }

    public static String globalKeyForFunction(String function) {
        return FUNCTION_TO_GLOBAL_KEY.get(function);
    }

    private static int defaultValueForFunction(String function) {
        return FUNCTION_POC.equals(function) ? 1 : 0;
    }

    public static boolean isFunctionSelected(ContentResolver cr, String function) {
        final String key = globalKeyForFunction(function);
        if (key == null) {
            return false;
        }
        return Settings.Global.getInt(cr, key, defaultValueForFunction(function)) != 0;
    }

    public static Set<String> getEnabledFunctions(ContentResolver cr) {
        final Set<String> result = new ArraySet<>();
        for (String function : FUNCTION_TO_GLOBAL_KEY.keySet()) {
            if (isFunctionSelected(cr, function)) {
                result.add(function);
            }
        }
        return result;
    }

    public static Set<String> setFunctionEnabled(ContentResolver cr, String function,
            boolean enabled) {
        final String key = globalKeyForFunction(function);
        if (key == null) {
            return getEnabledFunctions(cr);
        }
        if (enabled && EXCLUSIVE_FUNCTIONS.contains(function)) {
            for (String exclusive : EXCLUSIVE_FUNCTIONS) {
                if (!exclusive.equals(function)) {
                    final String exclusiveKey = globalKeyForFunction(exclusive);
                    if (exclusiveKey != null) {
                        Settings.Global.putInt(cr, exclusiveKey, 0);
                    }
                }
            }
        }
        Settings.Global.putInt(cr, key, enabled ? 1 : 0);
        return getEnabledFunctions(cr);
    }

    public static String getSosNumber(ContentResolver cr) {
        final String value = Settings.Global.getString(cr, KEY_SOS_NUMBER);
        return value == null ? "" : value;
    }

    public static boolean putSosNumber(ContentResolver cr, String value) {
        return Settings.Global.putString(cr, KEY_SOS_NUMBER, value == null ? "" : value);
    }

    public static boolean isSosSelected(ContentResolver cr) {
        return isFunctionSelected(cr, FUNCTION_SOS);
    }
}
