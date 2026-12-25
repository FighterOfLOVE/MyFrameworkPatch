package com.android.settings;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.RemoteException;
import android.util.Log;
import android.widget.Toast;

import androidx.preference.ListPreference;
import androidx.preference.Preference;

import com.android.settingslib.core.instrumentation.Instrumentable;

import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import vendor.mediatek.hardware.nvram.V1_0.INvram;

public class KteBootSwitchFragment extends SettingsPreferenceFragment
        implements Preference.OnPreferenceClickListener {

    private static final String TAG = "KteBootSwitch";
    private static final String BOOT_LOGO_PREF_KEY = "boot_logo";
    private static final String BOOT_ANIMATION_PREF_KEY = "boot_animation";
    private static final String SAVER_PREF_KEY = "saver";

    private static final String AP_CFG_CUSTOM_FILE_BOOT_LOGO_FLAG_LID =
            "/vendor/nvdata/APCFG/APRDEB/PRODUCT_INFO";
    private static final int PRODUCT_INFO_SIZE = 1024;
    private static final int BOOT_LOGO_INDEX = 553;
    private static final int BOOT_ANIMATION_INDEX = 554;
    private static final int BOOT_SHUTDOWN_INDEX = 555;
    private static final int BOOT_SWITCH_MAX_VALUE = 1;

    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService mExecutor = Executors.newSingleThreadExecutor();

    private ListPreference mBootLogoPref;
    private ListPreference mBootAnimationPref;
    private Preference mSavePref;
    private INvram mAgent;
    private byte[] mProductInfo;
    private boolean mSaving;

    @Override
    public int getMetricsCategory() {
        return Instrumentable.METRICS_CATEGORY_UNKNOWN;
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        Log.i(TAG, "KTE_BOOTSWITCH onCreatePreferences");
        addPreferencesFromResource(R.xml.boot_switch_activity);
        mBootLogoPref = findPreference(BOOT_LOGO_PREF_KEY);
        mBootAnimationPref = findPreference(BOOT_ANIMATION_PREF_KEY);
        mSavePref = findPreference(SAVER_PREF_KEY);
        mSavePref.setOnPreferenceClickListener(this);
        setPreferencesEnabled(false);
        loadProductInfo();
    }

    @Override
    public void onDestroy() {
        mExecutor.shutdownNow();
        super.onDestroy();
    }

    @Override
    public boolean onPreferenceClick(Preference preference) {
        if (SAVER_PREF_KEY.equals(preference.getKey()) && !mSaving) {
            saveProductInfo();
            return true;
        }
        return false;
    }

    private void loadProductInfo() {
        Log.i(TAG, "KTE_BOOTSWITCH loadProductInfo start");
        mExecutor.execute(() -> {
            INvram agent = null;
            byte[] data = null;
            String buff = null;
            try {
                agent = INvram.getService();
                Log.i(TAG, "KTE_BOOTSWITCH INvram.getService()=" + agent);
                if (agent != null) {
                    buff = agent.readFileByName(
                            AP_CFG_CUSTOM_FILE_BOOT_LOGO_FLAG_LID, PRODUCT_INFO_SIZE);
                    Log.i(TAG, "KTE_BOOTSWITCH readFileByName length="
                            + (buff == null ? -1 : buff.length()));
                    data = parseHex(buff);
                }
            } catch (RemoteException | RuntimeException e) {
                Log.w(TAG, "KTE_BOOTSWITCH read product info failed", e);
            }
            final INvram loadedAgent = agent;
            final byte[] loadedData = data;
            mMainHandler.post(() -> {
                if (!isAdded()) {
                    Log.w(TAG, "KTE_BOOTSWITCH loadProductInfo callback ignored, not added");
                    return;
                }
                mAgent = loadedAgent;
                mProductInfo = loadedData;
                boolean valid = mProductInfo != null
                        && mProductInfo.length == PRODUCT_INFO_SIZE;
                Log.i(TAG, "KTE_BOOTSWITCH loadProductInfo valid=" + valid
                        + " bytes553_555=" + dumpSwitchBytes(mProductInfo));
                if (valid) {
                    initValues();
                } else {
                    Log.w(TAG, "KTE_BOOTSWITCH invalid product info");
                }
                setPreferencesEnabled(valid);
            });
        });
    }

    private void initValues() {
        int logoValue = getCurrentValue(BOOT_LOGO_INDEX);
        int animValue = getCurrentValue(BOOT_ANIMATION_INDEX);
        mBootLogoPref.setValue(String.valueOf(logoValue));
        mBootAnimationPref.setValue(String.valueOf(animValue));
        Log.i(TAG, "KTE_BOOTSWITCH initValues raw553=" + (mProductInfo[BOOT_LOGO_INDEX] & 0xFF)
                + " raw554=" + (mProductInfo[BOOT_ANIMATION_INDEX] & 0xFF)
                + " shownLogo=" + logoValue + " shownAnim=" + animValue);
    }

    private int getCurrentValue(int index) {
        int value = mProductInfo[index] & 0xFF;
        if (value > BOOT_SWITCH_MAX_VALUE) {
            Log.w(TAG, "KTE_BOOTSWITCH value[" + index + "]=" + value + " clamped to 0");
            return 0;
        }
        return value;
    }

    private static String dumpSwitchBytes(byte[] data) {
        if (data == null || data.length != PRODUCT_INFO_SIZE) {
            return "invalid";
        }
        return (data[BOOT_LOGO_INDEX] & 0xFF) + "_"
                + (data[BOOT_ANIMATION_INDEX] & 0xFF) + "_"
                + (data[BOOT_SHUTDOWN_INDEX] & 0xFF);
    }

    private void saveProductInfo() {
        mSaving = true;
        mSavePref.setTitle(R.string.saving);
        setPreferencesEnabled(false);

        final int bootLogoValue = getSelectedValue(mBootLogoPref);
        final int bootAnimationValue = getSelectedValue(mBootAnimationPref);
        final INvram agent = mAgent;
        final byte[] productInfo = mProductInfo;
        Log.i(TAG, "KTE_BOOTSWITCH saveProductInfo start logo=" + bootLogoValue
                + " anim=" + bootAnimationValue + " agent=" + agent
                + " dataLen=" + (productInfo == null ? -1 : productInfo.length));

        mExecutor.execute(() -> {
            boolean success = false;
            byte[] updatedData = null;
            try {
                if (agent != null && productInfo != null
                        && productInfo.length == PRODUCT_INFO_SIZE) {
                    updatedData = productInfo.clone();
                    updatedData[BOOT_LOGO_INDEX] = (byte) bootLogoValue;
                    updatedData[BOOT_ANIMATION_INDEX] = (byte) bootAnimationValue;
                    ArrayList<Byte> dataArray = new ArrayList<>(PRODUCT_INFO_SIZE);
                    for (byte value : updatedData) {
                        dataArray.add(value);
                    }
                    byte writeRet = agent.writeFileByNamevec(
                            AP_CFG_CUSTOM_FILE_BOOT_LOGO_FLAG_LID,
                            PRODUCT_INFO_SIZE, dataArray);
                    Log.i(TAG, "KTE_BOOTSWITCH writeFileByNamevec ret=" + writeRet
                            + " bytes553_555=" + dumpSwitchBytes(updatedData));
                    success = true;
                    try {
                        String verify = agent.readFileByName(
                                AP_CFG_CUSTOM_FILE_BOOT_LOGO_FLAG_LID, PRODUCT_INFO_SIZE);
                        byte[] verifyData = parseHex(verify);
                        if (verifyData != null) {
                            Log.i(TAG, "KTE_BOOTSWITCH save verify bytes553_555="
                                    + dumpSwitchBytes(verifyData));
                        } else {
                            Log.w(TAG, "KTE_BOOTSWITCH save verify parse failed length="
                                    + (verify == null ? -1 : verify.length()));
                        }
                    } catch (RemoteException | RuntimeException e) {
                        Log.w(TAG, "KTE_BOOTSWITCH save verify read failed", e);
                    }
                } else {
                    Log.w(TAG, "KTE_BOOTSWITCH save skipped, agent or data invalid");
                }
            } catch (RemoteException | RuntimeException e) {
                Log.w(TAG, "KTE_BOOTSWITCH write product info failed", e);
            }
            final boolean result = success;
            final byte[] resultData = updatedData;
            mMainHandler.post(() -> {
                if (!isAdded()) {
                    Log.w(TAG, "KTE_BOOTSWITCH save callback ignored, not added");
                    return;
                }
                if (result && resultData != null) {
                    mProductInfo = resultData;
                }
                mSaving = false;
                mSavePref.setTitle(R.string.menu_save);
                boolean valid = mProductInfo != null
                        && mProductInfo.length == PRODUCT_INFO_SIZE;
                setPreferencesEnabled(valid);
                Log.i(TAG, "KTE_BOOTSWITCH save finished result=" + result);
                Toast.makeText(getContext(), result ? R.string.save_success : R.string.save_fail,
                        Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void setPreferencesEnabled(boolean enabled) {
        if (mBootLogoPref != null) {
            mBootLogoPref.setEnabled(enabled);
        }
        if (mBootAnimationPref != null) {
            mBootAnimationPref.setEnabled(enabled);
        }
        if (mSavePref != null) {
            mSavePref.setEnabled(enabled);
        }
    }

    private static int getSelectedValue(ListPreference preference) {
        if (preference != null && preference.getValue() != null) {
            try {
                int value = Integer.parseInt(preference.getValue());
                if (value >= 0 && value <= BOOT_SWITCH_MAX_VALUE) {
                    return value;
                }
            } catch (NumberFormatException e) {
                Log.w(TAG, "invalid selected value: " + preference.getValue());
            }
        }
        return 0;
    }

    private static byte[] parseHex(String hex) {
        if (hex == null) {
            Log.w(TAG, "KTE_BOOTSWITCH parseHex null");
            return null;
        }
        String value = hex.trim();
        if (value.length() != PRODUCT_INFO_SIZE * 2) {
            Log.w(TAG, "KTE_BOOTSWITCH parseHex invalid length=" + value.length());
            return null;
        }
        byte[] out = new byte[PRODUCT_INFO_SIZE];
        for (int i = 0; i < out.length; i++) {
            int high = Character.digit(value.charAt(i * 2), 16);
            int low = Character.digit(value.charAt(i * 2 + 1), 16);
            if (high < 0 || low < 0) {
                Log.w(TAG, "KTE_BOOTSWITCH parseHex invalid char at " + (i * 2));
                return null;
            }
            out[i] = (byte) ((high << 4) | low);
        }
        return out;
    }
}
