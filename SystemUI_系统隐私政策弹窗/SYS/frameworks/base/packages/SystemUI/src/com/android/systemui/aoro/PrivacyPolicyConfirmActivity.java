/**
 * Create by lrj
 */
package com.android.systemui.aoro;

import android.app.Activity;
import android.content.ContentResolver;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.android.systemui.res.R;

public class PrivacyPolicyConfirmActivity extends Activity {
    private static final String TAG = "PrivacyPolicyConfirm";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().addFlags(
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON 
        );

        setContentView(R.layout.privacy_policy);

        Button confirmBtn = findViewById(R.id.btn_confirm);
        confirmBtn.setOnClickListener(v -> handleConfirmation());
    }

    private void handleConfirmation() {
        ContentResolver resolver = getContentResolver();
        try {
            Settings.Global.putInt(resolver, "privacy_policy_confirmation", 1);
            Log.i(TAG, "Privacy policy confirmed by user");
            finish();
        } catch (SecurityException e) {
            Log.e(TAG, "Failed to write confirmation flag", e);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }
}