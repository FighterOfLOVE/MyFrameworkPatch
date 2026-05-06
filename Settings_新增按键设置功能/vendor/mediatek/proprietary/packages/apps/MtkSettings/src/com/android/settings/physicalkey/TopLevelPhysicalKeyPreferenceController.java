/*
 * Created by lrenjie
 */

package com.android.settings.physicalkey;

import android.content.Context;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

public class TopLevelPhysicalKeyPreferenceController extends BasePreferenceController {

    public TopLevelPhysicalKeyPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
       return AVAILABLE;
    }
}
