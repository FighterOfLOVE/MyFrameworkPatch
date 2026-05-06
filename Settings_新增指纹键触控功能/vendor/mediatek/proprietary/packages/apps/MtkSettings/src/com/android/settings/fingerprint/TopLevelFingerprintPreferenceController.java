/*
 * Created by lrenjie
 */

package com.android.settings.fingerprint;

import android.content.Context;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

public class TopLevelFingerprintPreferenceController extends BasePreferenceController {

    public TopLevelFingerprintPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
       return AVAILABLE;
    }
}
