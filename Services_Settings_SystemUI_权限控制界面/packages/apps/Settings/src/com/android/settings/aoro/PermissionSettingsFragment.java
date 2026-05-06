/**
 * Create by lrenjie
 */
package com.android.settings.aoro;

import android.app.AlertDialog;
import android.app.Dialog;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.hardware.usb.UsbManager;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreference;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.core.AbstractPreferenceController;
import com.android.settingslib.core.instrumentation.MetricsFeatureProvider;
import com.android.settingslib.core.lifecycle.Lifecycle;
import com.android.settingslib.search.SearchIndexable;

import java.util.ArrayList;
import java.util.List;

@SearchIndexable(forTarget = SearchIndexable.ALL & ~SearchIndexable.ARC)
public class PermissionSettingsFragment extends DashboardFragment {

    private static final String TAG = "PermissionSettings";
    private static final int METRICS_CATEGORY = 1752;

    private static final String KEY_INSTALL_APPS = "install_apps";
    private static final String KEY_WIFI = "wifi_permission";
    private static final String KEY_BLUETOOTH = "bluetooth_permission";
    private static final String KEY_USB = "usb_permission";
    private static final String KEY_PASSWORD = "command_password";

    private Context mContext;

    @Override
    public int getMetricsCategory() {
        return METRICS_CATEGORY;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.permission_settings;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        return buildPreferenceControllers(context, getSettingsLifecycle(), this);
    }

    private static List<AbstractPreferenceController> buildPreferenceControllers(
            Context context, Lifecycle lifecycle, PermissionSettingsFragment fragment) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        return controllers;
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupPreferenceBindings();
    }

    private void setupPreferenceBindings() {
        SwitchPreference installAppsPref = findPreference(KEY_INSTALL_APPS);
        if (installAppsPref != null) {
            boolean installEnabled = Settings.Global.getInt(getContext().getContentResolver(), "install_permission_control", 0) == 1;
            installAppsPref.setChecked(installEnabled);
            installAppsPref.setOnPreferenceChangeListener((preference, newValue) -> {
                boolean enabled = (boolean) newValue;
                Settings.Global.putInt(getContext().getContentResolver(), "install_permission_control", enabled ? 1 : 0);
                return true;
            });
        }

        SwitchPreference wifiPref = findPreference(KEY_WIFI);
        if (wifiPref != null) {
            boolean wifiEnabled = Settings.Global.getInt(getContext().getContentResolver(), "wifi_permission_control", 0) == 1;
            wifiPref.setChecked(wifiEnabled);
            wifiPref.setOnPreferenceChangeListener((preference, newValue) -> {
                boolean enabled = (boolean) newValue;
                if(enabled){
                    WifiManager wifiManager = getContext().getSystemService(WifiManager.class);
                    wifiManager.setWifiEnabled(false);
                }
                Settings.Global.putInt(getContext().getContentResolver(), "wifi_permission_control", enabled ? 1 : 0);
                return true;
            });
        }

        SwitchPreference bluetoothPref = findPreference(KEY_BLUETOOTH);
        if (bluetoothPref != null) {
            boolean btEnabled = Settings.Global.getInt(getContext().getContentResolver(), "bluetooth_permission_control", 0) == 1;
            bluetoothPref.setChecked(btEnabled);
            bluetoothPref.setOnPreferenceChangeListener((preference, newValue) -> {
                boolean enabled = (boolean) newValue;
                if(enabled){
                    BluetoothAdapter bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
                    bluetoothAdapter.disable();
                }
                Settings.Global.putInt(getContext().getContentResolver(), "bluetooth_permission_control", enabled ? 1 : 0);
                return true;
            });
        }

        SwitchPreference usbPref = findPreference(KEY_USB);
        if (usbPref != null) {
            boolean usbEnabled = Settings.Global.getInt(getContext().getContentResolver(), "usb_permission_control", 0) == 1;
            usbPref.setChecked(usbEnabled);
            usbPref.setOnPreferenceChangeListener((preference, newValue) -> {
                boolean enabled = (boolean) newValue;
                if(enabled){
                    UsbManager usbManager = getContext().getSystemService(UsbManager.class);
                    usbManager.setScreenUnlockedFunctions(UsbManager.FUNCTION_NONE);
                }
                Settings.Global.putInt(getContext().getContentResolver(), "usb_permission_control", enabled ? 1 : 0);
                return true;
            });
        }

        Preference passwordPref = findPreference(KEY_PASSWORD);
        if (passwordPref != null) {
            passwordPref.setOnPreferenceClickListener(preference -> {
                showPasswordDialog();
                return true;
            });
        }
    }

    private void showPasswordDialog() {
        final EditText input = new EditText(getActivity());
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint(R.string.password_hint);
        new AlertDialog.Builder(getActivity())
            .setTitle(R.string.change_command_password)
            .setView(input)
            .setPositiveButton(R.string.confirm, (dialog, which) -> {
                String newPassword = input.getText().toString();
                Settings.Global.putString(getContext().getContentResolver(), "permisson_control_secretcode", newPassword);
                Toast.makeText(getActivity(), R.string.password_changed, Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton(R.string.cancel, null)
            .show();
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.permission_settings) {
                @Override
                public List<AbstractPreferenceController> createPreferenceControllers(
                        Context context) {
                    return buildPreferenceControllers(context, null, null);
                }
            };
}