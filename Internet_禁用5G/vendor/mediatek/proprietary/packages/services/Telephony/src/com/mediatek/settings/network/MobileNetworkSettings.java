/*
 * Copyright (C) 2006 The Android Open Source Project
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

package com.mediatek.settings.network;

import static android.provider.Telephony.Carriers.ENFORCE_MANAGED_URI;

import android.app.ActionBar;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DialogFragment;
import android.app.Fragment;
import android.app.FragmentManager;
import android.app.ProgressDialog;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.ContentObserver;
import android.database.Cursor;
import android.net.ConnectivityManager;
import android.net.NetworkTemplate;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.PersistableBundle;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.UserManager;
import android.preference.ListPreference;
import android.preference.Preference;
import android.preference.PreferenceCategory;
import android.preference.PreferenceFragment;
import android.preference.PreferenceScreen;
import android.preference.SwitchPreference;
import android.provider.Settings;
import android.sysprop.SetupWizardProperties;
import android.telecom.PhoneAccountHandle;
import android.telecom.TelecomManager;
import android.telephony.CarrierConfigManager;
import android.telephony.PhoneStateListener;
import android.telephony.ServiceState;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.telephony.data.ApnSetting;
import android.telephony.euicc.EuiccManager;
import android.telephony.ims.ProvisioningManager;
import android.telephony.ims.feature.ImsFeature;
import android.telephony.ims.feature.MmTelFeature;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import com.android.ims.ImsConfig;
import com.android.ims.ImsConnectionStateListener;
import com.android.ims.ImsException;
import com.android.ims.ImsManager;
import com.android.ims.ImsServiceClass;
import com.android.internal.logging.MetricsLogger;
import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.internal.telephony.Phone;
import com.android.internal.telephony.PhoneConstants;
import com.android.internal.telephony.TelephonyIntents;
import com.android.phone.R;

/// M: Add for operator config changed.
import com.mediatek.common.carrierexpress.CarrierExpressManager;
import com.mediatek.ims.MtkImsConnectionStateListener;
import com.mediatek.ims.internal.MtkImsManager;
import com.mediatek.ims.internal.MtkImsManagerEx;
import com.mediatek.internal.telephony.FemtoCellInfo;
import com.mediatek.internal.telephony.MtkIccCardConstants;
import com.mediatek.internal.telephony.MtkIccCardConstants.CardType;
import com.mediatek.internal.telephony.MtkPhoneConstants;
import com.mediatek.internal.telephony.MtkRILConstants;
import com.mediatek.internal.telephony.MtkSubscriptionManager;
import com.mediatek.internal.telephony.RadioCapabilitySwitchUtil;
import com.mediatek.internal.telephony.ratconfiguration.RatConfiguration;
import com.mediatek.phone.ext.DefaultMobileNetworkSettingsExt.PrefTag;
import com.mediatek.phone.ext.ExtensionManager;
import com.mediatek.telephony.MtkTelephonyManagerEx;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

import mediatek.telephony.MtkCarrierConfigManager;

/**
 * "Mobile network settings" screen.  This screen lets you
 * enable/disable mobile data, and control data roaming and other
 * network-specific mobile data features.  It's used on non-voice-capable
 * tablets as well as regular phone devices.
 *
 * Note that this Activity is part of the phone app, even though
 * you reach it from the "Wireless & Networks" section of the main
 * Settings app.  It's not part of the "Call settings" hierarchy that's
 * available from the Phone app (see CallFeaturesSetting for that.)
 */

public class MobileNetworkSettings extends Activity  {

    private static final String LOG_TAG = "MobileNetworkSettings";

    // CID of the device.
    private static final String KEY_CID = "ro.boot.cid";
    // System Property which is used to decide whether the default eSIM UI will be shown,
    // the default value is false.
    private static final String KEY_ENABLE_ESIM_UI_BY_DEFAULT =
            "esim.enable_esim_system_ui_by_default";

    private static final String LEGACY_ACTION_CONFIGURE_PHONE_ACCOUNT =
            "android.telecom.action.CONNECTION_SERVICE_CONFIGURE";

    // fragment tag for roaming data dialog
    private static final String ROAMING_TAG = "RoamingDialogFragment";

    @Override
    protected void onNewIntent(Intent intent) {
        setIntent(intent);
        MobileNetworkFragment fragment = (MobileNetworkFragment) getFragmentManager()
                .findFragmentById(R.id.network_setting_content);
        if (fragment != null) {
            fragment.onIntentUpdate(intent);
        }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        Log.d(LOG_TAG, "onCreate");
        super.onCreate(savedInstanceState);
        setContentView(R.layout.mtk_network_setting);

        FragmentManager fragmentManager = getFragmentManager();

        Fragment fragment = fragmentManager.findFragmentByTag(ROAMING_TAG);
        if (fragment != null) {
            Log.d(LOG_TAG, "onCreate, remove previous roaming dialog.");
            fragmentManager.beginTransaction().remove(fragment).commitNowAllowingStateLoss();
        }

        fragment = fragmentManager.findFragmentById(R.id.network_setting_content);
        if (fragment == null) {
            fragmentManager.beginTransaction()
                    .add(R.id.network_setting_content, new MobileNetworkFragment())
                    .commit();
        }
    }

    @Override
    public boolean onOptionsItemSelected(final MenuItem item) {
        final int itemId = item.getItemId();
        switch (itemId) {
            // Respond to the action bar's Up/Home button
            case android.R.id.home:
                finish();
                return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /**
     * Returns true if Wifi calling is enabled for at least one subscription.
     */
    public static boolean isWifiCallingEnabled(Context context) {
        SubscriptionManager subManager = context.getSystemService(SubscriptionManager.class);
        if (subManager == null) {
            Log.e(MobileNetworkFragment.LOG_TAG,
                    "isWifiCallingEnabled: couldn't get system service.");
            return false;
        }
        for (int subId : subManager.getActiveSubscriptionIdList()) {
            if (isWifiCallingEnabled(context, subId)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns true if Wifi calling is enabled for the specific subscription with id {@code subId}.
     */
    public static boolean isWifiCallingEnabled(Context context, int subId) {
        final PhoneAccountHandle simCallManager =
                TelecomManager.from(context).getSimCallManagerForSubscription(subId);
        final int phoneId = SubscriptionManager.getSlotIndex(subId);

        boolean isWfcEnabled;
        if (simCallManager != null) {
            Intent intent = MobileNetworkSettings.buildPhoneAccountConfigureIntent(
                    context, simCallManager);
            PackageManager pm = context.getPackageManager();
            isWfcEnabled = intent != null
                    && !pm.queryIntentActivities(intent, 0 /* flags */).isEmpty();
        } else {
            ImsManager imsMgr = ImsManager.getInstance(context, phoneId);
            isWfcEnabled = imsMgr != null
                    && imsMgr.isWfcEnabledByPlatform()
                    && imsMgr.isWfcProvisionedOnDevice()
                    && isImsServiceStateReady(imsMgr);
        }

        return isWfcEnabled;
    }

    /**
     * Whether to show the entry point to eUICC settings.
     *
     * <p>We show the entry point on any device which supports eUICC as long as either the eUICC
     * was ever provisioned (that is, at least one profile was ever downloaded onto it), or if
     * the user has enabled development mode.
     */
    public static boolean showEuiccSettings(Context context) {
        EuiccManager euiccManager =
                (EuiccManager) context.getSystemService(Context.EUICC_SERVICE);
        if (!euiccManager.isEnabled()) {
            return false;
        }

        ContentResolver cr = context.getContentResolver();

        TelephonyManager tm =
                (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
        String currentCountry = tm.getNetworkCountryIso().toLowerCase();
        String supportedCountries =
                Settings.Global.getString(cr, Settings.Global.EUICC_SUPPORTED_COUNTRIES);
        boolean inEsimSupportedCountries = false;
        if (TextUtils.isEmpty(currentCountry)) {
            inEsimSupportedCountries = true;
        } else if (!TextUtils.isEmpty(supportedCountries)) {
            List<String> supportedCountryList =
                    Arrays.asList(TextUtils.split(supportedCountries.toLowerCase(), ","));
            if (supportedCountryList.contains(currentCountry)) {
                inEsimSupportedCountries = true;
            }
        }
        final boolean esimIgnoredDevice =
                SetupWizardProperties.esim_cid_ignore()
                        .contains(SystemProperties.get(KEY_CID, null));
        final boolean enabledEsimUiByDefault =
                SystemProperties.getBoolean(KEY_ENABLE_ESIM_UI_BY_DEFAULT, true);
        final boolean euiccProvisioned =
                Settings.Global.getInt(cr, Settings.Global.EUICC_PROVISIONED, 0) != 0;
        final boolean inDeveloperMode =
                Settings.Global.getInt(cr, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) != 0;

        return (inDeveloperMode || euiccProvisioned
                || (!esimIgnoredDevice && enabledEsimUiByDefault && inEsimSupportedCountries));
    }

    /**
     * Whether to show the Enhanced 4G LTE settings in search result.
     *
     * <p>We show this settings if the VoLTE can be enabled by this device and the carrier app
     * doesn't set {@link CarrierConfigManager#KEY_HIDE_ENHANCED_4G_LTE_BOOL} to false.
     */
    public static boolean hideEnhanced4gLteSettings(Context context) {
        final CarrierConfigManager carrierConfigManager = new CarrierConfigManager(context);
        final List<SubscriptionInfo> sil =
                SubscriptionManager.from(context).getActiveSubscriptionInfoList(true);
        // Check all active subscriptions. We only hide the button if it's disabled for all
        // active subscriptions.
        if (sil != null) {
            for (SubscriptionInfo subInfo : sil) {
                int phoneId = SubscriptionManager.getPhoneId(subInfo.getSubscriptionId());
                ImsManager imsManager = ImsManager.getInstance(context, phoneId);
                PersistableBundle carrierConfig = carrierConfigManager.getConfigForSubId(
                        subInfo.getSubscriptionId());
                if ((imsManager.isVolteEnabledByPlatform()
                        && imsManager.isVolteProvisionedOnDevice())
                        || carrierConfig.getBoolean(
                        CarrierConfigManager.KEY_HIDE_ENHANCED_4G_LTE_BOOL)) {
                    return false;
                }
            }
        }

        return true;
    }

    /**
     * Returns if DPC APNs are enforced.
     */
    public static boolean isDpcApnEnforced(Context context) {
        try (Cursor enforceCursor = context.getContentResolver().query(ENFORCE_MANAGED_URI,
                null, null, null, null)) {
            if (enforceCursor == null || enforceCursor.getCount() != 1) {
                return false;
            }
            enforceCursor.moveToFirst();
            return enforceCursor.getInt(0) > 0;
        }
    }

    private static boolean isImsServiceStateReady(ImsManager imsMgr) {
        boolean isImsServiceStateReady = false;

        try {
            if (imsMgr != null && imsMgr.getImsServiceState() == ImsFeature.STATE_READY) {
                isImsServiceStateReady = true;
            }
        } catch (ImsException ex) {
            Log.e(MobileNetworkFragment.LOG_TAG,
                    "Exception when trying to get ImsServiceStatus: " + ex);
        }

        Log.d(MobileNetworkFragment.LOG_TAG, "isImsServiceStateReady=" + isImsServiceStateReady);
        return isImsServiceStateReady;
    }


    private static Intent buildPhoneAccountConfigureIntent(
            Context context, PhoneAccountHandle accountHandle) {
        Intent intent = buildConfigureIntent(
                context, accountHandle, TelecomManager.ACTION_CONFIGURE_PHONE_ACCOUNT);

        if (intent == null) {
            // If the new configuration didn't work, try the old configuration intent.
            intent = buildConfigureIntent(
                    context, accountHandle, LEGACY_ACTION_CONFIGURE_PHONE_ACCOUNT);
            if (intent != null) {
                Log.w(MobileNetworkFragment.LOG_TAG,
                        "Phone account using old configuration intent: " + accountHandle);
            }
        }
        return intent;
    }

    private static Intent buildConfigureIntent(
            Context context, PhoneAccountHandle accountHandle, String actionStr) {
        if (accountHandle == null || accountHandle.getComponentName() == null
                || TextUtils.isEmpty(accountHandle.getComponentName().getPackageName())) {
            return null;
        }

        // Build the settings intent.
        Intent intent = new Intent(actionStr);
        intent.setPackage(accountHandle.getComponentName().getPackageName());
        intent.addCategory(Intent.CATEGORY_DEFAULT);
        intent.putExtra(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, accountHandle);

        // Check to see that the phone account package can handle the setting intent.
        PackageManager pm = context.getPackageManager();
        List<ResolveInfo> resolutions = pm.queryIntentActivities(intent, 0);
        if (resolutions.size() == 0) {
            intent = null;  // set no intent if the package cannot handle it.
        }

        return intent;
    }

    public static class MobileNetworkFragment extends PreferenceFragment implements
            Preference.OnPreferenceChangeListener, RoamingDialogFragment.RoamingDialogListener {

        // debug data
        private static final String LOG_TAG = "NetworkSettings";
        private static final boolean DBG = true;

        private static final String PROP_CMCC_LIGHT_CUST_SUPPORT = "ro.vendor.cmcc_light_cust_support";
        private static final String PROP_VZW_DEVICE_TYPE = "persist.vendor.vzw_device_type";

        public static final int DISABLE_2G_MODE_INVALID = -1;
        public static final int DISABLE_2G_MODE_DISABLED = 0;
        public static final int DISABLE_2G_MODE_ENABLED = 1;

        public static final int FEMTOCELL_MODE_INVALID = -1;
        public static final int FEMTOCELL_MODE_CONNECT_TO_ALL = 0;
        public static final int FEMTOCELL_MODE_CONNECT_TO_NO_OPEN = 1;
        public static final int FEMTOCELL_MODE_CONNECT_TO_ALLOWED = 2;

        public static final int FEMTOCELL_STATE_NONE = 0;
        public static final int FEMTOCELL_STATE_ATT_GETTING_LIST = 1;
        public static final int FEMTOCELL_STATE_ATT_SELECTING_CELL = 2;
        public static final int FEMTOCELL_STATE_VZW_GETTING_MODE = 3;
        public static final int FEMTOCELL_STATE_VZW_SETTING_MODE = 4;
        public static final int FEMTOCELL_STATE_DONE = 10;
        public static final int FEMTOCELL_STATE_FAILED = 11;

        public static final int REQUEST_CODE_EXIT_ECM = 17;

        // Number of last phone number digits shown in Euicc Setting tab
        private static final int NUM_LAST_PHONE_DIGITS = 4;

        //String keys for preference lookup
        private static final String BUTTON_PREFERED_NETWORK_MODE = "preferred_network_mode_key";
        private static final String BUTTON_ROAMING_KEY = "button_roaming_key";
        private static final String BUTTON_CDMA_LTE_DATA_SERVICE_KEY = "cdma_lte_data_service_key";
        private static final String BUTTON_ENABLED_NETWORKS_KEY = "enabled_networks_key";
        private static final String BUTTON_4G_LTE_KEY = "enhanced_4g_lte";
        private static final String BUTTON_CARRIER_SETTINGS_KEY = "carrier_settings_key";
        private static final String BUTTON_CDMA_SYSTEM_SELECT_KEY = "cdma_system_select_key";
        private static final String BUTTON_CDMA_SUBSCRIPTION_KEY = "cdma_subscription_key";
        private static final String BUTTON_CARRIER_SETTINGS_EUICC_KEY =
                "carrier_settings_euicc_key";
        private static final String BUTTON_WIFI_CALLING_KEY = "wifi_calling_key";
        private static final String BUTTON_VIDEO_CALLING_KEY = "video_calling_key";
        private static final String BUTTON_MOBILE_DATA_ENABLE_KEY = "mobile_data_enable";
        private static final String BUTTON_DATA_USAGE_KEY = "data_usage_key";
        private static final String BUTTON_ADVANCED_OPTIONS_KEY = "advanced_options";
        private static final String CATEGORY_CALLING_KEY = "calling";
        private static final String CATEGORY_GSM_APN_EXPAND_KEY = "category_gsm_apn_key";
        private static final String CATEGORY_CDMA_APN_EXPAND_KEY = "category_cdma_apn_key";
        private static final String BUTTON_GSM_APN_EXPAND_KEY = "button_gsm_apn_key";
        private static final String BUTTON_CDMA_APN_EXPAND_KEY = "button_cdma_apn_key";

        private static final String BUTTON_BILLING_CYCLE_KEY = "billing_cycle_key";
        private static final String BUTTON_MMS_MESSAGE_KEY = "mms_message_key";
        private static final String BUTTON_DATA_DURING_CALLS_KEY = "data_during_calls_key";
        private static final String BUTTON_ENABLE_5G_KEY = "enable_5g_key";
        private static final String BUTTON_ENABLE_4G_DATA_KEY = "enable_4g_data_key";
        private static final String BUTTON_CONTACT_DISCOVERY_OPT_IN_KEY = "contact_discovery_opt_in_key";
        private static final String BUTTON_PLMN_SETTINGS_KEY = "plmn_settings_key";
        private static final String BUTTON_AUTO_SELECT_NETWORKTYPE_KEY = "auto_select_network_type_key";
        private static final String BUTTON_TMO_PREFERRED_NETWORK_MODE_KEY = "tmo_preferred_network_mode_key";
        private static final String BUTTON_VZW_PREFERRED_NETWORK_MODE_KEY = "vzw_preferred_network_mode_key";
        private static final String BUTTON_ATT_DISABLE_2G_KEY = "att_disable_2g_key";
        private static final String BUTTON_ATT_FEMTOCELL_KEY = "att_femtocell_key";
        private static final String BUTTON_VZW_FEMTOCELL_KEY = "vzw_femtocell_key";

        private static final String BUTTON_SPRINT_ROAMING_KEY = "sprint_roaming_key";
        private static final String BUTTON_VF_ENABLE_4PT5G_KEY = "vf_enable_4pt5g_key";

        private final BroadcastReceiver mPhoneChangeReceiver = new PhoneChangeReceiver();
        private final ContentObserver mDpcEnforcedContentObserver = new DpcApnEnforcedObserver();

        static final int preferredNetworkMode = Phone.PREFERRED_NT_MODE;

        //Information about logical "up" Activity
        private static final String UP_ACTIVITY_PACKAGE = "com.android.settings";
        private static final String UP_ACTIVITY_CLASS =
                "com.android.settings.Settings$WirelessSettingsActivity";

        //Information that needs to save into Bundle.
        private static final String EXPAND_ADVANCED_FIELDS = "expand_advanced_fields";
        //Intent extra to indicate expand all fields.
        private static final String EXPAND_EXTRA = "expandable";

        private SubscriptionManager mSubscriptionManager;
        private TelephonyManager mTelephonyManager;
        private CarrierConfigManager mCarrierConfigManager;
        private int mSubId;
        private int mPhoneId;

        //UI objects
        private AdvancedOptionsPreference mAdvancedOptions;
        private ListPreference mButtonPreferredNetworkMode;
        private ListPreference mButtonEnabledNetworks;
        private RestrictedSwitchPreference mButtonDataRoam;
        private SwitchPreference mButton4glte;
        private Preference mLteDataServicePref;
        private Preference mEuiccSettingsPref;
        private PreferenceCategory mCallingCategory;
        private Preference mWiFiCallingPref;
        private SwitchPreference mVideoCallingPref;
        private NetworkSelectListPreference mButtonNetworkSelect;
        private MobileDataPreference mMobileDataPref;
        //private DataUsagePreference mDataUsagePref;
        private BillingCyclePreference mBillingCyclePref;
        private SwitchPreference mMmsMessagePref;
        private SwitchPreference mDataDuringCallsPref;
        private SwitchPreference mEnable5gPref;
        private SwitchPreference mEnable4gDataPref;
        private SwitchPreference mContactDiscoveryOptInPref;
        private PlmnSettingsPreference mPlmnSettingsPref;
        private Preference mAutoSelectNetworkTypePref;
        private SwitchPreference mVfEnable4pt5gPref;
        private Preference mSprintRoamingPref;
        private SwitchPreference mAttDisable2gPref;
        private Preference mAttFemtocellPref;
        private ListPreference mTmoNetworkModePref;
        private ListPreference mVzwNetworkModePref;
        private ListPreference mVzwFemtocellPref;

        private DialogFragment mRoamingDialogFragment;
        private Dialog mEnhanced4gLteDialog;
        private Dialog mDataDuringCallsDialog;
        private Dialog mAttDisable2gDialog;
        private Dialog mTmoDisable2gDialog;

        private List<SubscriptionInfo> mActiveSubInfos;

        private UserManager mUm;
        private ImsManager mImsMgr;
        private MyHandler mHandler;
        private boolean mOkClicked;
        private boolean mExpandAdvancedFields;

        //GsmUmts options and Cdma options
        GsmUmtsOptions mGsmUmtsOptions;
        CdmaOptions mCdmaOptions;

        private Preference mClickedPreference;
        private boolean mShow4GForLTE = false;
        private boolean mIsGlobalCdma;
        private boolean mOnlyAutoSelectInHomeNW;
        private boolean mUnavailable;

        private boolean mIsInCall = false;
        private boolean mSimOnOffEnabled = false;
        private boolean mIsSimOn = false;
        private boolean mIsRadioOn = false;
        private CardType mCdmaCardType = CardType.UNKNOW_CARD;
        private String mIccCardType = null;

        private int mPhoneType;
        private boolean mShowCdmaOption = false;
        private boolean mIsLteOnCdma = false;

        private boolean mIsWfcFromIms = false;
        private boolean mIsWfcOn = false;

        private boolean mIs5gSupported = false;

        private int mDisable2gMode = DISABLE_2G_MODE_INVALID;

        private int mFemtocellState = FEMTOCELL_STATE_NONE;
        private List<FemtoCellInfo> mFemtocellList;
        private int mFemtocellCount = 0;
        private int mFemtocellIndex = 0;
        private int mFemtocellMode = FEMTOCELL_MODE_INVALID;
        private ProgressDialog mFemtocellDialog = null;

        private class MyPhoneStateListener extends PhoneStateListener {
            private int mSubId = SubscriptionManager.INVALID_SUBSCRIPTION_ID;
            private TelephonyManager mTelephonyManager = null;

            @Override
            public void onRadioPowerStateChanged(int state) {
                if (DBG) log("onRadioPowerStateChanged: state=" + state);
                boolean radioOn = (state == TelephonyManager.RADIO_POWER_ON);
                if (radioOn != mIsRadioOn) {
                    mIsRadioOn = radioOn;
                    updateScreenStatus();
                }
            }

            @Override
            public void onServiceStateChanged(ServiceState serviceState) {
                if (DBG) log("onServiceStateChanged: serviceState=" + serviceState);
                if (mGsmUmtsOptions != null) {
                    mGsmUmtsOptions.updateSummary();
                }
            }

            /**
             * Listen to different subId if it's changed.
             */
            protected void updateSubscriptionId(int subId, TelephonyManager tm) {
                if (subId == mSubId) {
                    return;
                }

                if (mTelephonyManager != null) {
                    mTelephonyManager.listen(this, PhoneStateListener.LISTEN_NONE);
                    mTelephonyManager = null;
                    mSubId = SubscriptionManager.INVALID_SUBSCRIPTION_ID;
                }

                // Now, listen to new subId if it's valid. register the listener with
                // mTelephonyManager instance created for the new subId.
                if (SubscriptionManager.isValidSubscriptionId(subId)) {
                    mSubId = subId;
                    mTelephonyManager = tm;
                    mTelephonyManager.listen(this, getListenedPhoneState());
                }
            }
        }

        private final MyPhoneStateListener mPhoneStateListener = new MyPhoneStateListener();

        @Override
        public void onPositiveButtonClick(DialogFragment dialog) {
            mTelephonyManager.setDataRoamingEnabled(true);
            mButtonDataRoam.setChecked(true);
        }

        @Override
        public void onViewCreated(View view, Bundle savedInstanceState) {
            if (getListView() != null) {
                getListView().setDivider(null);
            }
        }

        public void onIntentUpdate(Intent intent) {
            if (!mUnavailable) {
                int subId = getSubIdFromBundle(intent.getExtras());
                if (subId != mSubId) {
                    updatePhone(subId);
                    updateBody();
                }
            }
        }

        /**
         * Invoked on each preference click in this hierarchy, overrides
         * PreferenceActivity's implementation.  Used to make sure we track the
         * preference click events.
         */
        @Override
        public boolean onPreferenceTreeClick(PreferenceScreen preferenceScreen,
                                             Preference preference) {
            log("onPreferenceTreeClick, preference=" + preference);

            if (preference == mLteDataServicePref) {
                String tmpl = Settings.Global.getString(
                        getActivity().getContentResolver(),
                        Settings.Global.SETUP_PREPAID_DATA_SERVICE_URL);
                if (!TextUtils.isEmpty(tmpl)) {
                    String imsi = mTelephonyManager.getSubscriberId();
                    if (imsi == null) {
                        imsi = "";
                    }
                    final String url = TextUtils.isEmpty(tmpl) ? null
                            : TextUtils.expandTemplate(tmpl, imsi).toString();
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    startActivity(intent);
                } else {
                    android.util.Log.e(LOG_TAG, "Missing SETUP_PREPAID_DATA_SERVICE_URL");
                }
                return true;
            } else if (preference == mButton4glte) {
                handleEnhanced4gLtePrefClick();
                return true;
            } else if (preference == mDataDuringCallsPref) {
                handleDataDuringCallsPrefClick();
                return true;
            } else if (preference == mButtonDataRoam
                    || preference == mMmsMessagePref
                    || preference == mDataDuringCallsPref
                    || preference == mButtonPreferredNetworkMode
                    || preference == mButtonEnabledNetworks
                    || preference == mEnable5gPref
                    || preference == mEnable4gDataPref
                    || preference == mContactDiscoveryOptInPref
                    || preference == mAutoSelectNetworkTypePref
                    || preference == mTmoNetworkModePref
                    || preference == mVfEnable4pt5gPref
                    || preference == mVzwNetworkModePref
                    || preference == mVzwFemtocellPref) {
                return true;
            } else if (preference == mEuiccSettingsPref) {
                Intent intent = new Intent(
                        EuiccManager.ACTION_MANAGE_EMBEDDED_SUBSCRIPTIONS);
                startActivity(intent);
                return true;
            } else if (preference == mMobileDataPref
//                    || preference == mDataUsagePref
                    || preference == mBillingCyclePref
                    || preference == mWiFiCallingPref
                    || preference == mVideoCallingPref) {
                return false;
            } else if (preference == mPlmnSettingsPref) {
                final Intent intent = new Intent(
                        PlmnSettingsActivity.ACTION_PLMN_SETTING);
                intent.putExtra(PlmnSettingsActivity.SUB_ID, mSubId);
                startActivity(intent);
                return true;
            } else if (preference == mAttDisable2gPref) {
                handleAttDisable2gPrefClick();
                return true;
            } else if (preference == mAttFemtocellPref) {
                handleAttFemtocellPrefClick();
                return true;
            } else if (preference == mSprintRoamingPref) {
                final Intent intent = new Intent(getContext(),
                        SprintRoamingSettingsActivity.class);
                intent.putExtra(SprintRoamingSettingsActivity.SUB_ID_EXTRA, mSubId);
                startActivity(intent);
                return true;
            } else if (mGsmUmtsOptions != null &&
                    mGsmUmtsOptions.preferenceTreeClick(preference) == true) {
                return true;
            } else if (mCdmaOptions != null &&
                    mCdmaOptions.preferenceTreeClick(preference) == true) {
                if (mTelephonyManager.getEmergencyCallbackMode()) {
                    mClickedPreference = preference;

                    // In ECM mode launch ECM app dialog
                    startActivityForResult(
                            new Intent(TelephonyIntents.ACTION_SHOW_NOTICE_ECM_BLOCK_OTHERS, null),
                            REQUEST_CODE_EXIT_ECM);
                }
                return true;
            } else if (preference == mAdvancedOptions) {
                mExpandAdvancedFields = true;
                updateBody();
                return true;
            } else {
                log("onPreferenceTreeClick, disable screen for preference=" + preference);
                // if the button is anything but the simple toggle preference,
                // we'll need to disable all preferences to reject all click
                // events until the sub-activity's UI comes up.
                preferenceScreen.setEnabled(false);
                // Let the intents be launched by the Preference manager
                return false;
            }
        }

        private final SubscriptionManager.OnSubscriptionsChangedListener
                mOnSubscriptionsChangeListener
                        = new SubscriptionManager.OnSubscriptionsChangedListener() {
            @Override
            public void onSubscriptionsChanged() {
                final Activity activity = getActivity();
                if (activity == null || activity.isFinishing()
                        || activity.isDestroyed()) {
                    return;
                }

                if (DBG) log("onSubscriptionsChanged:");
                final List<SubscriptionInfo> curSubList =
                        mSubscriptionManager.getSelectableSubscriptionInfoList();
                if (SimHotSwapHandler.hasHotSwapHappened(
                            mActiveSubInfos, curSubList)) {
                    if (DBG) {
                        log("onSubscriptionsChanged:hot swap hanppened");
                    }

                    finishActivity();
                    return;
                }

                SubscriptionInfo curSubInfo = null;
                for (SubscriptionInfo subInfo : curSubList) {
                    if (subInfo.getSubscriptionId() == mSubId) {
                        curSubInfo = subInfo;
                        break;
                    }
                }
                if (curSubInfo == null || curSubInfo.getSimSlotIndex() < 0) {
                    finishActivity();
                    return;
                }

                mActiveSubInfos = curSubList;

                activity.setTitle(curSubInfo.getDisplayName());

                if (mGsmUmtsOptions != null) {
                    mGsmUmtsOptions.updateSummary();
                }
            }
        };

        private void initializeSubscriptions() {
            final Activity activity = getActivity();
            if (activity == null || activity.isFinishing()
                    || activity.isDestroyed()) {
                // Process preferences in activity only if its not destroyed
                return;
            }
            if (DBG) log("initializeSubscriptions:+");
            updatePhone(mSubId);
            updateBody();
            if (DBG) log("initializeSubscriptions:-");
        }

        private int getSubIdFromBundle(Bundle data) {
            int subId = -1;
            if (data != null) {
                subId = data.getInt(Settings.EXTRA_SUB_ID, -1);
            }
            return subId;
        }

        private void updatePhone(int subId) {
            final SubscriptionInfo sir = mSubscriptionManager
                    .getActiveSubscriptionInfo(subId);

            if (sir != null) {
                mSubId = subId;
                mPhoneId = sir.getSimSlotIndex();

                Log.i(LOG_TAG, "updatePhone, subId=" + mSubId + ", sir=" + sir);

                mImsMgr = ImsManager.getInstance(getContext(), mPhoneId);
                mTelephonyManager = mTelephonyManager.createForSubscriptionId(mSubId);
                if (mImsMgr == null) {
                    log("updatePhone, could not get ImsManager instance!");
                } else if (DBG) {
                    log("updatePhone, imsMgr=" + mImsMgr);
                }

                if (mSimOnOffEnabled) {
                    mIsSimOn = (TelephonyUtils.getSimOnOffState(mPhoneId)
                            == TelephonyUtils.SIM_ONOFF_STATE_ON);
                } else {
                    mIsSimOn = true;
                }
                mIsRadioOn = TelephonyUtils.isRadioOn(mSubId, getContext());

                mCdmaCardType =
                        MtkTelephonyManagerEx.getDefault().getCdmaCardType(mPhoneId);
                mIccCardType =
                        MtkTelephonyManagerEx.getDefault().getIccCardType(mSubId);

                mPhoneType = mTelephonyManager.getPhoneType();
                if (mPhoneType != PhoneConstants.PHONE_TYPE_CDMA) {
                    mShowCdmaOption = MobileNetworkUtils.shouldShowCdmaOption(
                            getContext(), mSubId);
                } else {
                    mShowCdmaOption = false;
                }
                mIsLteOnCdma = mTelephonyManager.isLteCdmaEvdoGsmWcdmaEnabled();
                PersistableBundle carrierConfig =
                        mCarrierConfigManager.getConfigForSubId(mSubId);
                mIsGlobalCdma = mIsLteOnCdma
                        && carrierConfig.getBoolean(
                                CarrierConfigManager.KEY_SHOW_CDMA_CHOICES_BOOL);
                mOnlyAutoSelectInHomeNW = carrierConfig.getBoolean(
                        CarrierConfigManager.KEY_ONLY_AUTO_SELECT_IN_HOME_NETWORK_BOOL);

                mIs5gSupported = TelephonyUtils.is5gSupportedInRat(mPhoneId,
                        TelephonyUtils.getRadioRatPropertyValue(mPhoneId),
                        mSubscriptionManager);
            } else {
                // There is no active subscription in the given slot.
                mSubId = SubscriptionManager.INVALID_SUBSCRIPTION_ID;
                mPhoneId = SubscriptionManager.INVALID_SIM_SLOT_INDEX;

                mImsMgr = null;
                mTelephonyManager = (TelephonyManager) getContext().getSystemService(
                        Context.TELEPHONY_SERVICE);

                mIsSimOn = false;
                mIsRadioOn = false;
                mCdmaCardType = CardType.UNKNOW_CARD;
                mIccCardType = null;
                mPhoneType = PhoneConstants.PHONE_TYPE_GSM;
                mShowCdmaOption = false;
                mIsLteOnCdma = false;
                mIsGlobalCdma = false;
                mOnlyAutoSelectInHomeNW = false;
                mIs5gSupported = false;
            }

            mPhoneStateListener.updateSubscriptionId(mSubId, mTelephonyManager);

            final Activity activity = getActivity();
            if (activity != null) {
                if (sir != null) {
                    activity.setTitle(sir.getDisplayName());
                } else {
                    activity.setTitle(R.string.network_settings_title);
                }
            }
        }

        @Override
        public void onSaveInstanceState(Bundle outState) {
            /// M: Don't save instance state.
            //super.onSaveInstanceState(outState);

            // If advanced fields are already expanded, we save it and expand it
            // when it's re-created.
            outState.putBoolean(EXPAND_ADVANCED_FIELDS, mExpandAdvancedFields);

            // Save subId of currently shown tab.
            outState.putInt(Settings.EXTRA_SUB_ID, mSubId);
        }

        @Override
        public void onCreate(Bundle icicle) {
            Log.i(LOG_TAG, "onCreate:+");
            super.onCreate(icicle);

            final Activity activity = getActivity();
            if (activity == null || activity.isFinishing()
                    || activity.isDestroyed()) {
                Log.e(LOG_TAG, "onCreate:- with no valid activity.");
                return;
            }

            mUm = (UserManager) activity.getSystemService(Context.USER_SERVICE);

            if (mUm.hasUserRestriction(UserManager.DISALLOW_CONFIG_MOBILE_NETWORKS)
                    || !mUm.isSystemUser()) {
                mUnavailable = true;
                activity.setContentView(
                        R.layout.mtk_telephony_disallowed_preference_screen);
                return;
            }

            mHandler = new MyHandler();

            mSubscriptionManager = (SubscriptionManager) activity.getSystemService(
                    Context.TELEPHONY_SUBSCRIPTION_SERVICE);
            mTelephonyManager = (TelephonyManager) activity.getSystemService(
                    Context.TELEPHONY_SERVICE);
            mCarrierConfigManager = new CarrierConfigManager(getContext());

            mIsInCall = TelephonyUtils.isInCall(activity);
            mSimOnOffEnabled = TelephonyUtils.isSimOnOffEnabled();

            if (icicle != null) {
                mSubId = getSubIdFromBundle(icicle);
                mExpandAdvancedFields = icicle.getBoolean(EXPAND_ADVANCED_FIELDS, false);
            } else {
                mSubId = getSubIdFromBundle(activity.getIntent().getExtras());
                if (activity.getIntent().getBooleanExtra(EXPAND_EXTRA, false)) {
                    mExpandAdvancedFields = true;
                } else {
                    mExpandAdvancedFields = false;
                }
            }

            if (!mSubscriptionManager.isActiveSubscriptionId(mSubId)) {
                Log.e(LOG_TAG, "onCreate:- with no active subId.");
                finishActivity();
                return;
            }

            addPreferencesFromResource(R.xml.mtk_network_setting_fragment);

            mLteDataServicePref = findPreference(BUTTON_CDMA_LTE_DATA_SERVICE_KEY);

            mMobileDataPref = (MobileDataPreference) findPreference(
                    BUTTON_MOBILE_DATA_ENABLE_KEY);
            mButtonDataRoam = (RestrictedSwitchPreference) findPreference(
                    BUTTON_ROAMING_KEY);
            mButtonDataRoam.setOnPreferenceChangeListener(this);

            //mDataUsagePref = (DataUsagePreference) findPreference(BUTTON_DATA_USAGE_KEY);
            mBillingCyclePref = (BillingCyclePreference) findPreference(
                    BUTTON_BILLING_CYCLE_KEY);

            mMmsMessagePref = (SwitchPreference) findPreference(BUTTON_MMS_MESSAGE_KEY);
            mMmsMessagePref.setOnPreferenceChangeListener(this);
            mDataDuringCallsPref = (SwitchPreference) findPreference(
                    BUTTON_DATA_DURING_CALLS_KEY);
            mDataDuringCallsPref.setOnPreferenceChangeListener(this);

            mPlmnSettingsPref = (PlmnSettingsPreference) findPreference(
                    BUTTON_PLMN_SETTINGS_KEY);

            mButton4glte = (SwitchPreference) findPreference(BUTTON_4G_LTE_KEY);
            mButton4glte.setOnPreferenceChangeListener(this);

            mContactDiscoveryOptInPref = (SwitchPreference) findPreference(
                    BUTTON_CONTACT_DISCOVERY_OPT_IN_KEY);
            mContactDiscoveryOptInPref.setOnPreferenceChangeListener(this);

            mButtonPreferredNetworkMode = (ListPreference) findPreference(
                    BUTTON_PREFERED_NETWORK_MODE);
            mButtonPreferredNetworkMode.setOnPreferenceChangeListener(this);
            mButtonEnabledNetworks = (ListPreference) findPreference(
                    BUTTON_ENABLED_NETWORKS_KEY);
            mButtonEnabledNetworks.setOnPreferenceChangeListener(this);

            mEuiccSettingsPref = findPreference(BUTTON_CARRIER_SETTINGS_EUICC_KEY);
            mEuiccSettingsPref.setOnPreferenceChangeListener(this);

            mCallingCategory = (PreferenceCategory) findPreference(CATEGORY_CALLING_KEY);
            mWiFiCallingPref = findPreference(BUTTON_WIFI_CALLING_KEY);
            mVideoCallingPref = (SwitchPreference) findPreference(BUTTON_VIDEO_CALLING_KEY);
            mVideoCallingPref.setOnPreferenceChangeListener(this);

            mAdvancedOptions = (AdvancedOptionsPreference) findPreference(
                    BUTTON_ADVANCED_OPTIONS_KEY);

            // CNOP customization
            mEnable5gPref = (SwitchPreference) findPreference(BUTTON_ENABLE_5G_KEY);
            mEnable5gPref.setOnPreferenceChangeListener(this);
            mEnable4gDataPref = (SwitchPreference) findPreference(BUTTON_ENABLE_4G_DATA_KEY);
            mEnable4gDataPref.setOnPreferenceChangeListener(this);
            mAutoSelectNetworkTypePref = findPreference(BUTTON_AUTO_SELECT_NETWORKTYPE_KEY);

            // AT&T customization
            mAttDisable2gPref = (SwitchPreference) findPreference(BUTTON_ATT_DISABLE_2G_KEY);
            mAttDisable2gPref.setOnPreferenceChangeListener(this);
            mAttFemtocellPref = findPreference(BUTTON_ATT_FEMTOCELL_KEY);

            // Sprint customization
            mSprintRoamingPref = findPreference(BUTTON_SPRINT_ROAMING_KEY);

            // T-Mobile customization
            mTmoNetworkModePref = (ListPreference) findPreference(BUTTON_TMO_PREFERRED_NETWORK_MODE_KEY);
            mTmoNetworkModePref.setOnPreferenceChangeListener(this);

            // Vodafone customization
            mVfEnable4pt5gPref = (SwitchPreference) findPreference(BUTTON_VF_ENABLE_4PT5G_KEY);
            mVfEnable4pt5gPref.setOnPreferenceChangeListener(this);

            // Verizon customization
            mVzwFemtocellPref = (ListPreference) findPreference(BUTTON_VZW_FEMTOCELL_KEY);
            mVzwFemtocellPref.setOnPreferenceChangeListener(this);
            mVzwNetworkModePref = (ListPreference) findPreference(BUTTON_VZW_PREFERRED_NETWORK_MODE_KEY);
            mVzwNetworkModePref.setOnPreferenceChangeListener(this);

            // Initialize mActiveSubInfo
            mActiveSubInfos = mSubscriptionManager.getSelectableSubscriptionInfoList();

            initListener();
            registerListener();

            Log.i(LOG_TAG, "onCreate:-");
        }

        @Override
        public void onActivityCreated(Bundle savedInstanceState) {
            super.onActivityCreated(savedInstanceState);
            if (!mUnavailable) {
                initializeSubscriptions();
            }
        }

        private class PhoneChangeReceiver extends BroadcastReceiver {
            @Override
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (TextUtils.isEmpty(action)) {
                    return;
                }

                Log.i(LOG_TAG, "onReceive, action=" + action);
                final Activity activity = getActivity();
                if (activity == null || activity.isFinishing()
                        || activity.isDestroyed()) {
                    return;
                }

                final PreferenceScreen prefScrn = getPreferenceScreen();

                if (action.equals(Intent.ACTION_AIRPLANE_MODE_CHANGED)
                        || action.equals(TelephonyManager.ACTION_MULTI_SIM_CONFIG_CHANGED)
                        || action.equals(CarrierExpressManager.ACTION_OPERATOR_CONFIG_CHANGED)) {
                    finishActivity();
                } else if (action.equals(TelephonyManager.ACTION_PHONE_STATE_CHANGED)) {
                    boolean isInCall = TelephonyUtils.isInCall(context);
                    if (mIsInCall != isInCall) {
                        Log.d(LOG_TAG, "onReceive, incall state=" + mIsInCall
                                + " is changed to state=" + isInCall);
                        mIsInCall = isInCall;
                        updateScreenStatus();
                    }
                } else if (action.equals(TelephonyManager.ACTION_SIM_APPLICATION_STATE_CHANGED)) {
                    handleSimApplicationStateChange(intent);
                } else if (action.equals(TelephonyIntents.ACTION_RADIO_TECHNOLOGY_CHANGED)) {
                    handleRadioTechnologyChanged(intent);
                } else if (action.equals(TelephonyIntents.ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED)) {
                    Log.d(LOG_TAG, "onReceive, data SIM is changed.");
                    if (prefScrn == null) {
                        return;
                    }

                    if (!isInitialStickyBroadcast()) {
                        if (mDataDuringCallsPref != null) {
                            dismissDialog(mDataDuringCallsDialog);
                            updateDataDuringCallsState();
                        }

                        final boolean is5gSupported = TelephonyUtils.is5gSupportedInRat(mPhoneId,
                                TelephonyUtils.getRadioRatPropertyValue(mPhoneId),
                                mSubscriptionManager);
                        if (is5gSupported != mIs5gSupported) {
                            updatePreferredNetworkUIFromDb(false);
                        }
                    }
                } else if (action.equals(TelephonyIntents.ACTION_SUBINFO_RECORD_UPDATED)) {
                    if (prefScrn == null) {
                        return;
                    }

                    String propKey = intent.getStringExtra(MtkSubscriptionManager.INTENT_KEY_PROP_KEY);
                    if (SubscriptionManager.ENHANCED_4G_MODE_ENABLED.equals(propKey)) {
                        Log.d(LOG_TAG, "onReceive, enhanced 4g mode is changed.");
                        if (mButton4glte != null) {
                            updateEnhanced4gLteState();
                        }
                        if (mVideoCallingPref != null) {
                            updateVideoCallState();
                        }
                    }
                } else if (action.equals(ImsManager.ACTION_IMS_SERVICE_UP)) {
                    Log.d(LOG_TAG, "onReceive, ims service up.");
                    if (prefScrn == null) {
                        return;
                    }

                    if (mButton4glte != null) {
                        updateEnhanced4gLteState();
                    }
                    if (mVideoCallingPref != null) {
                        updateVideoCallState();
                    }
                } else if (action.equals(TelephonyIntents.ACTION_SIM_SLOT_LOCK_POLICY_INFORMATION)) {
                    if (prefScrn == null) {
                        return;
                    }

                    handleSimLockStateChange();
                } else if (ExtensionManager.getMobileNetworkSettingsExt()
                        .customizeIntentForVolteState(intent)) {
                    Log.d(LOG_TAG, "onReceive, customize intent for volte.");
                    if (prefScrn == null) {
                        return;
                    }

                    if (mButton4glte != null) {
                        updateEnhanced4gLteState();
                    }
                } else if (ExtensionManager.getMobileNetworkSettingsExt()
                        .customizeIntentForWfcState(intent)) {
                    Log.d(LOG_TAG, "onReceive, customize intent for wfc.");
                    if (prefScrn == null) {
                        return;
                    }

                    if (mWiFiCallingPref != null) {
                        updateWiFiCallState();
                    }
                }
            }
        }

        private class DpcApnEnforcedObserver extends ContentObserver {
            DpcApnEnforcedObserver() {
                super(null);
            }

            @Override
            public void onChange(boolean selfChange) {
                final Activity activity = getActivity();
                if (activity == null || activity.isFinishing()
                        || activity.isDestroyed() || getContext() == null) {
                    return;
                }

                Log.i(LOG_TAG, "DPC enforced onChange:");
                //updateBody();
            }
        }

        private final ProvisioningManager.Callback mProvisioningCallback =
                new ProvisioningManager.Callback() {
            @Override
            public void onProvisioningIntChanged(int item, int value) {
                final Activity activity = getActivity();
                if (activity == null || activity.isFinishing()
                        || activity.isDestroyed()) {
                    return;
                }

                if (item == ImsConfig.ConfigConstants.VOICE_OVER_WIFI_SETTING_ENABLED
                        || item == ImsConfig.ConfigConstants.VLT_SETTING_ENABLED
                        || item == ImsConfig.ConfigConstants.LVC_SETTING_ENABLED) {
                    updateBody();
                }
            }
        };

        private final ImsConnectionStateListener mImsConnectionStateListener =
                new ImsConnectionStateListener() {
            @Override
            public void onFeatureCapabilityChanged(int serviceClass,
                    int[] enabledFeatures, int[] disabledFeatures) {
                if (serviceClass == ImsServiceClass.MMTEL) {
                    if (mIsWfcFromIms && mWiFiCallingPref != null) {
                        final boolean oldWfcOn = mIsWfcOn;
                        mIsWfcOn = (enabledFeatures[
                                ImsConfig.FeatureConstants.FEATURE_TYPE_VOICE_OVER_WIFI]
                                == ImsConfig.FeatureConstants.FEATURE_TYPE_VOICE_OVER_WIFI);
                        if (mIsWfcOn != oldWfcOn) {
                            Log.d(LOG_TAG, "onFeatureCapabilityChanged, wfcOn=" + mIsWfcOn
                                    + ", oldWfcOn=" + oldWfcOn);
                            ExtensionManager.getMobileNetworkSettingsExt()
                                    .customizeWfcSetting(mSubId, mWiFiCallingPref);
                        }
                    }
                }
            }
        };

        @Override
        public void onDestroy() {
            super.onDestroy();

            final Activity activity = getActivity();
            if (activity == null) {
                Log.d(LOG_TAG, "onDestroy, activity = null");
                return;
            }

            unregisterListener();

            if (mMobileDataPref != null) {
                mMobileDataPref.dispose();
                mMobileDataPref = null;
            }

            dismissAllDialog();
        }

        @Override
        public void onResume() {
            super.onResume();
            Log.i(LOG_TAG, "onResume:+");

            if (TelephonyUtils.isAirplaneModeOn(getContext())) {
                Log.i(LOG_TAG, "onResume:- airplane mode is on, finish activity.");
                finishActivity();
                return;
            }

            if (mUnavailable) {
                Log.i(LOG_TAG, "onResume:- ignore mUnavailable == false");
                return;
            }

            final PreferenceScreen prefScrn = getPreferenceScreen();
            if (prefScrn == null) {
                Log.i(LOG_TAG, "onResume:- ignore for no preference screen.");
                return;
            }

            if (mExpandAdvancedFields) {
                updateCallingCategory();

                if (mGsmUmtsOptions != null) {
                    mGsmUmtsOptions.update(mSubId);
                }

                updatePreferredNetworkUIFromDb(false);
            }

            updateScreenStatus();

            Log.i(LOG_TAG, "onResume:-");
        }

        private boolean hasActiveSubscriptions() {
            return mActiveSubInfos != null && mActiveSubInfos.size() > 0;
        }

        private void updateBody() {
            final Activity activity = getActivity();
            final PreferenceScreen prefSet = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();

            if (activity == null || activity.isFinishing()
                    || activity.isDestroyed()) {
                Log.e(LOG_TAG, "updateBody with no valid activity.");
                return;
            }

            if (prefSet == null) {
                Log.e(LOG_TAG, "updateBody with no prefSet.");
                return;
            }

            prefSet.removeAll();

            updateBodyBasicFields(activity, prefSet, mSubId, hasActiveSub);

            if (mExpandAdvancedFields) {
                updateBodyAdvancedFields(activity, prefSet, mSubId, hasActiveSub);
            } else {
                prefSet.addPreference(mAdvancedOptions);
            }

            updateScreenStatus();
        }

        private void updateBodyBasicFields(Activity activity, PreferenceScreen prefSet,
                int phoneSubId, boolean hasActiveSubscriptions) {
            Context context = activity.getApplicationContext();

            ActionBar actionBar = activity.getActionBar();
            if (actionBar != null) {
                // android.R.id.home will be triggered in onOptionsItemSelected()
                actionBar.setDisplayHomeAsUpEnabled(true);
            }

            updateMobileDataState();
            updateDataRoamingState();

            updateDataUsageState();
            updateBillingCycleState();

            updateMmsMessageState();
            updateDataDuringCallsState();

            updatePlmnSettingsState();
        }

        private void updateBodyAdvancedFields(Activity activity, PreferenceScreen prefSet,
                int phoneSubId, boolean hasActiveSubscriptions) {

            updateLteDataServiceState();
            updateContactDiscoveryOptInState();

            updatePreferredNetworkModeState();
            updateEnabledNetworkState();
            updateEnable5gState();
            updateEnable4gDataState();

            updateEuiccSettingState();

            PersistableBundle carrierConfig = mCarrierConfigManager.getConfigForSubId(mSubId);
            if (carrierConfig.getBoolean(
                    CarrierConfigManager.KEY_HIDE_CARRIER_NETWORK_SETTINGS_BOOL)) {
                prefSet.removePreference(mButtonPreferredNetworkMode);
                prefSet.removePreference(mButtonEnabledNetworks);
                prefSet.removePreference(mLteDataServicePref);
            } else if (carrierConfig.getBoolean(CarrierConfigManager
                    .KEY_HIDE_PREFERRED_NETWORK_TYPE_BOOL)
                    && !mTelephonyManager.getServiceState().getRoaming()
                    && mTelephonyManager.getServiceState().getDataRegState()
                    == ServiceState.STATE_IN_SERVICE) {
                prefSet.removePreference(mButtonPreferredNetworkMode);
                prefSet.removePreference(mButtonEnabledNetworks);

                updateGsmCdmaOptions();
            } else if (carrierConfig.getBoolean(
                    CarrierConfigManager.KEY_WORLD_PHONE_BOOL)) {
                prefSet.removePreference(mButtonEnabledNetworks);

                updateCdmaOptions(this, prefSet, mSubId);
                updateGsmUmtsOptions(this, prefSet, mSubId);
            } else {
                prefSet.removePreference(mButtonPreferredNetworkMode);
                updateEnabledNetworksEntries();

                updateGsmCdmaOptions();
            }

            updateEnhanced4gLteTitleAndSummary();
            updateEnhanced4gLteState();
            updateCallingCategory();

            updateAutoSelectNetworkState();

            updateAttDisable2gState();
            updateAttFemtocellState();
            updateTmoNetworkModeState();
            updateSprintRoamingState();
            updateVzwFemtocellState();
            updateVzwNetworkModeState();

            // Get the networkMode from Settings.System and displays it
            updatePreferredNetworkUIFromDb(false);

            Preference ps;
            ps = findPreference(CATEGORY_CALLING_KEY);
            if (ps != null) {
                ps.setEnabled(hasActiveSubscriptions);
            }
            ps = prefSet.findPreference(BUTTON_CDMA_SYSTEM_SELECT_KEY);
            if (ps != null) {
                ps.setEnabled(hasActiveSubscriptions);
                ps.setOnPreferenceChangeListener(this);
            }
            ps = prefSet.findPreference(BUTTON_CDMA_SUBSCRIPTION_KEY);
            if (ps != null) {
                ps.setEnabled(hasActiveSubscriptions);
                ps.setOnPreferenceChangeListener(this);
            }
            ps = findPreference(CATEGORY_CDMA_APN_EXPAND_KEY);
            if (ps != null) {
                ps.setEnabled(hasActiveSubscriptions);
            }
            ps = findPreference(NetworkOperators.CATEGORY_NETWORK_OPERATORS_KEY);
            if (ps != null) {
                ps.setEnabled(hasActiveSubscriptions);
            }
            ps = findPreference(NetworkOperators.BUTTON_AUTO_SELECT_KEY);
            if (ps != null) {
                ps.setSummary(null);
                if (mTelephonyManager.getServiceState().getRoaming()) {
                    ps.setEnabled(true);
                } else {
                    ps.setEnabled(!mOnlyAutoSelectInHomeNW);
                    if (mOnlyAutoSelectInHomeNW) {
                        ps.setSummary(getResources().getString(
                                R.string.manual_mode_disallowed_summary,
                                mTelephonyManager.getSimOperatorName()));
                    }
                }
            }
            ps = findPreference(CATEGORY_GSM_APN_EXPAND_KEY);
            if (ps != null) {
                ps.setEnabled(hasActiveSubscriptions);
            }
            ps = findPreference(BUTTON_CARRIER_SETTINGS_KEY);
            if (ps != null) {
                ps.setEnabled(hasActiveSubscriptions);
            }
        }

        private void updateLteDataServiceState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();
            final boolean missingDataServiceUrl = TextUtils.isEmpty(
                    Settings.Global.getString(getContext().getContentResolver(),
                            Settings.Global.SETUP_PREPAID_DATA_SERVICE_URL));
            if (!mIsLteOnCdma || missingDataServiceUrl) {
                prefScrn.removePreference(mLteDataServicePref);
            } else {
                prefScrn.addPreference(mLteDataServicePref);
                mLteDataServicePref.setEnabled(hasActiveSub);
                Log.d(LOG_TAG, "keep ltePref");
            }
        }

        private void updateMobileDataState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();

            prefScrn.addPreference(mMobileDataPref);
            mMobileDataPref.setEnabled(hasActiveSub
                    && shouldEnableCellDataPrefForSimLock());
            mMobileDataPref.initialize(mSubId);
            ExtensionManager.getMobileNetworkSettingsExt()
                    .customizeMobileDataSetting(mSubId, mMobileDataPref);
        }

        private void updateDataRoamingState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();

            if (customizeMobileNetworkPref(prefScrn, null, hasActiveSub,
                    PrefTag.SPRINT_ROAMING)) {
                prefScrn.removePreference(mButtonDataRoam);
            } else {
                prefScrn.addPreference(mButtonDataRoam);
                mButtonDataRoam.setEnabled(
                        ExtensionManager.getMobileNetworkSettingsExt()
                                .customizeRoamingSettingState(
                                        mSubId, hasActiveSub));
                mButtonDataRoam.setChecked(mTelephonyManager.isDataRoamingEnabled());
                mButtonDataRoam.setDisabledByAdmin(false);
                if (mButtonDataRoam.isEnabled()) {
                    if (RestrictedLockUtils.hasBaseUserRestriction(getContext(),
                            UserManager.DISALLOW_DATA_ROAMING, UserHandle.myUserId())) {
                        mButtonDataRoam.setEnabled(false);
                    } else {
                        mButtonDataRoam.checkRestrictionAndSetDisabled(
                                UserManager.DISALLOW_DATA_ROAMING);
                    }
                }
                ExtensionManager.getMobileNetworkSettingsExt()
                        .customizeRoamingSetting(mSubId, mButtonDataRoam);
            }
        }

        private void updateDataUsageState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();

            //prefScrn.addPreference(mDataUsagePref);
            //mDataUsagePref.initialize(mSubId);
            //mDataUsagePref.setEnabled(hasActiveSub
            //        && mDataUsagePref.isEnabled());
        }

        private void updateBillingCycleState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();

            prefScrn.addPreference(mBillingCyclePref);
            mBillingCyclePref.initialize(mSubId);
            mBillingCyclePref.setEnabled(hasActiveSub
                    && mBillingCyclePref.isEnabled());
        }

        private void updateMmsMessageState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();

            if (!mTelephonyManager.isDataEnabled()
                    && mTelephonyManager.isApnMetered(ApnSetting.TYPE_MMS)) {
                prefScrn.addPreference(mMmsMessagePref);
                mMmsMessagePref.setEnabled(hasActiveSub);
                boolean mmsEnabled = mTelephonyManager.isMobileDataPolicyEnabled(
                        TelephonyManager.MOBILE_DATA_POLICY_MMS_ALWAYS_ALLOWED);
                Log.i(LOG_TAG, "updateMmsMessageState, mmsEnabled=" + mmsEnabled);
                mMmsMessagePref.setChecked(mmsEnabled);
            } else {
                prefScrn.removePreference(mMmsMessagePref);
            }
        }

        private void updateDataDuringCallsState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();

            // Check whether the data during calls is supported or not.
            if (SystemProperties.get("persist.vendor.radio.smart.data.switch", "0").equals("1")
                    && (SubscriptionManager.getDefaultDataSubscriptionId() != mSubId)) {
                prefScrn.addPreference(mDataDuringCallsPref);
                mDataDuringCallsPref.setEnabled(hasActiveSub);
                boolean dataEnabled = mTelephonyManager.isMobileDataPolicyEnabled(
                        TelephonyManager.MOBILE_DATA_POLICY_DATA_ON_NON_DEFAULT_DURING_VOICE_CALL);
                Log.i(LOG_TAG, "updateDataDuringCallsState, dataEnabled=" + dataEnabled);
                mDataDuringCallsPref.setChecked(dataEnabled);
            } else {
                prefScrn.removePreference(mDataDuringCallsPref);
            }
        }

        private void updateContactDiscoveryOptInState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();
            final PersistableBundle carrierConfig =
                    mCarrierConfigManager.getConfigForSubId(mSubId);

            if (carrierConfig != null && carrierConfig.getBoolean(
                    CarrierConfigManager.KEY_USE_RCS_PRESENCE_BOOL, false)) {
                prefScrn.addPreference(mContactDiscoveryOptInPref);
                mContactDiscoveryOptInPref.setEnabled(hasActiveSub);
            } else {
                prefScrn.removePreference(mContactDiscoveryOptInPref);
            }
        }

        private void updatePlmnSettingsState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();
            final boolean ctaSet = SystemProperties.get("ro.vendor.mtk_cta_set").equals("1");
            final boolean isGsmOpt = MobileNetworkUtils.isGsmOptions(getActivity(), mSubId);
            final boolean ctVolte = TelephonyUtils.isCtVolteEnabled()
                    && TelephonyUtils.isCt4gSim(mPhoneId);

            if (ctaSet && isGsmOpt && !ctVolte) {
                prefScrn.addPreference(mPlmnSettingsPref);
                mPlmnSettingsPref.setEnabled(hasActiveSub);
            } else {
                prefScrn.removePreference(mPlmnSettingsPref);
            }
        }

        private void updatePreferredNetworkModeState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();

            if (hidePreferredNetworkTypePref()) {
                prefScrn.removePreference(mButtonPreferredNetworkMode);
            } else {
                prefScrn.addPreference(mButtonPreferredNetworkMode);
                mButtonPreferredNetworkMode.setEnabled(hasActiveSub);
            }
        }

        private void updateEnabledNetworkState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();

            if (hidePreferredNetworkTypePref()) {
                prefScrn.removePreference(mButtonEnabledNetworks);
            } else {
                prefScrn.addPreference(mButtonEnabledNetworks);
                mButtonEnabledNetworks.setEnabled(hasActiveSub);
            }
        }

        private void updateEuiccSettingState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();

            if (showEuiccSettings(getContext())) {
                prefScrn.addPreference(mEuiccSettingsPref);
                mEuiccSettingsPref.setEnabled(hasActiveSub);
                String spn = mTelephonyManager.getSimOperatorName();
                if (TextUtils.isEmpty(spn)) {
                    mEuiccSettingsPref.setSummary(null);
                } else {
                    mEuiccSettingsPref.setSummary(spn);
                }
            } else {
                prefScrn.removePreference(mEuiccSettingsPref);
            }
        }

        private void updateEnable5gState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();
            String rat = TelephonyUtils.getRadioRatPropertyValue(mPhoneId);

            if (TelephonyUtils.is5gSupportedInRat(mPhoneId, rat, mSubscriptionManager)
                    && customizeMobileNetworkPref(
                            prefScrn, mEnable5gPref, hasActiveSub, PrefTag.ENABLE_5G)) {
                prefScrn.addPreference(mEnable5gPref);
                final int networkMode = getPreferredNetworkMode();
                mEnable5gPref.setChecked(
                        networkMode >= TelephonyManager.NETWORK_MODE_NR_ONLY);
            } else {
                prefScrn.removePreference(mEnable5gPref);
            }
        }

        private void updateEnable4gDataState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();
            boolean lteSupported = TelephonyUtils.isMtkLteSupported();
            boolean c2kSupported = TelephonyUtils.isMtkC2kSupported();
            boolean is93Md = TelephonyUtils.is93OrLaterModem();
            boolean isCtSim = TelephonyUtils.isCtSim(mPhoneId);

            if (lteSupported && c2kSupported && !is93Md && isCtSim) {
                prefScrn.addPreference(mEnable4gDataPref);
                int mainPhoneId = TelephonyUtils.getMainCapabilityPhoneId();
                boolean ps2SupportLte = RadioCapabilitySwitchUtil.isPS2SupportLTE();
                boolean isCt4gSim = TelephonyUtils.isCt4gSim(mPhoneId);
                mEnable4gDataPref.setEnabled(hasActiveSub && isCt4gSim
                        && (mPhoneId == mainPhoneId || ps2SupportLte));
                mEnable4gDataPref.setChecked(
                        TelephonyUtils.isLteNetworkTypeEnabled(getContext(), mSubId));
            } else {
                prefScrn.removePreference(mEnable4gDataPref);
            }
        }

        private void updateAutoSelectNetworkState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();

            if (SystemProperties.get("ro.vendor.cmcc_light_cust_support", "0").equals("1")
                    || customizeMobileNetworkPref(
                            prefScrn, mAutoSelectNetworkTypePref, hasActiveSub,
                            PrefTag.AUTO_SELECT_NETWORK)) {
                prefScrn.addPreference(mAutoSelectNetworkTypePref);
                if (TelephonyUtils.is5gSupportedInRat(mPhoneId,
                        TelephonyUtils.getRadioRatPropertyValue(mPhoneId),
                        mSubscriptionManager)) {
                    mAutoSelectNetworkTypePref.setSummary(
                            R.string.auto_select_network_type_5g_summary);
                } else {
                    mAutoSelectNetworkTypePref.setSummary(
                            R.string.auto_select_network_type_summary);
                }
                mAutoSelectNetworkTypePref.setEnabled(false);
            } else {
                prefScrn.removePreference(mAutoSelectNetworkTypePref);
            }
        }

        private void updateAttDisable2gState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();
            String rat = TelephonyUtils.getRadioRatPropertyValue(mPhoneId);

            if (TelephonyUtils.is4gSupportedInRat(rat)
                    && customizeMobileNetworkPref(
                            prefScrn, mAttDisable2gPref, hasActiveSub, PrefTag.ATT_DISABLE_2G)) {
                prefScrn.addPreference(mAttDisable2gPref);
                if (mDisable2gMode == DISABLE_2G_MODE_INVALID) {
                    new Disable2gAsyncTask(
                            mTelephonyManager,
                            mPhoneId,
                            false,
                            false,
                            mHandler.obtainMessage(MyHandler.MESSAGE_GET_DISABLE_2G))
                            .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                } else {
                    mAttDisable2gPref.setChecked(!isDisable2gEnabled());
                }
            } else {
                prefScrn.removePreference(mAttDisable2gPref);
            }
        }

        private void updateAttFemtocellState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();

            if (customizeMobileNetworkPref(
                    prefScrn, mAttFemtocellPref, hasActiveSub, PrefTag.ATT_FEMTOCELL)) {
                prefScrn.addPreference(mAttFemtocellPref);
            } else {
                prefScrn.removePreference(mAttFemtocellPref);
            }
        }

        private void updateSprintRoamingState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();

            if (customizeMobileNetworkPref(prefScrn, mSprintRoamingPref,
                    hasActiveSub, PrefTag.SPRINT_ROAMING)) {
                prefScrn.addPreference(mSprintRoamingPref);
            } else {
                prefScrn.removePreference(mSprintRoamingPref);
            }
        }

        private void updateTmoNetworkModeState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();

            if (customizeMobileNetworkPref(
                    prefScrn, mTmoNetworkModePref, hasActiveSub, PrefTag.TMO_NETWORK_MODE)) {
                prefScrn.addPreference(mTmoNetworkModePref);
                if (TelephonyUtils.is5gSupportedInRat(mPhoneId,
                        TelephonyUtils.getRadioRatPropertyValue(mPhoneId),
                        mSubscriptionManager)) {
                    mTmoNetworkModePref.setEntries(R.array.tmo_enabled_networks_5g_choices);
                    mTmoNetworkModePref.setEntryValues(R.array.tmo_enabled_networks_5g_values);
                } else {
                    mTmoNetworkModePref.setEntries(R.array.tmo_enabled_networks_choices);
                    mTmoNetworkModePref.setEntryValues(R.array.tmo_enabled_networks_values);
                }
                if (mDisable2gMode == DISABLE_2G_MODE_INVALID) {
                    new Disable2gAsyncTask(
                            mTelephonyManager,
                            mPhoneId,
                            false,
                            false,
                            mHandler.obtainMessage(MyHandler.MESSAGE_GET_DISABLE_2G))
                            .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                }
            } else {
                prefScrn.removePreference(mTmoNetworkModePref);
            }
        }

        private void updateVzwFemtocellState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();

            if (customizeMobileNetworkPref(
                    prefScrn, mVzwFemtocellPref, hasActiveSub, PrefTag.VZW_FEMTOCELL)) {
                prefScrn.addPreference(mVzwFemtocellPref);
                if (mFemtocellMode == FEMTOCELL_MODE_INVALID) {
                    new FemtocellModeAsyncTask(
                            mTelephonyManager,
                            mPhoneId,
                            FEMTOCELL_MODE_INVALID,
                            false,
                            mHandler.obtainMessage(MyHandler.MESSAGE_GET_FEMTOCELL_MODE))
                            .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                } else {
                    UpdateVzwFemtocellModeValueAndSummary(mFemtocellMode);
                }
            } else {
                prefScrn.removePreference(mVzwFemtocellPref);
            }
        }

        private void updateVzwNetworkModeState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();
            final String rat = TelephonyUtils.getRadioRatPropertyValue(mPhoneId);
            final boolean isLtecdmaSupport = isMtkLCSupport(rat);
            final boolean isCdmalessSupport = isCdmaLessSupport();

            if (!"3".equals(SystemProperties.get(PROP_VZW_DEVICE_TYPE, "0"))
                    && (isLtecdmaSupport || isCdmalessSupport)
                    && customizeMobileNetworkPref(prefScrn, mVzwNetworkModePref,
                            hasActiveSub, PrefTag.VZW_NETWORK_MODE)) {
                prefScrn.addPreference(mVzwNetworkModePref);
                log("updateVzwNetworkModeState, isLtecdmaSupport=" + isLtecdmaSupport
                        + ", isCdmalessSupport=" + isCdmalessSupport);
                if (isLtecdmaSupport) {
                    mVzwNetworkModePref.setEntries(R.array.vzw_enabled_networks_ltecdma_choices);
                    mVzwNetworkModePref.setEntryValues(R.array.vzw_enabled_networks_ltecdma_values);
                } else {
                    mVzwNetworkModePref.setEntries(R.array.vzw_enabled_networks_cdmaless_choices);
                    mVzwNetworkModePref.setEntryValues(R.array.vzw_enabled_networks_cdmaless_values);
                }
            } else {
                prefScrn.removePreference(mVzwNetworkModePref);
            }
        }

        private void updateEnhanced4gLteTitleAndSummary() {
            PersistableBundle carrierConfig = mCarrierConfigManager.getConfigForSubId(mSubId);
            int variant4glteTitleIndex = carrierConfig.getInt(
                    CarrierConfigManager.KEY_ENHANCED_4G_LTE_TITLE_VARIANT_INT);
            CharSequence[] variantTitles = getContext().getResources()
                    .getTextArray(R.array.enhanced_4g_lte_mode_title_variant);
            CharSequence[] variantSumaries = getContext().getResources()
                    .getTextArray(R.array.enhanced_4g_lte_mode_sumary_variant);
            // Default index 0 indicates the default title/sumary string
            CharSequence enhanced4glteModeTitle = variantTitles[0];
            CharSequence enhanced4glteModeSummary = variantSumaries[0];
            if (variant4glteTitleIndex >= 0 && variant4glteTitleIndex < variantTitles.length) {
                enhanced4glteModeTitle = variantTitles[variant4glteTitleIndex];
            }
            if (variant4glteTitleIndex >= 0 && variant4glteTitleIndex < variantSumaries.length) {
                enhanced4glteModeSummary = variantSumaries[variant4glteTitleIndex];
            }

            if (TelephonyUtils.isCtSim(mPhoneId)) {
                mButton4glte.setTitle(R.string.enhanced_4g_lte_mode_ct_title);
                mButton4glte.setSummary(R.string.enhanced_4g_lte_mode_ct_summary);
            } else {
                mButton4glte.setTitle(enhanced4glteModeTitle);
                mButton4glte.setSummary(enhanced4glteModeSummary);
            }
        }

        private void updateEnhanced4gLteState() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean hasActiveSub = hasActiveSubscriptions();

            PersistableBundle carrierConfig = mCarrierConfigManager.getConfigForSubId(mSubId);

            boolean hideVolte = false;
            if ((TelephonyUtils.is5gSupportedByDevice() || !TelephonyUtils.isMtkC2kSupported())
                    && TelephonyUtils.isCtSim(mPhoneId)) {
                log("updateEnhanced4gLteState, hide for CT SIM.");
                hideVolte = true;
            }
            if (!hideVolte) {
                boolean multiIms = MtkImsManager.isSupportMims();
                if (!multiIms) {
                    int mainPhoneId = TelephonyUtils.getMainCapabilityPhoneId();
                    if (mPhoneId != mainPhoneId) {
                        log("updateEnhanced4gLteState, hide for single ims.");
                        hideVolte = true;
                    }
                }
            }
            if (!hideVolte && carrierConfig != null) {
                hideVolte = carrierConfig.getBoolean(
                        MtkCarrierConfigManager.MTK_KEY_SHOW_45G_OPTIONS);
                if (hideVolte) {
                    log("updateEnhanced4gLteState, hide for 4.5G");
                }
            }
            if (!hideVolte) {
                hideVolte = ExtensionManager.getMobileNetworkSettingsExt()
                        .hideVolteSetting(mSubId);
                if (hideVolte) {
                    log("updateEnhanced4gLteState, hide for operator.");
                }
            }

            boolean volteSupported = false;
            boolean volteProvisioned = false;
            boolean imsReady = false;
            boolean volteHidden = true;

            if (!hideVolte) {
                if (mImsMgr != null) {
                    volteSupported = mImsMgr.isVolteEnabledByPlatform();
                    volteProvisioned = mImsMgr.isVolteProvisionedOnDevice();
                    imsReady = isImsServiceStateReady(mImsMgr);
                }
                if (carrierConfig != null) {
                    volteHidden = carrierConfig.getBoolean(
                            CarrierConfigManager.KEY_HIDE_ENHANCED_4G_LTE_BOOL);
                }
            }

            if (hideVolte || !volteSupported || !volteProvisioned
                    || !imsReady || volteHidden) {
                log("updateEnhanced4gLteState, hide for volteSupported=" + volteSupported
                        + ", volteProvisioned=" + volteProvisioned
                        + ", imsReady=" + imsReady
                        + ", volteHidden=" + volteHidden);
                prefScrn.removePreference(mButton4glte);
            } else {
                prefScrn.addPreference(mButton4glte);
                mButton4glte.setEnabled(hasActiveSub
                        && is4gLtePrefEnabled(carrierConfig)
                        && isCtVoltePrefEnabled());
            }

            if (mImsMgr != null) {
                boolean enh4glteMode =
                        mImsMgr.isEnhanced4gLteModeSettingEnabledByUser()
                        && mImsMgr.isNonTtyOrTtyOnVolteEnabled();
                mButton4glte.setChecked(enh4glteMode);
            } else {
                mButton4glte.setChecked(false);
            }

            ExtensionManager.getMobileNetworkSettingsExt().customizeVolteSetting(
                    mSubId, mButton4glte);
        }

        private void updateVideoCallState() {
            if (mVideoCallingPref == null || mCallingCategory == null) {
                return;
            }

            boolean multiIms = MtkImsManager.isSupportMims();
            if (!multiIms) {
                int mainPhoneId = TelephonyUtils.getMainCapabilityPhoneId();
                if (mPhoneId != mainPhoneId) {
                    log("updateVideoCallState, hide for single ims.");
                    mCallingCategory.removePreference(mVideoCallingPref);
                    return;
                }
            }

            PersistableBundle carrierConfig = mCarrierConfigManager.getConfigForSubId(mSubId);

            boolean vtSupported = false;
            boolean vtProvisioned = false;
            boolean imsReady = false;
            boolean vtIgnoreData = mTelephonyManager.isDataEnabled();

            if (mImsMgr != null) {
                vtSupported = mImsMgr.isVtEnabledByPlatform();
                vtProvisioned = mImsMgr.isVtProvisionedOnDevice();
                imsReady = isImsServiceStateReady(mImsMgr);
            }
            if (!vtIgnoreData && carrierConfig != null) {
                vtIgnoreData = carrierConfig.getBoolean(
                        CarrierConfigManager.KEY_IGNORE_DATA_ENABLED_CHANGED_FOR_VIDEO_CALLS);
            }

            if (vtSupported && vtProvisioned && imsReady && vtIgnoreData) {
                mCallingCategory.addPreference(mVideoCallingPref);
                if (!mButton4glte.isChecked()) {
                    mVideoCallingPref.setEnabled(false);
                    mVideoCallingPref.setChecked(false);
                } else {
                    mVideoCallingPref.setEnabled(hasActiveSubscriptions());
                    mVideoCallingPref.setChecked(mImsMgr.isVtEnabledByUser());
                    mVideoCallingPref.setOnPreferenceChangeListener(this);
                }
            } else {
                log("updateVideoCallState, hide for vtSupported=" + vtSupported
                        + ", vtProvisioned=" + vtProvisioned
                        + ", imsReady=" + imsReady
                        + ", vtIgnoreData=" + vtIgnoreData);
                mCallingCategory.removePreference(mVideoCallingPref);
            }
        }

        private void updateWiFiCallState() {
            if (mWiFiCallingPref == null || mCallingCategory == null) {
                return;
            }

            boolean multiIms = MtkImsManager.isSupportMims();
            if (!multiIms) {
                int mainPhoneId = TelephonyUtils.getMainCapabilityPhoneId();
                if (mPhoneId != mainPhoneId) {
                    log("updateWiFiCallState, hide for single ims.");
                    mCallingCategory.removePreference(mWiFiCallingPref);
                    return;
                }
            }

            if (ExtensionManager.getMobileNetworkSettingsExt()
                    .hideWfcSetting(mSubId)) {
                log("updateWiFiCallState, hide for operator.");
                mCallingCategory.removePreference(mWiFiCallingPref);
                return;
            }

            // Removes the preference if the wifi calling is disabled.
            if (!isWifiCallingEnabled(getContext(), mSubId)) {
                log("updateWiFiCallState, hide for WFC not support.");
                mCallingCategory.removePreference(mWiFiCallingPref);
                return;
            }

            // See what Telecom thinks the SIM call manager is.
            final PhoneAccountHandle simCallManager =
                    TelecomManager.from(getContext()).getSimCallManagerForSubscription(mSubId);

            // Check which SIM call manager is for the current sub ID.
            PersistableBundle carrierConfig = mCarrierConfigManager.getConfigForSubId(mSubId);
            String currentSubSimCallManager = null;
            if (carrierConfig != null) {
                currentSubSimCallManager = carrierConfig.getString(
                        CarrierConfigManager.KEY_DEFAULT_SIM_CALL_MANAGER_STRING);
            }
            /// M: Send sub id to WifiCallingSettings .
            Intent intent= mWiFiCallingPref.getIntent();
            // Only try to configure the phone account if this is the sim call manager for the
            // current sub.
            if (simCallManager != null
                    && simCallManager.getComponentName().flattenToString().equals(
                    currentSubSimCallManager)) {
                intent = MobileNetworkSettings.buildPhoneAccountConfigureIntent(
                        getContext(), simCallManager);
                PackageManager pm = getContext().getPackageManager();
                List<ResolveInfo> resolutions = pm.queryIntentActivities(intent, 0);
                mWiFiCallingPref.setTitle(resolutions.get(0).loadLabel(pm));
                mWiFiCallingPref.setSummary(null);
                mWiFiCallingPref.setIntent(intent);

                mIsWfcFromIms = false;
            } else {
                String title = SubscriptionManager.getResourcesForSubId(getContext(), mSubId)
                        .getString(R.string.wifi_calling_settings_title);
                mWiFiCallingPref.setTitle(title);

                mIsWfcFromIms = true;
                mIsWfcOn = mImsMgr.isWfcEnabledByUser();
                int resId = com.android.internal.R.string.wifi_calling_off_summary;
                if (mIsWfcOn) {
                    boolean isRoaming = mTelephonyManager.isNetworkRoaming();
                    int wfcMode = mImsMgr.getWfcMode(isRoaming);

                    switch (wfcMode) {
                        case ImsConfig.WfcModeFeatureValueConstants.WIFI_ONLY:
                            resId = com.android.internal.R.string.wfc_mode_wifi_only_summary;
                            break;
                        case ImsConfig.WfcModeFeatureValueConstants.CELLULAR_PREFERRED:
                            resId = com.android.internal.R.string
                                    .wfc_mode_cellular_preferred_summary;
                            break;
                        case ImsConfig.WfcModeFeatureValueConstants.WIFI_PREFERRED:
                            resId = com.android.internal.R.string.wfc_mode_wifi_preferred_summary;
                            break;
                        default:
                            if (DBG) log("Unexpected WFC mode value: " + wfcMode);
                    }
                }
                mWiFiCallingPref.setSummary(resId);
                /// M: Send sub id to WifiCallingSettings .
                intent.putExtra(Settings.EXTRA_SUB_ID, mSubId);
                ExtensionManager.getMobileNetworkSettingsExt().customizeWfcSetting(
                        mSubId, mWiFiCallingPref);
            }

            mCallingCategory.addPreference(mWiFiCallingPref);
            mWiFiCallingPref.setEnabled(hasActiveSubscriptions());
        }

        private void updateGsmCdmaOptions() {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            if (mPhoneType == PhoneConstants.PHONE_TYPE_CDMA || mShowCdmaOption) {
                updateCdmaOptions(this, prefScrn, mSubId);
            } else if (mPhoneType == PhoneConstants.PHONE_TYPE_GSM) {
                updateGsmUmtsOptions(this, prefScrn, mSubId);
            } else {
                throw new IllegalStateException("Unexpected phone type: " + mPhoneType);
            }
        }

        private boolean customizeMobileNetworkPref(PreferenceScreen prefScrn,
                Preference pref, boolean enabled, PrefTag tag) {
            return ExtensionManager.getMobileNetworkSettingsExt()
                    .customizeMobileNetworkPref(mSubId, prefScrn, pref, enabled, tag);
        }

        private boolean hidePreferredNetworkTypePref() {
            final boolean cmccListCust =
                    SystemProperties.get(PROP_CMCC_LIGHT_CUST_SUPPORT).equals("1");
            final PreferenceScreen prefScrn = getPreferenceScreen();
            final boolean showAutoSelectPref = customizeMobileNetworkPref(
                    prefScrn, mAutoSelectNetworkTypePref, true, PrefTag.AUTO_SELECT_NETWORK);
            final boolean showAttPref = customizeMobileNetworkPref(
                    prefScrn, mAttDisable2gPref, true, PrefTag.ATT_DISABLE_2G);
            final boolean showTmoPref = customizeMobileNetworkPref(
                    prefScrn, mTmoNetworkModePref, true, PrefTag.TMO_NETWORK_MODE);
            final boolean showVzwPref = customizeMobileNetworkPref(
                    prefScrn, mVzwNetworkModePref, true, PrefTag.VZW_NETWORK_MODE);
            return cmccListCust || showAutoSelectPref || showAttPref
                    || showTmoPref || showVzwPref;
        }

        // Requires that mSubId is up to date
        void updateEnabledNetworksEntries() {
            final PersistableBundle carrierConfig = mCarrierConfigManager.getConfigForSubId(mSubId);
            mShow4GForLTE = carrierConfig != null ? carrierConfig.getBoolean(
                    CarrierConfigManager.KEY_SHOW_4G_FOR_LTE_DATA_ICON_BOOL) : false;
            if (mPhoneType == PhoneConstants.PHONE_TYPE_CDMA || mShowCdmaOption) {
                final int lteForced = Settings.Global.getInt(
                        getContext().getContentResolver(),
                        Settings.Global.LTE_SERVICE_FORCED + mSubId,
                        0);
                final boolean isLteOnCdma = mTelephonyManager.isLteCdmaEvdoGsmWcdmaEnabled();
                final int settingsNetworkMode = getPreferredNetworkMode();
                log("updateEnabledNetworksEntries, subId=" + mSubId
                        + ", phoneType=" + mPhoneType + ", lteForced=" + lteForced
                        + ", isLteOnCdma=" + isLteOnCdma
                        + ", settingsNetworkMode=" + settingsNetworkMode);
                if (isLteOnCdma) {
                    if (lteForced == 0) {
                        mButtonEnabledNetworks.setEntries(
                                R.array.enabled_networks_cdma_choices);
                        mButtonEnabledNetworks.setEntryValues(
                                R.array.enabled_networks_cdma_values);
                    } else {
                        switch (settingsNetworkMode) {
                            case TelephonyManager.NETWORK_MODE_CDMA_EVDO:
                            case TelephonyManager.NETWORK_MODE_CDMA_NO_EVDO:
                            case TelephonyManager.NETWORK_MODE_EVDO_NO_CDMA:
                                mButtonEnabledNetworks.setEntries(
                                        R.array.enabled_networks_cdma_no_lte_choices);
                                mButtonEnabledNetworks.setEntryValues(
                                        R.array.enabled_networks_cdma_no_lte_values);
                                break;
                            case TelephonyManager.NETWORK_MODE_NR_LTE_CDMA_EVDO:
                            case TelephonyManager.NETWORK_MODE_NR_LTE_GSM_WCDMA:
                            case TelephonyManager.NETWORK_MODE_NR_LTE_CDMA_EVDO_GSM_WCDMA:
                            case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_GSM_WCDMA:
                            case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA:
                            case TelephonyManager.NETWORK_MODE_GLOBAL:
                            case TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO:
                            case TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO_GSM_WCDMA:
                            case TelephonyManager.NETWORK_MODE_LTE_ONLY:
                                mButtonEnabledNetworks.setEntries(
                                        R.array.enabled_networks_cdma_only_lte_choices);
                                mButtonEnabledNetworks.setEntryValues(
                                        R.array.enabled_networks_cdma_only_lte_values);
                                break;
                            default:
                                mButtonEnabledNetworks.setEntries(
                                        R.array.enabled_networks_cdma_choices);
                                mButtonEnabledNetworks.setEntryValues(
                                        R.array.enabled_networks_cdma_values);
                                break;
                        }
                    }
                } else {
                    mButtonEnabledNetworks.setEntries(
                            R.array.enabled_networks_cdma_no_lte_choices);
                    mButtonEnabledNetworks.setEntryValues(
                            R.array.enabled_networks_cdma_no_lte_values);
                }
            } else if (mPhoneType == PhoneConstants.PHONE_TYPE_GSM) {
                if (isSupportTdscdma(mCarrierConfigManager.getConfigForSubId(mSubId))) {
                    log("updateEnabledNetworksEntries, subId=" + mSubId
                            + ", phoneType=" + mPhoneType + ", tdscdma is supported.");
                    mButtonEnabledNetworks.setEntries(
                            R.array.enabled_networks_tdscdma_choices);
                    mButtonEnabledNetworks.setEntryValues(
                            R.array.enabled_networks_tdscdma_values);
                } else if (carrierConfig != null
                        && !carrierConfig.getBoolean(CarrierConfigManager.KEY_PREFER_2G_BOOL)
                        && !carrierConfig.getBoolean(CarrierConfigManager.KEY_LTE_ENABLED_BOOL)) {
                    log("updateEnabledNetworksEntries, subId=" + mSubId
                            + ", phoneType=" + mPhoneType
                            + ", KEY_PREFER_2G_BOOL and KEY_LTE_ENABLED_BOOL are false.");
                    mButtonEnabledNetworks.setEntries(
                            R.array.enabled_networks_except_gsm_lte_choices);
                    mButtonEnabledNetworks.setEntryValues(
                            R.array.enabled_networks_except_gsm_lte_values);
                } else if (carrierConfig != null
                        && !carrierConfig.getBoolean(CarrierConfigManager.KEY_PREFER_2G_BOOL)) {
                    int select = mShow4GForLTE
                            ? R.array.enabled_networks_except_gsm_4g_choices
                            : R.array.enabled_networks_except_gsm_choices;
                    log("updateEnabledNetworksEntries, subId=" + mSubId
                            + ", phoneType=" + mPhoneType + ", show4GforLTE=" + mShow4GForLTE
                            + ", KEY_PREFER_2G_BOOL is false");
                    mButtonEnabledNetworks.setEntries(select);
                    mButtonEnabledNetworks.setEntryValues(
                            R.array.enabled_networks_except_gsm_values);
                } else if (carrierConfig != null
                        && !carrierConfig.getBoolean(CarrierConfigManager.KEY_LTE_ENABLED_BOOL)) {
                    log("updateEnabledNetworksEntries, subId=" + mSubId
                            + ", phoneType=" + mPhoneType + ", KEY_LTE_ENABLED_BOOL is false.");
                    mButtonEnabledNetworks.setEntries(
                            R.array.enabled_networks_except_lte_choices);
                    mButtonEnabledNetworks.setEntryValues(
                            R.array.enabled_networks_except_lte_values);
                } else if (mIsGlobalCdma) {
                    log("updateEnabledNetworksEntries, subId=" + mSubId
                            + ", phoneType=" + mPhoneType + ", isGlobalCdma=" + mIsGlobalCdma);
                    mButtonEnabledNetworks.setEntries(
                            R.array.enabled_networks_cdma_choices);
                    mButtonEnabledNetworks.setEntryValues(
                            R.array.enabled_networks_cdma_values);
                } else {
                    log("updateEnabledNetworksEntries, subId=" + mSubId
                            + ", phoneType=" + mPhoneType + ", show4GforLTE=" + mShow4GForLTE);
                    int select = mShow4GForLTE ? R.array.enabled_networks_4g_choices
                            : R.array.enabled_networks_choices;
                    mButtonEnabledNetworks.setEntries(select);
                    mButtonEnabledNetworks.setEntryValues(
                            R.array.enabled_networks_values);
                }
            } else {
                throw new IllegalStateException("Unexpected phone type: " + mPhoneType);
            }
            if (isWorldMode(mCarrierConfigManager.getConfigForSubId(mSubId))) {
                log("updateEnabledNetworksEntries, subId=" + mSubId
                        + ", phoneType=" + mPhoneType + ", worldMode is true.");
                mButtonEnabledNetworks.setEntries(
                        R.array.preferred_network_mode_choices_world_mode);
                mButtonEnabledNetworks.setEntryValues(
                        R.array.preferred_network_mode_values_world_mode);
            } else {
                revisePreferenceEntryValues(mButtonEnabledNetworks);
            }
        }

        @Override
        public void onPause() {
            super.onPause();
            if (DBG) log("onPause:+");

            if (DBG) log("onPause:-");
        }

        /**
         * Implemented to support onPreferenceChangeListener to look for preference
         * changes specifically on CLIR.
         *
         * @param preference is the preference to be changed, should be mButtonCLIR.
         * @param objValue should be the value of the selection, NOT its localized
         * display value.
         */
        public boolean onPreferenceChange(Preference preference, Object objValue) {
            final int phoneSubId = mSubId;
            if (preference == mButtonPreferredNetworkMode) {
                //NOTE onPreferenceChange seems to be called even if there is no change
                //Check if the button value is changed from the System.Setting
                mButtonPreferredNetworkMode.setValue((String) objValue);
                int buttonNetworkMode;
                buttonNetworkMode = Integer.parseInt((String) objValue);
                int settingsNetworkMode = getPreferredNetworkMode();
                if (buttonNetworkMode != settingsNetworkMode) {
                    mButtonPreferredNetworkMode.setEnabled(false);
                    //Set the modem network mode
                    new SetPreferredNetworkAsyncTask(
                            mTelephonyManager,
                            mSubId,
                            buttonNetworkMode,
                            mHandler.obtainMessage(MyHandler.MESSAGE_SET_PREFERRED_NETWORK_TYPE))
                            .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                }
                return true;
            } else if (preference == mButtonEnabledNetworks) {
                mButtonEnabledNetworks.setValue((String) objValue);
                int buttonNetworkMode;
                buttonNetworkMode = Integer.parseInt((String) objValue);
                if (DBG) log("onPreferenceChange, buttonNetworkMode=" + buttonNetworkMode);
                int settingsNetworkMode = getPreferredNetworkMode();
                if (buttonNetworkMode != settingsNetworkMode) {
                    mButtonEnabledNetworks.setEnabled(false);
                    //Set the modem network mode
                    new SetPreferredNetworkAsyncTask(
                            mTelephonyManager,
                            mSubId,
                            buttonNetworkMode,
                            mHandler.obtainMessage(MyHandler.MESSAGE_SET_PREFERRED_NETWORK_TYPE))
                            .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                }
                return true;
            } else if (preference == mButton4glte) {
                return false;
            } else if (preference == mButtonDataRoam) {
                if (DBG) log("onPreferenceChange: preference is mButtonDataRoam.");

                //normally called on the toggle click
                if (!mButtonDataRoam.isChecked()) {
                    PersistableBundle carrierConfig = mCarrierConfigManager.getConfigForSubId(
                            mSubId);
                    if (carrierConfig != null && carrierConfig.getBoolean(
                            CarrierConfigManager.KEY_DISABLE_CHARGE_INDICATION_BOOL)) {
                        mTelephonyManager.setDataRoamingEnabled(true);
                        return true;
                    } else {
                        // First confirm with a warning dialog about charges
                        mOkClicked = false;
                        mRoamingDialogFragment = new RoamingDialogFragment();
                        Bundle b = new Bundle();
                        b.putInt(RoamingDialogFragment.SUB_ID_KEY, mSubId);
                        mRoamingDialogFragment.setArguments(b);
                        mRoamingDialogFragment.showAllowingStateLoss(
                                getFragmentManager(), ROAMING_TAG);
                        // Don't update the toggle unless the confirm button is actually pressed.
                        return false;
                    }
                } else {
                    mTelephonyManager.setDataRoamingEnabled(false);
                    return true;
                }
            } else if (preference == mVideoCallingPref) {
                // If mButton4glte is not checked, mVideoCallingPref should be disabled.
                // So it only makes sense to call phoneMgr.enableVideoCalling if it's checked.
                if (mButton4glte.isChecked()) {
                    mImsMgr.setVtSetting((boolean) objValue);
                    return true;
                } else {
                    loge("mVideoCallingPref should be disabled if mButton4glte is not checked.");
                    mVideoCallingPref.setEnabled(false);
                    return false;
                }
            } else if (preference == getPreferenceScreen()
                    .findPreference(BUTTON_CDMA_SYSTEM_SELECT_KEY)
                    || preference == getPreferenceScreen()
                    .findPreference(BUTTON_CDMA_SUBSCRIPTION_KEY)) {
                return true;
            } else if (preference == mBillingCyclePref) {
                return true;
            } else if (preference == mMmsMessagePref) {
                handleMmsMessagePrefChange();
                return true;
            } else if (preference == mDataDuringCallsPref) {
                return false;
            } else if (preference == mEnable5gPref) {
                handleEnable5gPrefChange();
                return true;
            } else if (preference == mEnable4gDataPref) {
                handleEnable4gDataPrefChange();
                return true;
            } else if (preference == mContactDiscoveryOptInPref) {
                return true;
            } else if (preference == mPlmnSettingsPref) {
                return true;
            } else if (preference == mAutoSelectNetworkTypePref) {
                return true;
            } else if (preference == mAttDisable2gPref) {
                return false;
            } else if (preference == mAttFemtocellPref) {
                return true;
            } else if (preference == mTmoNetworkModePref) {
                handleTmoNetworkModePrefChange((String) objValue);
                return true;
            } else if (preference == mVzwNetworkModePref) {
                handleVzwNetworkModePrefChange((String) objValue);
                return true;
            } else if (preference == mVzwFemtocellPref) {
                handleVzwFemtocellPrefChange((String) objValue);
                return true;
            } else if (preference == mVfEnable4pt5gPref) {
                return true;
            } else if (preference == mSprintRoamingPref) {
                return true;
            }

            updateBody();
            // always let the preference setting proceed.
            return true;
        }

        private void handleMmsMessagePrefChange() {
            boolean mmsMessageEnabled = !mMmsMessagePref.isChecked();
            boolean ret = true;
            mTelephonyManager.setMobileDataPolicyEnabled(
                    TelephonyManager.MOBILE_DATA_POLICY_MMS_ALWAYS_ALLOWED,
                    mmsMessageEnabled);
            if (ret) {
                mMmsMessagePref.setChecked(mmsMessageEnabled);
            } else {
                mMmsMessagePref.setChecked(!mmsMessageEnabled);
                Log.e(LOG_TAG, "handleMmsMessagePrefChange, subId=" + mSubId
                        + ", mmsMessageEnabled=" + mmsMessageEnabled
                        + ", ret=" + ret);
            }
        }

        private void handleDataDuringCallsPrefClick() {
            boolean isChecked = !mDataDuringCallsPref.isChecked();
            if (isChecked) {
                AlertDialog.Builder builder = new AlertDialog.Builder(getContext())
                        .setTitle(getContext().getString(
                                R.string.data_during_calls_title))
                        .setMessage(getContext().getString(
                                R.string.data_during_calls_prompt))
                        .setOnCancelListener(new DialogInterface.OnCancelListener() {
                            @Override
                            public void onCancel(DialogInterface dialog) {
                                Log.d(LOG_TAG, "onCancel");
                            }})
                        .setOnDismissListener(new DialogInterface.OnDismissListener() {
                            @Override
                            public void onDismiss(DialogInterface dialog) {
                                Log.d(LOG_TAG, "onDismiss");
                                mDataDuringCallsDialog = null;
                            }})
                        .setPositiveButton(
                                getContext().getString(android.R.string.ok),
                                new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                        Log.d(LOG_TAG, "onClick, OK.");
                                        handleDataDuringCallsPrefChange(true);
                                    }
                                })
                        .setNegativeButton(
                                getContext().getString(android.R.string.cancel),
                                new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                        Log.d(LOG_TAG, "onClick, Cancel.");
                                    }
                                });
                mDataDuringCallsDialog = builder.show();
            } else {
                handleDataDuringCallsPrefChange(isChecked);
            }
        }

        private void handleDataDuringCallsPrefChange(boolean state) {
            boolean ret = true;
            mTelephonyManager.setMobileDataPolicyEnabled(
                    TelephonyManager.MOBILE_DATA_POLICY_DATA_ON_NON_DEFAULT_DURING_VOICE_CALL,
                    state);
            if (ret) {
                mDataDuringCallsPref.setChecked(state);
            } else {
                mDataDuringCallsPref.setChecked(!state);
                Log.e(LOG_TAG, "handleDataDuringCallsPrefChange, subId=" + mSubId
                        + ", state=" + state + ", ret=" + ret);
            }
        }

        private void handleEnable4gDataPrefChange() {
            boolean isChecked = !mEnable4gDataPref.isChecked();
            int networkMode = isChecked
                    ? TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO_GSM_WCDMA
                    : TelephonyManager.NETWORK_MODE_GLOBAL;

            mEnable4gDataPref.setEnabled(false);
            //Set the modem network mode
            new SetPreferredNetworkAsyncTask(
                    mTelephonyManager,
                    mSubId,
                    networkMode,
                    mHandler.obtainMessage(MyHandler.MESSAGE_SET_PREFERRED_NETWORK_TYPE))
                    .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
        }

        private void handleEnable5gPrefChange() {
            boolean isChecked = !mEnable5gPref.isChecked();
            int networkMode = isChecked
                    ? TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA
                    : TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA;

            mEnable5gPref.setEnabled(false);
            //Set the modem network mode
            new SetPreferredNetworkAsyncTask(
                    mTelephonyManager,
                    mSubId,
                    networkMode,
                    mHandler.obtainMessage(MyHandler.MESSAGE_SET_PREFERRED_NETWORK_TYPE))
                    .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
        }

        private void handleEnhanced4gLtePrefClick() {
            boolean isChecked = !mButton4glte.isChecked();
            boolean needToast = isImsSwitching();
            if (needToast) {
                Toast.makeText(getContext(), R.string.switch_not_in_use_string,
                        Toast.LENGTH_SHORT).show();
                return;
            }

            boolean needDialog = isCtVolteDialogNeeded(isChecked);
            if (needDialog) {
                AlertDialog.Builder builder = new AlertDialog.Builder(getContext())
                        .setMessage(getContext().getString(
                                R.string.ctvolte_unavailable_message))
                        .setOnCancelListener(new DialogInterface.OnCancelListener() {
                            @Override
                            public void onCancel(DialogInterface dialog) {
                                Log.d(LOG_TAG, "onCancel");
                            }})
                        .setOnDismissListener(new DialogInterface.OnDismissListener() {
                            @Override
                            public void onDismiss(DialogInterface dialog) {
                                Log.d(LOG_TAG, "onDismiss");
                                mEnhanced4gLteDialog = null;
                            }})
                        .setPositiveButton(
                                getContext().getString(android.R.string.ok),
                                new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                        Log.d(LOG_TAG, "onClick, OK.");
                                        handleEnhanced4gLtePrefChange(true);
                                    }
                                })
                        .setNegativeButton(
                                getContext().getString(android.R.string.cancel),
                                new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                        Log.d(LOG_TAG, "onClick, Cancel.");
                                    }
                                });
                mEnhanced4gLteDialog = builder.show();
            } else {
                handleEnhanced4gLtePrefChange(isChecked);
            }
        }

        private void handleEnhanced4gLtePrefChange(boolean state) {
            mButton4glte.setChecked(state);
            mImsMgr.setEnhanced4gLteModeSetting(state);
        }

        private void handleAttDisable2gPrefClick() {
            boolean isChecked = !mAttDisable2gPref.isChecked();
            if (!isChecked) {
                AlertDialog.Builder builder = new AlertDialog.Builder(getContext())
                        .setTitle(getContext().getString(
                                R.string.att_disable_2g_dialog_title))
                        .setMessage(getContext().getString(
                                R.string.att_disable_2g_dialog_message))
                        .setOnCancelListener(new DialogInterface.OnCancelListener() {
                            @Override
                            public void onCancel(DialogInterface dialog) {
                                Log.d(LOG_TAG, "onCancel");
                            }})
                        .setOnDismissListener(new DialogInterface.OnDismissListener() {
                            @Override
                            public void onDismiss(DialogInterface dialog) {
                                Log.d(LOG_TAG, "onDismiss");
                                mAttDisable2gDialog = null;
                            }})
                        .setPositiveButton(
                                getContext().getString(android.R.string.yes),
                                new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                        Log.d(LOG_TAG, "onClick, OK.");
                                        handleDisable2gChange(true);
                                    }
                                })
                        .setNegativeButton(
                                getContext().getString(android.R.string.no),
                                new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                        Log.d(LOG_TAG, "onClick, Cancel.");
                                    }
                                });
                mAttDisable2gDialog = builder.show();
            } else {
                handleDisable2gChange(false);
            }
        }

        private void handleDisable2gChange(boolean state) {
            new Disable2gAsyncTask(
                    mTelephonyManager,
                    mPhoneId,
                    state,
                    true,
                    mHandler.obtainMessage(MyHandler.MESSAGE_SET_DISABLE_2G))
                    .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
        }

        private void handleAttFemtocellPrefClick() {
            if (!mAttFemtocellPref.isEnabled()) {
                return;
            }

            mAttFemtocellPref.setEnabled(false);
            mFemtocellState = FEMTOCELL_STATE_ATT_GETTING_LIST;
            mFemtocellCount = 0;
            mFemtocellIndex = 0;

            showFemtocellProgressDialog(R.string.att_femtocell_searching);

            new FemtocellGetAsyncTask(
                    mTelephonyManager,
                    mPhoneId,
                    true,
                    mHandler.obtainMessage(MyHandler.MESSAGE_GET_FEMTOCELL))
                    .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
        }

        private void showFemtocellProgressDialog(int msgId) {
            log("showFemtocellProgressDialog");

            if (mFemtocellDialog != null && mFemtocellDialog.isShowing()) {
                mFemtocellDialog.setMessage(getContext().getText(msgId));
                return;
            }

            mFemtocellDialog = new ProgressDialog(getContext());
            mFemtocellDialog.setMessage(getContext().getText(msgId));
            mFemtocellDialog.setIndeterminate(true);
            mFemtocellDialog.setCancelable(true);
            mFemtocellDialog.setCanceledOnTouchOutside(false);
            mFemtocellDialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface dialog) {
                    Log.d(LOG_TAG, "onDismiss, femtocellState=" + mFemtocellState);
                    if (mFemtocellState == FEMTOCELL_STATE_ATT_GETTING_LIST) {
                        new FemtocellGetAsyncTask(mTelephonyManager, mPhoneId, false, null)
                                .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                        mAttFemtocellPref.setEnabled(hasActiveSubscriptions());
                    }
                    mFemtocellState = FEMTOCELL_STATE_NONE;
                    if (mFemtocellDialog != null) {
                        mFemtocellDialog = null;
                    }
                }
            });
            mFemtocellDialog.show();
        }

        private void startFemtocellSelection(int index) {
            log("startFemtocellSelection, femtoState=" + mFemtocellState
                    + ", index=" + index);
            if (mFemtocellState == FEMTOCELL_STATE_ATT_SELECTING_CELL) {
                if (index >= mFemtocellCount) {
                    return;
                }

                final FemtoCellInfo cellInfo = mFemtocellList.get(index);

                new FemtocellSelectAsyncTask(mTelephonyManager, mPhoneId, cellInfo,
                        mHandler.obtainMessage(MyHandler.MESSAGE_SELECT_FEMTOCELL))
                        .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
            }
        }

        private void showFemtocellSuccessToast(int msgId) {
            mFemtocellState = FEMTOCELL_STATE_DONE;
            if (mFemtocellDialog != null && mFemtocellDialog.isShowing()) {
                mFemtocellDialog.dismiss();
            }
            Toast.makeText(getContext(), msgId, Toast.LENGTH_LONG).show();
        }

        private void showFemtocellFailedToast(int msgId) {
            mFemtocellState = FEMTOCELL_STATE_FAILED;
            if (mFemtocellDialog != null && mFemtocellDialog.isShowing()) {
                mFemtocellDialog.dismiss();
            }
            Toast.makeText(getContext(), msgId, Toast.LENGTH_LONG).show();
        }

        private void handleTmoNetworkModePrefChange(String mode) {
            mTmoNetworkModePref.setValue(mode);
            int buttonNetworkMode;
            buttonNetworkMode = Integer.parseInt(mode);
            if (DBG) log("onPreferenceChange, buttonNetworkMode=" + buttonNetworkMode);
            int settingsNetworkMode = getPreferredNetworkMode();
            if (buttonNetworkMode != settingsNetworkMode
                    || (buttonNetworkMode == TelephonyManager.NETWORK_MODE_LTE_GSM_WCDMA
                            && isDisable2gEnabled())) {
                int modemNetworkMode;
                // if new mode is invalid ignore it
                switch (buttonNetworkMode) {
                    case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA:
                    case TelephonyManager.NETWORK_MODE_NR_LTE:
                    case TelephonyManager.NETWORK_MODE_LTE_GSM_WCDMA:
                    case TelephonyManager.NETWORK_MODE_LTE_WCDMA:
                    case TelephonyManager.NETWORK_MODE_GSM_ONLY:
                        // This is one of the modes we recognize
                        modemNetworkMode = buttonNetworkMode;
                        break;
                    default:
                        loge("onPreferenceChange, invalid Network Mode ("
                                + buttonNetworkMode+ ") chosen. Ignore.");
                        return;
                }

                if (buttonNetworkMode == TelephonyManager.NETWORK_MODE_LTE_WCDMA) {
                    if (!isDisable2gEnabled()) {
                        AlertDialog.Builder builder = new AlertDialog.Builder(getContext())
                                .setTitle(getContext().getString(
                                        R.string.tmo_disable_2g_dialog_title))
                                .setMessage(getContext().getString(
                                        R.string.tmo_disable_2g_dialog_message))
                                .setOnCancelListener(new DialogInterface.OnCancelListener() {
                                    @Override
                                    public void onCancel(DialogInterface dialog) {
                                        Log.d(LOG_TAG, "onCancel");
                                    }})
                                .setOnDismissListener(new DialogInterface.OnDismissListener() {
                                    @Override
                                    public void onDismiss(DialogInterface dialog) {
                                        Log.d(LOG_TAG, "onDismiss");
                                        UpdateTmoNetworkModeValueAndSummary(settingsNetworkMode);
                                        mTmoDisable2gDialog = null;
                                    }})
                                .setPositiveButton(
                                        getContext().getString(android.R.string.yes),
                                        new DialogInterface.OnClickListener() {
                                            @Override
                                            public void onClick(DialogInterface dialog, int which) {
                                                Log.d(LOG_TAG, "onClick, OK.");
                                                handleDisable2gChange(true);
                                                mTmoNetworkModePref.setEnabled(false);
                                                //Set the modem network mode
                                                new SetPreferredNetworkAsyncTask(
                                                        mTelephonyManager,
                                                        mSubId,
                                                        TelephonyManager.NETWORK_MODE_LTE_GSM_WCDMA,
                                                        mHandler.obtainMessage(
                                                                MyHandler.MESSAGE_SET_PREFERRED_NETWORK_TYPE))
                                                        .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                                            }
                                        })
                                .setNegativeButton(
                                        getContext().getString(android.R.string.no),
                                        new DialogInterface.OnClickListener() {
                                            @Override
                                            public void onClick(DialogInterface dialog, int which) {
                                                Log.d(LOG_TAG, "onClick, Cancel.");
                                            }
                                        });
                        mTmoDisable2gDialog = builder.show();
                        return;
                    }
                } else {
                    if (isDisable2gEnabled()) {
                        handleDisable2gChange(false);
                    }
                }

                //Set the modem network mode
                new SetPreferredNetworkAsyncTask(
                        mTelephonyManager,
                        mSubId,
                        modemNetworkMode,
                        mHandler.obtainMessage(MyHandler.MESSAGE_SET_PREFERRED_NETWORK_TYPE))
                        .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
            }
        }

        private void handleVzwNetworkModePrefChange(String mode) {
            mVzwNetworkModePref.setValue(mode);
            int buttonNetworkMode;
            buttonNetworkMode = Integer.parseInt(mode);
            if (DBG) log("onPreferenceChange, buttonNetworkMode=" + buttonNetworkMode);
            int settingsNetworkMode = getPreferredNetworkMode();
            if (buttonNetworkMode != settingsNetworkMode) {
                int modemNetworkMode;
                // if new mode is invalid ignore it
                switch (buttonNetworkMode) {
                    case TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO:
                    case TelephonyManager.NETWORK_MODE_LTE_ONLY:
                    case TelephonyManager.NETWORK_MODE_WCDMA_PREF:
                    case TelephonyManager.NETWORK_MODE_LTE_GSM_WCDMA:
                        // This is one of the modes we recognize
                        modemNetworkMode = buttonNetworkMode;
                        break;
                    default:
                        loge("onPreferenceChange, invalid Network Mode ("
                                + buttonNetworkMode+ ") chosen. Ignore.");
                        return;
                }

                UpdateVzwNetworkModeValueAndSummary(buttonNetworkMode);

                mVzwNetworkModePref.setEnabled(false);
                //Set the modem network mode
                new SetPreferredNetworkAsyncTask(
                        mTelephonyManager,
                        mSubId,
                        modemNetworkMode,
                        mHandler.obtainMessage(MyHandler.MESSAGE_SET_PREFERRED_NETWORK_TYPE))
                        .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
            }
        }

        private void handleVzwFemtocellPrefChange(String mode) {
            new FemtocellModeAsyncTask(
                    mTelephonyManager,
                    mPhoneId,
                    Integer.parseInt(mode),
                    true,
                    mHandler.obtainMessage(MyHandler.MESSAGE_SET_FEMTOCELL_MODE))
                    .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
        }

        private boolean is4gLtePrefEnabled(PersistableBundle carrierConfig) {
            return mImsMgr != null
                    && mImsMgr.isNonTtyOrTtyOnVolteEnabled()
                    && carrierConfig.getBoolean(
                            CarrierConfigManager.KEY_EDITABLE_ENHANCED_4G_LTE_BOOL);
        }

        private boolean isCtVoltePrefEnabled() {
            boolean enabled = false;
            if (TelephonyUtils.isCtVolteEnabled() && TelephonyUtils.isCtSim(mPhoneId)) {
                if (TelephonyUtils.isCt4gSim(mPhoneId)) {
                    if (TelephonyUtils.isCtAutoVolteEnabled()) {
                        enabled = true;
                    } else {
                        int networkType = getPreferredNetworkMode();
                        switch (networkType) {
                            case TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO:
                            case TelephonyManager.NETWORK_MODE_LTE_GSM_WCDMA:
                            case TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO_GSM_WCDMA:
                            case TelephonyManager.NETWORK_MODE_LTE_ONLY:
                            case TelephonyManager.NETWORK_MODE_LTE_WCDMA:
                            case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA:
                            case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_GSM:
                            case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_WCDMA:
                            case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_GSM_WCDMA:
                            case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA:
                            case TelephonyManager.NETWORK_MODE_NR_LTE:
                            case TelephonyManager.NETWORK_MODE_NR_LTE_CDMA_EVDO:
                            case TelephonyManager.NETWORK_MODE_NR_LTE_GSM_WCDMA:
                            case TelephonyManager.NETWORK_MODE_NR_LTE_CDMA_EVDO_GSM_WCDMA:
                            case TelephonyManager.NETWORK_MODE_NR_LTE_WCDMA:
                            case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA:
                            case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_GSM:
                            case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_WCDMA:
                            case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_GSM_WCDMA:
                            case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA:
                                enabled = true;
                                break;

                            default:
                                break;
                        }
                    }
                }
            } else {
                enabled = true;
            }

            return enabled;
        }

        private boolean isImsSwitching() {
            try {
                int state = MtkImsManagerEx.getInstance().getImsState(mPhoneId);
                Log.d(LOG_TAG, "isImsSwitching, state=" + state);
                switch (state) {
                    case MtkPhoneConstants.IMS_STATE_ENABLING:
                    case MtkPhoneConstants.IMS_STATE_DISABLING:
                        return true;

                    default:
                        return false;
                }
            } catch (ImsException e) {
                Log.e(LOG_TAG, "isImsSwitching, e=" + e);
                return false;
            }
        }

        private boolean isCtVolteDialogNeeded(boolean isChecked) {
            if (TelephonyUtils.isCtVolteEnabled() && TelephonyUtils.isCtSim(mPhoneId)
                    && isChecked) {
                int networkType = mTelephonyManager.getNetworkType(mSubId);
                if (networkType != TelephonyManager.NETWORK_TYPE_LTE
                        && !mTelephonyManager.isNetworkRoaming(mSubId)) {
                    if (!TelephonyUtils.isCtAutoVolteEnabled()) {
                        Log.d(LOG_TAG, "isCtVolteDialogNeeded, return true, networkType="
                                + networkType);
                        return true;
                    }
                }
            }
            return false;
        }

        private boolean isDisable2gEnabled() {
            return mDisable2gMode == DISABLE_2G_MODE_ENABLED;
        }

        public boolean isMtkLCSupport(String rat) {
            boolean isSupport = RatConfiguration.isC2kSupported() &&
                    RatConfiguration.isLteFddSupported() &&
                    !RatConfiguration.isGsmSupported() &&
                    !RatConfiguration.isWcdmaSupported() &&
                    !RatConfiguration.isTdscdmaSupported();
            boolean isLcSupport = false;
            if (rat.equals("C/Lf")) {
                isLcSupport = true;
            }
            return (isSupport && isLcSupport);
        }

        public boolean isCdmaLessSupport() {
            boolean isSupport = false;
            if ("4".equals(SystemProperties.get(PROP_VZW_DEVICE_TYPE, "0"))) {
                isSupport = true;
            }
            return isSupport;
        }

        private class MyHandler extends Handler {

            static final int MESSAGE_SET_PREFERRED_NETWORK_TYPE = 0;
            static final int MESSAGE_GET_DISABLE_2G = 1;
            static final int MESSAGE_SET_DISABLE_2G = 2;
            static final int MESSAGE_GET_FEMTOCELL = 3;
            static final int MESSAGE_SELECT_FEMTOCELL = 4;
            static final int MESSAGE_GET_FEMTOCELL_MODE = 5;
            static final int MESSAGE_SET_FEMTOCELL_MODE = 6;

            @Override
            public void handleMessage(Message msg) {
                Log.i(LOG_TAG, "handleMessage, msg=" + msg.what);
                final Activity activity = getActivity();
                if (activity == null || activity.isFinishing()
                        || activity.isDestroyed()) {
                    // Access preferences of activity only if it is not destroyed
                    // or if fragment is not attached to an activity.
                    Log.i(LOG_TAG, "handleMessage, activity is null");
                    return;
                }

                final PreferenceScreen prefScrn = getPreferenceScreen();
                if (prefScrn == null) {
                    return;
                }

                switch (msg.what) {
                    case MESSAGE_SET_PREFERRED_NETWORK_TYPE:
                        handleSetPreferredNetworkTypeResponse(msg);
                        break;

                    case MESSAGE_GET_DISABLE_2G:
                        handleGetDisable2gResponse(msg);
                        break;

                    case MESSAGE_SET_DISABLE_2G:
                        handleSetDisable2gResponse(msg);
                        break;

                    case MESSAGE_GET_FEMTOCELL:
                        handleGetFemtocellResponse(msg);
                        break;

                    case MESSAGE_SELECT_FEMTOCELL:
                        handleSelectFemtocellResponse(msg);
                        break;

                    case MESSAGE_GET_FEMTOCELL_MODE:
                        handleGetFemtocellModeResponse(msg);
                        break;

                    case MESSAGE_SET_FEMTOCELL_MODE:
                        handleSetFemtocellModeResponse(msg);
                        break;
                }
            }

            private void handleSetPreferredNetworkTypeResponse(Message msg) {
                boolean success = (boolean) msg.obj;
                Log.i(LOG_TAG, "handleSetPreferredNetworkTypeResponse, success="
                        + success);
                updatePreferredNetworkUIFromDb(true);
            }

            private void handleGetDisable2gResponse(Message msg) {
                int mode = (int) msg.obj;
                Log.i(LOG_TAG, "handleGetDisable2gResponse, mode=" + mode);

                if (mode == DISABLE_2G_MODE_DISABLED
                        || mode == DISABLE_2G_MODE_ENABLED) {
                    mDisable2gMode = mode;
                } else {
                    mDisable2gMode = DISABLE_2G_MODE_INVALID;
                }

                if (getPreferenceScreen().findPreference(
                        BUTTON_ATT_DISABLE_2G_KEY) != null)  {
                    mAttDisable2gPref.setChecked(!isDisable2gEnabled());
                }
                if (getPreferenceScreen().findPreference(
                        BUTTON_TMO_PREFERRED_NETWORK_MODE_KEY) != null)  {
                    UpdateTmoNetworkModeValueAndSummary(getPreferredNetworkMode());
                }
            }

            private void handleSetDisable2gResponse(Message msg) {
                int mode = (int) msg.obj;
                Log.i(LOG_TAG, "handleSetDisable2gResponse, mode=" + mode);

                if (mode == DISABLE_2G_MODE_DISABLED
                        || mode == DISABLE_2G_MODE_ENABLED) {
                    mDisable2gMode = mode;
                } else {
                    mDisable2gMode = DISABLE_2G_MODE_INVALID;
                }

                if (getPreferenceScreen().findPreference(
                        BUTTON_ATT_DISABLE_2G_KEY) != null)  {
                    mAttDisable2gPref.setChecked(!isDisable2gEnabled());
                }
                if (getPreferenceScreen().findPreference(
                        BUTTON_TMO_PREFERRED_NETWORK_MODE_KEY) != null)  {
                    UpdateTmoNetworkModeValueAndSummary(getPreferredNetworkMode());
                }
            }

            private void handleGetFemtocellResponse(Message msg) {
                List<FemtoCellInfo> cellList = (List<FemtoCellInfo>) msg.obj;
                Log.i(LOG_TAG, "handleGetFemtocellResponse, cellList=" + cellList);

                if (mFemtocellState == FEMTOCELL_STATE_ATT_GETTING_LIST) {
                    if (getPreferenceScreen().findPreference(
                            BUTTON_ATT_FEMTOCELL_KEY) != null)  {
                        if (cellList == null || cellList.isEmpty()) {
                            showFemtocellFailedToast(R.string.att_femtocell_search_failed);
                            mAttFemtocellPref.setEnabled(true);
                        } else {
                            mFemtocellList = cellList;
                            mFemtocellCount = cellList.size();
                            mFemtocellIndex = 0;
                            mFemtocellState = FEMTOCELL_STATE_ATT_SELECTING_CELL;
                            startFemtocellSelection(mFemtocellIndex);
                        }
                    }
                }
            }

            private void handleSelectFemtocellResponse(Message msg) {
                boolean success = (boolean) msg.obj;
                Log.i(LOG_TAG, "handleSelectFemtocellResponse, success=" + success);

                if (mFemtocellState == FEMTOCELL_STATE_ATT_GETTING_LIST) {
                    if (getPreferenceScreen().findPreference(
                            BUTTON_ATT_FEMTOCELL_KEY) != null)  {
                        if (success) {
                            showFemtocellSuccessToast(R.string.att_femtocell_search_success);
                            mAttFemtocellPref.setEnabled(true);
                        } else if (++mFemtocellIndex < mFemtocellCount) {
                            startFemtocellSelection(mFemtocellIndex);
                        } else {
                            showFemtocellFailedToast(R.string.att_femtocell_search_failed);
                            mAttFemtocellPref.setEnabled(true);
                        }
                    }
                }
            }

            private void handleGetFemtocellModeResponse(Message msg) {
                int mode = (int) msg.obj;
                Log.i(LOG_TAG, "handleGetFemtocellModeResponse, mode=" + mode);

                if (getPreferenceScreen().findPreference(
                        BUTTON_VZW_FEMTOCELL_KEY) != null)  {
                    switch (mode) {
                        case FEMTOCELL_MODE_CONNECT_TO_ALL:
                        case FEMTOCELL_MODE_CONNECT_TO_NO_OPEN:
                        case FEMTOCELL_MODE_CONNECT_TO_ALLOWED:
                            mFemtocellMode = mode;
                            break;

                        default:
                            mFemtocellMode = FEMTOCELL_MODE_INVALID;
                            break;
                    }
                    UpdateVzwFemtocellModeValueAndSummary(mFemtocellMode);
                }
            }

            private void handleSetFemtocellModeResponse(Message msg) {
                int mode = (int) msg.obj;
                Log.i(LOG_TAG, "handleSetFemtocellModeResponse, mode=" + mode);

                if (getPreferenceScreen().findPreference(
                        BUTTON_VZW_FEMTOCELL_KEY) != null)  {
                    switch (mode) {
                        case FEMTOCELL_MODE_CONNECT_TO_ALL:
                        case FEMTOCELL_MODE_CONNECT_TO_NO_OPEN:
                        case FEMTOCELL_MODE_CONNECT_TO_ALLOWED:
                            mFemtocellMode = mode;
                            break;

                        default:
                            break;
                    }
                    UpdateVzwFemtocellModeValueAndSummary(mFemtocellMode);
                }
            }
        }

        private int getPreferredNetworkMode() {
            int networkMode = MobileNetworkUtils.getNetworkTypeFromRaf(
                    (int) mTelephonyManager.getAllowedNetworkTypesForReason(
                            TelephonyManager.ALLOWED_NETWORK_TYPES_REASON_USER));
            Log.d(LOG_TAG, "getPreferredNetworkMode: " + networkMode);
            networkMode = reduceNrToLteNetworkType(networkMode);//add by lrj
            return networkMode;
        }

        //add by lrj begin
        private int reduceNrToLteNetworkType(int networkType) {
            switch (networkType) {
                case TelephonyManager.NETWORK_MODE_NR_LTE:
                    return TelephonyManager.NETWORK_MODE_LTE_ONLY;
                case TelephonyManager.NETWORK_MODE_NR_LTE_CDMA_EVDO:
                    return TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO;
                case TelephonyManager.NETWORK_MODE_NR_LTE_GSM_WCDMA:
                    return TelephonyManager.NETWORK_MODE_LTE_GSM_WCDMA;
                case TelephonyManager.NETWORK_MODE_NR_LTE_CDMA_EVDO_GSM_WCDMA:
                    return TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO_GSM_WCDMA;
                case TelephonyManager.NETWORK_MODE_NR_LTE_WCDMA:
                    return TelephonyManager.NETWORK_MODE_LTE_WCDMA;
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA:
                    return TelephonyManager.NETWORK_MODE_LTE_TDSCDMA;
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_GSM:
                    return TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_GSM;
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_WCDMA:
                    return TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_WCDMA;
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_GSM_WCDMA:
                    return TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_GSM_WCDMA;
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA:
                    return TelephonyManager
                            .NETWORK_MODE_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA;
                default:
                    return networkType;
            }
        }
        //add by lrj end

        private void updatePreferredNetworkUIFromDb(boolean needUpdateState) {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            boolean hasActiveSub = hasActiveSubscriptions();

            boolean preferredNetworkModeShown =
                    (prefScrn.findPreference(BUTTON_PREFERED_NETWORK_MODE) != null);
            boolean enabledNetworkShown =
                    (prefScrn.findPreference(BUTTON_ENABLED_NETWORKS_KEY) != null);
            boolean enable5gShown =
                    (prefScrn.findPreference(BUTTON_ENABLE_5G_KEY) != null);
            boolean enable4gDataShown =
                    (prefScrn.findPreference(BUTTON_ENABLE_4G_DATA_KEY) != null);
            boolean tmoPreferredNetworkModeShown =
                    (prefScrn.findPreference(
                            BUTTON_TMO_PREFERRED_NETWORK_MODE_KEY) != null);
            boolean vzwPreferredNetworkModeShown =
                    (prefScrn.findPreference(
                            BUTTON_VZW_PREFERRED_NETWORK_MODE_KEY) != null);

            int settingsNetworkMode = getPreferredNetworkMode();
            log("updatePreferredNetworkUIFromDb, settingsNetworkMode=" +
                        settingsNetworkMode);

            if (preferredNetworkModeShown) {
                UpdatePreferredNetworkModeValueAndSummary(settingsNetworkMode);
                if (needUpdateState) {
                    mButtonPreferredNetworkMode.setEnabled(hasActiveSub);
                }
            }
            UpdateEnabledNetworksValueAndSummary(settingsNetworkMode);
            if (enabledNetworkShown) {
                if (needUpdateState) {
                    mButtonEnabledNetworks.setEnabled(hasActiveSub);
                }
            }
            if (enable5gShown) {
                UpdateEnable5gValueAndSummary(settingsNetworkMode);
                if (needUpdateState) {
                    mEnable5gPref.setEnabled(hasActiveSub);
                }
            }
            if (enable4gDataShown) {
                UpdateEnable4gDataValueAndSummary(settingsNetworkMode);
                if (needUpdateState) {
                    mEnable4gDataPref.setEnabled(hasActiveSub);
                }
            }
            if (tmoPreferredNetworkModeShown) {
                UpdateTmoNetworkModeValueAndSummary(settingsNetworkMode);
                if (needUpdateState) {
                    mTmoNetworkModePref.setEnabled(hasActiveSub);
                }
            }
            if (vzwPreferredNetworkModeShown) {
                UpdateVzwNetworkModeValueAndSummary(settingsNetworkMode);
                if (needUpdateState) {
                    mVzwNetworkModePref.setEnabled(hasActiveSub);
                }
            }
        }

        private void UpdatePreferredNetworkModeValueAndSummary(int networkMode) {
            mButtonPreferredNetworkMode.setValue(Integer.toString(networkMode));
            switch(networkMode) {
                case TelephonyManager.NETWORK_MODE_WCDMA_PREF:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_wcdma_perf_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_GSM_ONLY:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_gsm_only_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_WCDMA_ONLY:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_wcdma_only_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_GSM_UMTS:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_gsm_wcdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_CDMA_EVDO:
                    if (mTelephonyManager.isLteCdmaEvdoGsmWcdmaEnabled()) {
                        mButtonPreferredNetworkMode.setSummary(
                                R.string.preferred_network_mode_cdma_summary);
                    } else {
                        mButtonPreferredNetworkMode.setSummary(
                                R.string.preferred_network_mode_cdma_evdo_summary);
                    }
                    break;
                case TelephonyManager.NETWORK_MODE_CDMA_NO_EVDO:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_cdma_only_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_EVDO_NO_CDMA:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_evdo_only_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_GLOBAL:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_cdma_evdo_gsm_wcdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_lte_cdma_evdo_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_LTE_GSM_WCDMA:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_lte_gsm_wcdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO_GSM_WCDMA:
                    if (mTelephonyManager.getPhoneType() == PhoneConstants.PHONE_TYPE_CDMA
                            || mIsGlobalCdma
                            || isWorldMode(mCarrierConfigManager.getConfigForSubId(mSubId))) {
                        mButtonPreferredNetworkMode.setSummary(
                                R.string.preferred_network_mode_global_summary);
                    } else {
                        mButtonPreferredNetworkMode.setSummary(
                                R.string.preferred_network_mode_lte_summary);
                    }
                    break;
                case TelephonyManager.NETWORK_MODE_LTE_ONLY:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_lte_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_LTE_WCDMA:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_lte_wcdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_TDSCDMA_ONLY:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_tdscdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_TDSCDMA_WCDMA:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_tdscdma_wcdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_lte_tdscdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_TDSCDMA_GSM:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_tdscdma_gsm_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_GSM:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_lte_tdscdma_gsm_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_TDSCDMA_GSM_WCDMA:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_tdscdma_gsm_wcdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_WCDMA:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_lte_tdscdma_wcdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_GSM_WCDMA:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_lte_tdscdma_gsm_wcdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_TDSCDMA_CDMA_EVDO_GSM_WCDMA:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_tdscdma_cdma_evdo_gsm_wcdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_lte_tdscdma_cdma_evdo_gsm_wcdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_NR_ONLY:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_nr_only_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_NR_LTE:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_nr_lte_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_NR_LTE_CDMA_EVDO:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_nr_lte_cdma_evdo_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_NR_LTE_GSM_WCDMA:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_nr_lte_gsm_wcdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_NR_LTE_CDMA_EVDO_GSM_WCDMA:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_nr_lte_cdma_evdo_gsm_wcdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_NR_LTE_WCDMA:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_nr_lte_wcdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_nr_lte_tdscdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_GSM:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_nr_lte_tdscdma_gsm_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_WCDMA:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_nr_lte_tdscdma_wcdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_GSM_WCDMA:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_nr_lte_tdscdma_gsm_wcdma_summary);
                    break;
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_nr_lte_tdscdma_cdma_evdo_gsm_wcdma_summary);
                    break;
                default:
                    mButtonPreferredNetworkMode.setSummary(
                            R.string.preferred_network_mode_global_summary);
            }
        }

        private void UpdateEnabledNetworksValueAndSummary(int networkMode) {
            final PersistableBundle carrierConfig =
                    mCarrierConfigManager.getConfigForSubId(mSubId);
            final boolean worldModeOn = isWorldMode(carrierConfig);

            switch (networkMode) {
                case TelephonyManager.NETWORK_MODE_TDSCDMA_WCDMA:
                case TelephonyManager.NETWORK_MODE_TDSCDMA_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_TDSCDMA_GSM:
                    if (mButtonEnabledNetworks.findIndexOfValue(Integer.toString(
                            TelephonyManager.NETWORK_MODE_TDSCDMA_CDMA_EVDO_GSM_WCDMA)) >= 0) {
                        mButtonEnabledNetworks.setValue(Integer.toString(
                                TelephonyManager.NETWORK_MODE_TDSCDMA_CDMA_EVDO_GSM_WCDMA));
                    } else {
                        mButtonEnabledNetworks.setValue(Integer.toString(
                                TelephonyManager.NETWORK_MODE_GLOBAL));
                    }
                    mButtonEnabledNetworks.setSummary(R.string.network_3G);
                    break;
                case TelephonyManager.NETWORK_MODE_WCDMA_ONLY:
                case TelephonyManager.NETWORK_MODE_GSM_UMTS:
                case TelephonyManager.NETWORK_MODE_WCDMA_PREF:
                    if (!mIsGlobalCdma) {
                        mButtonEnabledNetworks.setValue(
                                Integer.toString(TelephonyManager.NETWORK_MODE_GLOBAL));
                        mButtonEnabledNetworks.setSummary(R.string.network_3G);
                    } else {
                        mButtonEnabledNetworks.setValue(
                                Integer.toString(TelephonyManager
                                        .NETWORK_MODE_LTE_CDMA_EVDO_GSM_WCDMA));
                        mButtonEnabledNetworks.setSummary(R.string.network_global);
                    }
                    break;
                case TelephonyManager.NETWORK_MODE_GSM_ONLY:
                    if (!mIsGlobalCdma) {
                        mButtonEnabledNetworks.setValue(
                                Integer.toString(MtkRILConstants.NETWORK_MODE_CDMA_GSM));
                        mButtonEnabledNetworks.setSummary(R.string.network_2G);
                    } else {
                        mButtonEnabledNetworks.setValue(
                                Integer.toString(TelephonyManager
                                        .NETWORK_MODE_LTE_CDMA_EVDO_GSM_WCDMA));
                        mButtonEnabledNetworks.setSummary(R.string.network_global);
                    }
                    break;
                case TelephonyManager.NETWORK_MODE_LTE_GSM_WCDMA:
                    if (worldModeOn) {
                        mButtonEnabledNetworks.setSummary(
                                R.string.preferred_network_mode_lte_gsm_umts_summary);
                        controlCdmaOptions(false);
                        controlGsmOptions(true);
                        break;
                    }
                    if (isSupportTdscdma(carrierConfig) && mButtonEnabledNetworks.findIndexOfValue(
                            Integer.toString(TelephonyManager
                                    .NETWORK_MODE_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA)) >= 0) {
                        mButtonEnabledNetworks.setValue(
                                Integer.toString(TelephonyManager
                                        .NETWORK_MODE_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA));
                        mButtonEnabledNetworks.setSummary(R.string.network_lte);
                        break;
                    }
                case TelephonyManager.NETWORK_MODE_LTE_ONLY:
                case TelephonyManager.NETWORK_MODE_LTE_WCDMA:
                    if (!mIsGlobalCdma) {
                        mButtonEnabledNetworks.setValue(
                                Integer.toString(TelephonyManager
                                        .NETWORK_MODE_LTE_CDMA_EVDO_GSM_WCDMA));
                        mButtonEnabledNetworks.setSummary((mShow4GForLTE == true)
                                ? R.string.network_4G : R.string.network_lte);
                    } else {
                        mButtonEnabledNetworks.setValue(
                                Integer.toString(TelephonyManager
                                        .NETWORK_MODE_LTE_CDMA_EVDO_GSM_WCDMA));
                        mButtonEnabledNetworks.setSummary(R.string.network_global);
                    }
                    break;
                case TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO:
                    if (worldModeOn) {
                        mButtonEnabledNetworks.setSummary(
                                R.string.preferred_network_mode_lte_cdma_summary);
                        controlCdmaOptions(true);
                        controlGsmOptions(false);
                    } else {
                        if (mButtonEnabledNetworks.findIndexOfValue(Integer.toString(
                                TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO)) >= 0) {
                            mButtonEnabledNetworks.setValue(Integer.toString(
                                    TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO));
                        } else {
                            mButtonEnabledNetworks.setValue(Integer.toString(
                                    TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO_GSM_WCDMA));
                        }
                        CharSequence currEntry = mButtonEnabledNetworks.getEntry();
                        if (!TextUtils.isEmpty(currEntry)) {
                            mButtonEnabledNetworks.setSummary(currEntry);
                        } else {
                            mButtonEnabledNetworks.setSummary(R.string.network_lte);
                        }
                    }
                    break;
                case TelephonyManager.NETWORK_MODE_TDSCDMA_CDMA_EVDO_GSM_WCDMA:
                    if (mButtonEnabledNetworks.findIndexOfValue(
                            Integer.toString(TelephonyManager
                                    .NETWORK_MODE_TDSCDMA_CDMA_EVDO_GSM_WCDMA)) >= 0) {
                        mButtonEnabledNetworks.setValue(
                                Integer.toString(TelephonyManager
                                        .NETWORK_MODE_TDSCDMA_CDMA_EVDO_GSM_WCDMA));
                    } else {
                        mButtonEnabledNetworks.setValue(Integer.toString(
                                TelephonyManager.NETWORK_MODE_GLOBAL));
                    }
                    mButtonEnabledNetworks.setSummary(R.string.network_3G);
                    break;
                case TelephonyManager.NETWORK_MODE_CDMA_EVDO:
                case TelephonyManager.NETWORK_MODE_EVDO_NO_CDMA:
                case TelephonyManager.NETWORK_MODE_GLOBAL:
                    if (networkMode == TelephonyManager.NETWORK_MODE_GLOBAL
                            && isSupportTdscdma(carrierConfig)
                            && mButtonEnabledNetworks.findIndexOfValue(
                                    Integer.toString(TelephonyManager
                                            .NETWORK_MODE_TDSCDMA_CDMA_EVDO_GSM_WCDMA)) >= 0) {
                        mButtonEnabledNetworks.setValue(
                                Integer.toString(TelephonyManager
                                        .NETWORK_MODE_TDSCDMA_CDMA_EVDO_GSM_WCDMA));
                        mButtonEnabledNetworks.setSummary(R.string.network_lte);
                    } else {
                        mButtonEnabledNetworks.setValue(
                                Integer.toString(TelephonyManager.NETWORK_MODE_GLOBAL));
                    }
                    mButtonEnabledNetworks.setSummary(R.string.network_3G);
                    break;
                case TelephonyManager.NETWORK_MODE_CDMA_NO_EVDO:
                    if (mButtonEnabledNetworks.findIndexOfValue(Integer.toString(
                            MtkRILConstants.NETWORK_MODE_CDMA_GSM)) >= 0) {
                        mButtonEnabledNetworks.setValue(Integer.toString(
                                MtkRILConstants.NETWORK_MODE_CDMA_GSM));
                        mButtonEnabledNetworks.setSummary(R.string.network_2G);
                    } else {
                        mButtonEnabledNetworks.setValue(Integer.toString(
                                TelephonyManager.NETWORK_MODE_CDMA_NO_EVDO));
                        mButtonEnabledNetworks.setSummary(R.string.network_1x);
                    }
                    break;
                case TelephonyManager.NETWORK_MODE_TDSCDMA_ONLY:
                    mButtonEnabledNetworks.setValue(
                            Integer.toString(TelephonyManager.NETWORK_MODE_TDSCDMA_ONLY));
                    mButtonEnabledNetworks.setSummary(R.string.network_3G);
                    break;
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_GSM:
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA:
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_WCDMA:
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO_GSM_WCDMA:
                    if (isSupportTdscdma(carrierConfig)
                        && mButtonEnabledNetworks.findIndexOfValue(
                                Integer.toString(TelephonyManager
                                        .NETWORK_MODE_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA)) >= 0) {
                        mButtonEnabledNetworks.setValue(
                                Integer.toString(TelephonyManager
                                        .NETWORK_MODE_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA));
                        mButtonEnabledNetworks.setSummary(R.string.network_lte);
                    } else {
                        if (!isSupportTdscdma(carrierConfig) && worldModeOn) {
                            controlCdmaOptions(true);
                            controlGsmOptions(false);
                        }

                        mButtonEnabledNetworks.setValue(
                                Integer.toString(TelephonyManager
                                        .NETWORK_MODE_LTE_CDMA_EVDO_GSM_WCDMA));
                        if (mPhoneType == PhoneConstants.PHONE_TYPE_CDMA
                                || mIsGlobalCdma || worldModeOn || mShowCdmaOption) {
                            mButtonEnabledNetworks.setSummary(R.string.network_global);
                        } else {
                            mButtonEnabledNetworks.setSummary((mShow4GForLTE == true)
                                    ? R.string.network_4G : R.string.network_lte);
                        }
                    }
                    break;
                case TelephonyManager.NETWORK_MODE_NR_ONLY:
                case TelephonyManager.NETWORK_MODE_NR_LTE:
                case TelephonyManager.NETWORK_MODE_NR_LTE_WCDMA:
                    mButtonEnabledNetworks.setValue(Integer.toString(
                            TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA));
                    mButtonEnabledNetworks.setSummary(
                            getContext().getString(R.string.network_5G)
                            + getContext().getString(R.string.network_recommended));
                    break;
                case TelephonyManager.NETWORK_MODE_NR_LTE_CDMA_EVDO:
                    if (worldModeOn) {
                        controlCdmaOptions(true);
                        controlGsmOptions(false);
                    }
                    mButtonEnabledNetworks.setValue(Integer.toString(
                            TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA));
                    mButtonEnabledNetworks.setSummary(
                            getContext().getString(R.string.network_5G)
                            + getContext().getString(R.string.network_recommended));
                    break;
                case TelephonyManager.NETWORK_MODE_NR_LTE_GSM_WCDMA:
                    if (worldModeOn) {
                        controlCdmaOptions(false);
                        controlGsmOptions(true);
                    }
                    mButtonEnabledNetworks.setValue(Integer.toString(
                            TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA));
                    mButtonEnabledNetworks.setSummary(
                            getContext().getString(R.string.network_5G)
                            + getContext().getString(R.string.network_recommended));
                    break;
                case TelephonyManager.NETWORK_MODE_NR_LTE_CDMA_EVDO_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_GSM:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA:
                    if (!isSupportTdscdma(carrierConfig) && worldModeOn) {
                        controlCdmaOptions(true);
                        controlGsmOptions(false);
                    }
                    mButtonEnabledNetworks.setValue(Integer.toString(
                            TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA));
                    mButtonEnabledNetworks.setSummary(
                            getContext().getString(R.string.network_5G)
                            + getContext().getString(R.string.network_recommended));
                    break;
                case MtkRILConstants.NETWORK_MODE_CDMA_GSM:
                    if (mButtonEnabledNetworks.findIndexOfValue(Integer.toString(
                            TelephonyManager.NETWORK_MODE_CDMA_NO_EVDO)) >= 0) {
                        mButtonEnabledNetworks.setValue(Integer.toString(
                                TelephonyManager.NETWORK_MODE_CDMA_NO_EVDO));
                        mButtonEnabledNetworks.setSummary(R.string.network_1x);
                    } else {
                        mButtonEnabledNetworks.setValue(Integer.toString(
                                MtkRILConstants.NETWORK_MODE_CDMA_GSM));
                        mButtonEnabledNetworks.setSummary(R.string.network_2G);
                    }
                    break;
                default:
                    String errMsg = "Invalid Network Mode (" + networkMode + "). Ignore.";
                    loge(errMsg);
                    mButtonEnabledNetworks.setSummary(errMsg);
            }

            updatePreferenceForCapability(mButtonEnabledNetworks);
        }

        private void UpdateEnable5gValueAndSummary(int networkMode) {
            boolean is5gOn = false;
            switch (networkMode) {
                case TelephonyManager.NETWORK_MODE_NR_ONLY:
                case TelephonyManager.NETWORK_MODE_NR_LTE:
                case TelephonyManager.NETWORK_MODE_NR_LTE_CDMA_EVDO:
                case TelephonyManager.NETWORK_MODE_NR_LTE_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_CDMA_EVDO_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_GSM:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA:
                    is5gOn = true;
                    break;

                default:
                    break;
            }
            mEnable5gPref.setChecked(is5gOn);
        }

        private void UpdateEnable4gDataValueAndSummary(int networkMode) {
            boolean is4gOn = false;
            switch (networkMode) {
                case TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO:
                case TelephonyManager.NETWORK_MODE_LTE_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_LTE_ONLY:
                case TelephonyManager.NETWORK_MODE_LTE_WCDMA:
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA:
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_GSM:
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_WCDMA:
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE:
                case TelephonyManager.NETWORK_MODE_NR_LTE_CDMA_EVDO:
                case TelephonyManager.NETWORK_MODE_NR_LTE_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_CDMA_EVDO_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_GSM:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA:
                    is4gOn = true;
                    break;

                default:
                    break;
            }
            mEnable4gDataPref.setChecked(is4gOn);
        }

        private void UpdateTmoNetworkModeValueAndSummary(int networkMode) {
            switch (networkMode) {
                case TelephonyManager.NETWORK_MODE_NR_LTE_CDMA_EVDO:
                case TelephonyManager.NETWORK_MODE_NR_LTE_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_CDMA_EVDO_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_GSM:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA:
                    if (mTmoNetworkModePref.findIndexOfValue(Integer.toString(
                            TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA)) >= 0) {
                        mTmoNetworkModePref.setValue(Integer.toString(
                                TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA));
                        mTmoNetworkModePref.setSummary(R.string.tmo_5g_on);
                    } else {
                        mTmoNetworkModePref.setValue(Integer.toString(
                                TelephonyManager.NETWORK_MODE_LTE_GSM_WCDMA));
                        mTmoNetworkModePref.setSummary(R.string.tmo_lte_on);
                    }
                    break;

                case TelephonyManager.NETWORK_MODE_NR_ONLY:
                case TelephonyManager.NETWORK_MODE_NR_LTE:
                    if (mTmoNetworkModePref.findIndexOfValue(Integer.toString(
                            TelephonyManager.NETWORK_MODE_NR_LTE)) >= 0) {
                        mTmoNetworkModePref.setValue(Integer.toString(
                                TelephonyManager.NETWORK_MODE_NR_LTE));
                        mTmoNetworkModePref.setSummary(R.string.tmo_5g_lte);
                    } else {
                        mTmoNetworkModePref.setValue(Integer.toString(
                                TelephonyManager.NETWORK_MODE_LTE_GSM_WCDMA));
                        mTmoNetworkModePref.setSummary(R.string.tmo_lte_on);
                    }
                    break;

                case TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO:
                case TelephonyManager.NETWORK_MODE_LTE_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_LTE_ONLY:
                case TelephonyManager.NETWORK_MODE_LTE_WCDMA:
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA:
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_GSM:
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_WCDMA:
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_GSM_WCDMA:
                case TelephonyManager.NETWORK_MODE_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA:
                    if (!isDisable2gEnabled()) {
                        if (mTmoNetworkModePref.findIndexOfValue(Integer.toString(
                            TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA)) >= 0) {
                            mTmoNetworkModePref.setValue(Integer.toString(
                                    TelephonyManager.NETWORK_MODE_LTE_GSM_WCDMA));
                            mTmoNetworkModePref.setSummary(R.string.tmo_lte_3g_2g);
                        } else {
                            mTmoNetworkModePref.setValue(Integer.toString(
                                    TelephonyManager.NETWORK_MODE_LTE_GSM_WCDMA));
                            mTmoNetworkModePref.setSummary(R.string.tmo_lte_on);
                        }
                    } else {
                        mTmoNetworkModePref.setValue(Integer.toString(
                                TelephonyManager.NETWORK_MODE_LTE_WCDMA));
                        mTmoNetworkModePref.setSummary(R.string.tmo_lte_3g);
                    }
                    break;

                case TelephonyManager.NETWORK_MODE_WCDMA_PREF:
                case TelephonyManager.NETWORK_MODE_WCDMA_ONLY:
                case TelephonyManager.NETWORK_MODE_GSM_UMTS:
                case TelephonyManager.NETWORK_MODE_CDMA_NO_EVDO:
                case TelephonyManager.NETWORK_MODE_CDMA_EVDO:
                case TelephonyManager.NETWORK_MODE_EVDO_NO_CDMA:
                case TelephonyManager.NETWORK_MODE_GLOBAL:
                    mTmoNetworkModePref.setValue(Integer.toString(
                            TelephonyManager.NETWORK_MODE_LTE_WCDMA));
                    mTmoNetworkModePref.setSummary(R.string.tmo_lte_3g);
                    break;

                case MtkRILConstants.NETWORK_MODE_CDMA_GSM:
                case TelephonyManager.NETWORK_MODE_GSM_ONLY:
                    mTmoNetworkModePref.setValue(Integer.toString(TelephonyManager.NETWORK_MODE_GSM_ONLY));
                    mTmoNetworkModePref.setSummary(R.string.tmo_2g_only);
                    break;

                default:
                    String errMsg = "Invalid Network Mode (" + networkMode + "). Ignore.";
                    loge(errMsg);
                    mTmoNetworkModePref.setSummary(errMsg);
                    break;
            }
        }

        private void UpdateVzwNetworkModeValueAndSummary(int networkMode) {
            switch (networkMode) {
                case TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO:
                    mVzwNetworkModePref.setValue(Integer.toString(
                            TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO));
                    mVzwNetworkModePref.setSummary(R.string.vzw_global_mode);
                    break;
                case TelephonyManager.NETWORK_MODE_LTE_ONLY:
                    mVzwNetworkModePref.setValue(Integer.toString(
                            TelephonyManager.NETWORK_MODE_LTE_ONLY));
                    mVzwNetworkModePref.setSummary(R.string.vzw_lte_only_mode);
                    break;
                case TelephonyManager.NETWORK_MODE_WCDMA_PREF :
                    mVzwNetworkModePref.setValue(Integer.toString(
                            TelephonyManager.NETWORK_MODE_WCDMA_PREF));
                    mVzwNetworkModePref.setSummary(R.string.vzw_gsm_umts_mode);
                    break;
                case TelephonyManager.NETWORK_MODE_LTE_GSM_WCDMA :
                    mVzwNetworkModePref.setValue(Integer.toString(
                            TelephonyManager.NETWORK_MODE_LTE_GSM_WCDMA));
                    mVzwNetworkModePref.setSummary(R.string.vzw_global_lte_gsm_umts_mode);
                    break;
                default:
                    String errMsg = "Invalid Network Mode (" + networkMode + "). Ignore.";
                    loge(errMsg);
                    mVzwNetworkModePref.setSummary("");
            }
        }

        private void UpdateVzwFemtocellModeValueAndSummary(int mode) {
            mVzwFemtocellPref.setValue(Integer.toString(mode));
            switch (mode) {
                case FEMTOCELL_MODE_CONNECT_TO_ALL:
                    mVzwFemtocellPref.setSummary(getContext().getText(
                            R.string.vzw_femtocell_connect_to_all));
                    break;
                case FEMTOCELL_MODE_CONNECT_TO_NO_OPEN:
                    mVzwFemtocellPref.setSummary(getContext().getText(
                            R.string.vzw_femtocell_connect_to_no_open));
                    break;
                case FEMTOCELL_MODE_CONNECT_TO_ALLOWED:
                    mVzwFemtocellPref.setSummary(getContext().getText(
                            R.string.vzw_femtocell_connect_only_to_allowed));
                    break;
                default:
                    mVzwFemtocellPref.setSummary(null);
                    break;
            }
        }

        private void revisePreferenceEntryValues(ListPreference preference) {
            CharSequence[] values = preference.getEntryValues();
            int valueNum = values.length;
            String[] newValues = new String[valueNum];
            for (int i = 0; i < valueNum; i++) {
                Integer valueInt = Integer.valueOf(values[i].toString());
                switch (valueInt.intValue()) {
                    case TelephonyManager.NETWORK_MODE_WCDMA_PREF:
                    case TelephonyManager.NETWORK_MODE_CDMA_EVDO:
                        newValues[i] = String.valueOf(TelephonyManager.NETWORK_MODE_GLOBAL);
                        break;

                    case TelephonyManager.NETWORK_MODE_GSM_ONLY:
                        newValues[i] = String.valueOf(
                                MtkRILConstants.NETWORK_MODE_CDMA_GSM);
                        break;

                    case TelephonyManager.NETWORK_MODE_LTE_GSM_WCDMA:
                        newValues[i] = String.valueOf(
                                TelephonyManager.NETWORK_MODE_LTE_CDMA_EVDO_GSM_WCDMA);
                        break;

                    case TelephonyManager.NETWORK_MODE_TDSCDMA_GSM_WCDMA:
                        newValues[i] = String.valueOf(
                                TelephonyManager.NETWORK_MODE_TDSCDMA_CDMA_EVDO_GSM_WCDMA);
                        break;

                    default:
                        newValues[i] = values[i].toString();
                        break;
                }
            }
            preference.setEntryValues(newValues);
        }

        private void updatePreferenceForCapability(ListPreference preference) {
            Context context = getContext();
            String rat = TelephonyUtils.getRadioRatPropertyValue(mPhoneId);
            boolean is4gSupported = TelephonyUtils.is4gSupportedInRat(rat);
            boolean is3gSupported = TelephonyUtils.is3gSupportedInRat(rat);
            boolean is5gDevice = TelephonyUtils.is5gSupportedByDevice();
            boolean is5gSupported = false;

            if (is4gSupported) {
                is5gSupported = TelephonyUtils.is5gSupportedInRat(
                        mPhoneId, rat, mSubscriptionManager);
            }

            log("updatePreferenceForCapability, subId=" + mSubId
                    + ", phoneId=" + mPhoneId + ", 5gDevice=" + is5gDevice
                    + ", 5gSupport=" + is5gSupported
                    + ", 4gSupport=" + is4gSupported
                    + ", 3gSupport=" + is3gSupported);

            if (!is5gDevice && is4gSupported && is3gSupported) {
                return;
            }

            if (!is4gSupported && !is3gSupported) {
                preference.setSummary(R.string.network_2G);
                preference.setEnabled(false);
                return;
            }

            if (TelephonyUtils.isCt3gSim(mPhoneId)) {
                is5gSupported = false;
                is4gSupported = false;
            }

            String strGlobal = context.getString(R.string.network_global);
            String str5g = context.getString(R.string.network_5G)
                    + context.getString(R.string.network_recommended);
            String strLte = context.getString(R.string.network_lte);
            String str4g = context.getString(R.string.network_4G);
            String str3g = context.getString(R.string.network_3G);

            CharSequence[] entries = preference.getEntries();
            CharSequence[] values = preference.getEntryValues();

            int[] validValuesInt = new int[values.length];
            int validCount = 0;
            boolean is5gExist = false;

            for (int i = 0; i < values.length; i++) {
                String entryString = entries[i].toString();
                if (str5g.equals(entryString)) {
                    is5gExist = true;
                }
                if ((!is5gSupported && str5g.equals(entryString))
                        || (!is4gSupported && (strLte.equals(entryString)
                                || str4g.equals(entryString)))
                        || (!is3gSupported && str3g.equals(entryString))) {
                    validValuesInt[i] = -1;
                } else {
                    validValuesInt[i] = Integer.parseInt(values[i].toString());
                    validCount++;
                }
            }

            if (validCount == 0) {
                preference.setEnabled(false);
                log("updatePreferenceForCapability, no valid type for subId=" + mSubId);
                return;
            }

            if (is5gSupported && !is5gExist) {
                validCount++;
            }

            CharSequence[] newEntries = new CharSequence[validCount];
            CharSequence[] newValues = new CharSequence[validCount];
            int count = 0;

            if (is5gSupported && !is5gExist) {
                newEntries[0] = str5g;
                newValues[0] = String.valueOf(TelephonyManager.NETWORK_MODE_NR_LTE_TDSCDMA_CDMA_EVDO_GSM_WCDMA);
                count++;
            }

            for (int i = 0; i < validValuesInt.length; i++) {
                if (validValuesInt[i] != -1) {
                    if (is5gDevice) {
                        if (strLte.equals(entries[i])) {
                            newEntries[count] = context.getString(R.string.network_lte_pure);
                        } else if (str4g.equals(entries[i])) {
                            newEntries[count] = context.getString(R.string.network_4G_pure);
                        } else {
                            newEntries[count] = entries[i];
                        }
                    } else {
                        newEntries[count] = entries[i];
                    }
                    newValues[count] = values[i];
                    count++;
                }
            }

            String valueString = preference.getValue();
            boolean selectedValueExist = false;

            for (int i = 0; i < count; i++) {
                if (valueString.equals(newValues[i].toString())) {
                    selectedValueExist = true;
                    preference.setSummary(newEntries[i]);
                    break;
                }
            }

            preference.setEntries(newEntries);
            preference.setEntryValues(newValues);

            if (!selectedValueExist) {
                preference.setValue(newValues[0].toString());
                preference.setSummary(newEntries[0]);
            }
        }

        @Override
        public void onActivityResult(int requestCode, int resultCode, Intent data) {
            switch(requestCode) {
                case REQUEST_CODE_EXIT_ECM:
                    if (resultCode != Activity.RESULT_CANCELED) {
                        // If the phone exits from ECM mode, show the CDMA Options
                        mCdmaOptions.showDialog(mClickedPreference);
                    }
                    break;

                default:
                    break;
            }
        }

        private void updateCallingCategory() {
            if (mCallingCategory == null) {
                return;
            }

            updateWiFiCallState();
            updateVideoCallState();

            // If all items in calling category is removed, we remove it from
            // the screen. Otherwise we'll see title of the category but nothing
            // is in there.
            if (mCallingCategory.getPreferenceCount() == 0) {
                getPreferenceScreen().removePreference(mCallingCategory);
            } else {
                getPreferenceScreen().addPreference(mCallingCategory);
            }
        }

        private static void log(String msg) {
            Log.d(LOG_TAG, msg);
        }

        private static void loge(String msg) {
            Log.e(LOG_TAG, msg);
        }

        @Override
        public boolean onOptionsItemSelected(MenuItem item) {
            final int itemId = item.getItemId();
            if (itemId == android.R.id.home) {  // See ActionBar#setDisplayHomeAsUpEnabled()
                // Commenting out "logical up" capability. This is a workaround for issue 5278083.
                //
                // Settings app may not launch this activity via UP_ACTIVITY_CLASS but the other
                // Activity that looks exactly same as UP_ACTIVITY_CLASS ("SubSettings" Activity).
                // At that moment, this Activity launches UP_ACTIVITY_CLASS on top of the Activity.
                // which confuses users.
                // TODO: introduce better mechanism for "up" capability here.
            /*Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.setClassName(UP_ACTIVITY_PACKAGE, UP_ACTIVITY_CLASS);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);*/
                getActivity().finish();
                return true;
            }
            return super.onOptionsItemSelected(item);
        }

        private boolean isWorldMode(PersistableBundle carrierConfig) {
            boolean worldModeOn = false;
            if (carrierConfig != null) {
                worldModeOn = carrierConfig.getBoolean(
                        CarrierConfigManager.KEY_WORLD_MODE_ENABLED_BOOL);
            }
            Log.d(LOG_TAG, "isWorldMode=" + worldModeOn);
            return worldModeOn;
        }

        private void controlGsmOptions(boolean enable) {
            PreferenceScreen prefSet = getPreferenceScreen();
            if (prefSet == null) {
                return;
            }

            updateGsmUmtsOptions(this, prefSet, mSubId);

            PreferenceCategory networkOperatorCategory =
                    (PreferenceCategory) prefSet.findPreference(
                            NetworkOperators.CATEGORY_NETWORK_OPERATORS_KEY);
            Preference carrierSettings = prefSet.findPreference(BUTTON_CARRIER_SETTINGS_KEY);
            if (networkOperatorCategory != null) {
                if (enable) {
                    networkOperatorCategory.setEnabled(true);
                } else {
                    prefSet.removePreference(networkOperatorCategory);
                }
            }
            if (carrierSettings != null) {
                prefSet.removePreference(carrierSettings);
            }
        }

        private void controlCdmaOptions(boolean enable) {
            PreferenceScreen prefSet = getPreferenceScreen();
            if (prefSet == null) {
                return;
            }
            updateCdmaOptions(this, prefSet, mSubId);
            CdmaSystemSelectListPreference systemSelect =
                    (CdmaSystemSelectListPreference)prefSet.findPreference
                            (BUTTON_CDMA_SYSTEM_SELECT_KEY);
            systemSelect.setSubscriptionId(mSubId);
            if (systemSelect != null) {
                systemSelect.setEnabled(enable);
            }
        }

        private boolean isSupportTdscdma(PersistableBundle carrierConfig) {
            if (carrierConfig == null) {
                return false;
            }

            if (carrierConfig.getBoolean(CarrierConfigManager.KEY_SUPPORT_TDSCDMA_BOOL)) {
                return true;
            }

            final ServiceState serviceState = mTelephonyManager.getServiceState();
            if (serviceState == null) {
                return false;
            }

            final String operatorNumeric = serviceState.getOperatorNumeric();
            final String[] numericArray = carrierConfig.getStringArray(
                    CarrierConfigManager.KEY_SUPPORT_TDSCDMA_ROAMING_NETWORKS_STRING_ARRAY);
            if (numericArray == null || operatorNumeric == null) {
                return false;
            }
            for (String numeric : numericArray) {
                if (operatorNumeric.equals(numeric)) {
                    return true;
                }
            }
            return false;
        }

        private void updateGsmUmtsOptions(PreferenceFragment prefFragment,
                PreferenceScreen prefScreen, final int subId) {
            // We don't want to re-create GsmUmtsOptions if already exists. Otherwise, the
            // preferences inside it will also be re-created which causes unexpected behavior.
            // For example, the open dialog gets dismissed or detached after pause / resume.
            if (mGsmUmtsOptions == null) {
                mGsmUmtsOptions = new GsmUmtsOptions(prefFragment, prefScreen, subId);
            } else {
                mGsmUmtsOptions.update(subId);
            }
        }

        private void updateCdmaOptions(PreferenceFragment prefFragment, PreferenceScreen prefScreen,
                int subId) {
            // We don't want to re-create CdmaOptions if already exists. Otherwise, the preferences
            // inside it will also be re-created which causes unexpected behavior. For example,
            // the open dialog gets dismissed or detached after pause / resume.
            if (mCdmaOptions == null) {
                mCdmaOptions = new CdmaOptions(prefFragment, prefScreen, subId);
            } else {
                mCdmaOptions.updateSubscriptionId(subId);
            }
        }

        private boolean mListened = false;
        private GlobalSettingsChangeListener mMobileDataListener;
        private GlobalSettingsChangeListener mDataRoamingListener;
        private AllowedNetworkTypesListener mAllowedNetworkTypesListener;
        private IntentFilter mIntentFilter;

        private void initListener() {
            Context context = getContext();

            String mobileDataField = Settings.Global.MOBILE_DATA;
            String dataRoamingField = Settings.Global.DATA_ROAMING;

            if (mTelephonyManager.getActiveModemCount() > 1) {
                mobileDataField = Settings.Global.MOBILE_DATA + mSubId;
                dataRoamingField = Settings.Global.DATA_ROAMING + mSubId;
            }

            mMobileDataListener = new GlobalSettingsChangeListener(
                    context, mobileDataField) {
                public void onChanged(String field) {
                    final Activity activity = getActivity();
                    if (activity == null || activity.isFinishing()
                            || activity.isDestroyed()) {
                        return;
                    }

                    final PreferenceScreen prefScrn = getPreferenceScreen();
                    if (prefScrn == null) {
                        return;
                    }

                    if (mMobileDataPref != null) {
                        mMobileDataPref.updateChecked();
                    }
                    if (mButtonDataRoam != null) {
                        updateDataRoamingState();
                    }
                    if (mBillingCyclePref != null) {
                        mBillingCyclePref.updateState();
                        mBillingCyclePref.setEnabled(hasActiveSubscriptions()
                                && mBillingCyclePref.isEnabled());
                    }
                    if (mMmsMessagePref != null) {
                        updateMmsMessageState();
                    }
                }
            };
            mDataRoamingListener = new GlobalSettingsChangeListener(
                    context, mobileDataField) {
                public void onChanged(String field) {
                    final Activity activity = getActivity();
                    if (activity == null || activity.isFinishing()
                            || activity.isDestroyed()) {
                        return;
                    }

                    if (mButtonDataRoam!= null) {
                        mButtonDataRoam.setChecked(
                                mTelephonyManager.isDataRoamingEnabled());
                    }
                }
            };
            mAllowedNetworkTypesListener = new AllowedNetworkTypesListener(
                    context.getMainExecutor());
            mAllowedNetworkTypesListener.setAllowedNetworkTypesListener(
                    () -> handleAllowedNetworkTypesChange());

            mIntentFilter = new IntentFilter(Intent.ACTION_AIRPLANE_MODE_CHANGED);
            mIntentFilter.addAction(TelephonyManager.ACTION_PHONE_STATE_CHANGED);
            mIntentFilter.addAction(TelephonyIntents.ACTION_RADIO_TECHNOLOGY_CHANGED);
            mIntentFilter.addAction(TelephonyIntents.ACTION_SIM_SLOT_LOCK_POLICY_INFORMATION);
            mIntentFilter.addAction(TelephonyManager.ACTION_SIM_APPLICATION_STATE_CHANGED);
            mIntentFilter.addAction(TelephonyIntents.ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED);
            mIntentFilter.addAction(TelephonyIntents.ACTION_SUBINFO_RECORD_UPDATED);
            mIntentFilter.addAction(ImsManager.ACTION_IMS_SERVICE_UP);
            mIntentFilter.addAction(TelephonyManager.ACTION_MULTI_SIM_CONFIG_CHANGED);
            mIntentFilter.addAction(CarrierExpressManager.ACTION_OPERATOR_CONFIG_CHANGED);

            ExtensionManager.getMobileNetworkSettingsExt()
                    .customizeMobileNetworkIntentFilter(mIntentFilter);
        }

        private void registerListener() {
            if (mListened) {
                return;
            }

            final Context context = getContext();

            mMobileDataListener.register();
            mDataRoamingListener.register();
            mAllowedNetworkTypesListener.register(context, mSubId);

            try {
               getActivity().registerReceiver(mPhoneChangeReceiver, mIntentFilter);
            } catch (Exception e) {
                Log.e(LOG_TAG, "Receiver already registred");
            }

            mSubscriptionManager.addOnSubscriptionsChangedListener(mOnSubscriptionsChangeListener);

            context.getContentResolver().registerContentObserver(ENFORCE_MANAGED_URI, false,
                    mDpcEnforcedContentObserver);

            // Register callback for provisioning changes.
            try {
                if (mImsMgr != null) {
                    mImsMgr.getConfigInterface().addConfigCallback(mProvisioningCallback);
                    mImsMgr.addRegistrationListener(ImsServiceClass.MMTEL,
                            mImsConnectionStateListener);
                }
            } catch (ImsException e) {
                Log.w(LOG_TAG, "onResume: Unable to register callback for provisioning changes.");
            }

            mListened = true;
        }

        private void unregisterListener() {
            if (!mListened) {
                return;
            }

            mMobileDataListener.unregister();
            mDataRoamingListener.unregister();
            mAllowedNetworkTypesListener.unregister(getContext(), mSubId);

            try {
               getActivity().unregisterReceiver(mPhoneChangeReceiver);
            } catch (Exception e) {
                Log.e(LOG_TAG, "Receiver Already unregistred");
            }
            getActivity().getContentResolver().unregisterContentObserver(
                    mDpcEnforcedContentObserver);

            if (mSubscriptionManager != null) {
                mSubscriptionManager.removeOnSubscriptionsChangedListener(
                        mOnSubscriptionsChangeListener);
            }
            if (mTelephonyManager != null) {
                mTelephonyManager.listen(
                        mPhoneStateListener, PhoneStateListener.LISTEN_NONE);
            }

            // Remove callback for provisioning changes.
            try {
                if (mImsMgr != null) {
                    mImsMgr.getConfigInterface().removeConfigCallback(
                            mProvisioningCallback.getBinder());
                    mImsMgr.removeRegistrationListener(mImsConnectionStateListener);
                }
            } catch (ImsException e) {
                Log.w(LOG_TAG, "Unable to remove callback for provisioning changes");
            }

            mListened = false;
        }

        private void handleAllowedNetworkTypesChange() {
            final Activity activity = getActivity();
            if (activity == null || activity.isFinishing()
                    || activity.isDestroyed()) {
                return;
            }

            final PreferenceScreen prefScrn = getPreferenceScreen();
            if (prefScrn == null) {
                return;
            }

            updatePreferredNetworkUIFromDb(false);
            if (mButton4glte != null) {
                updateEnhanced4gLteState();
            }
        }

        private int getListenedPhoneState() {
            return PhoneStateListener.LISTEN_RADIO_POWER_STATE_CHANGED
                    | PhoneStateListener.LISTEN_SERVICE_STATE;
        }

        private void dismissDialog(ListPreference preference) {
            Dialog dialog = null;
            if (preference != null) {
                dialog = preference.getDialog();
                if (dialog != null && dialog.isShowing()) {
                    dialog.dismiss();
                }
            }
        }

        private void dismissDialog(Dialog dialog) {
            if (dialog != null && dialog.isShowing()) {
                dialog.dismiss();
            }
        }

        private void dismissAllDialog() {
            if (mRoamingDialogFragment != null) {
                log("dismissAllDialog, dismiss roaming dialog");
                mRoamingDialogFragment.dismissAllowingStateLoss();
                mRoamingDialogFragment = null;
            }
            dismissDialog(mButtonPreferredNetworkMode);
            dismissDialog(mButtonEnabledNetworks);
            dismissDialog(mEnhanced4gLteDialog);
            dismissDialog(mDataDuringCallsDialog);
            dismissDialog(mAttDisable2gDialog);
            dismissDialog(mFemtocellDialog);
            dismissDialog(mTmoDisable2gDialog);
            if (mGsmUmtsOptions != null) {
                mGsmUmtsOptions.dismissDialog();
            }
            if (mCdmaOptions != null) {
                mCdmaOptions.dismissDialog();
            }
        }

        private void finishActivity() {
            dismissAllDialog();

            final Activity activity = getActivity();
            if (activity != null) {
                activity.finish();
            }
        }

        private void updateScreenStatus() {
            final Activity activity = getActivity();
            if (activity == null) {
                log("updateScreenStatus, activity is null");
                return;
            }

            final PreferenceScreen prefScrn = getPreferenceScreen();
            if (prefScrn == null) {
                return;
            }

            final boolean shouldEnable = !mIsInCall && mIsSimOn && mIsRadioOn;
            if (!shouldEnable) {
                log("updateScreenStatus, inCall=" + mIsInCall
                        + ", simOn=" + mIsSimOn
                        + ", radioOn=" + mIsRadioOn);
                dismissAllDialog();
            }

            prefScrn.setEnabled(shouldEnable);
        }

        private void handleRadioTechnologyChanged(Intent intent) {
            final PreferenceScreen prefScrn = getPreferenceScreen();
            if (prefScrn == null) {
                return;
            }

            if (mPhoneId != SubscriptionManager.INVALID_SIM_SLOT_INDEX) {
                int phoneId = intent.getIntExtra(PhoneConstants.PHONE_KEY,
                        SubscriptionManager.INVALID_SIM_SLOT_INDEX);
                if (phoneId != mPhoneId) {
                    log("handleRadioTechnologyChanged, skip for phoneId="
                            + phoneId + " not matched.");
                    return;
                }
                int phoneType = TelephonyManager.getDefault()
                        .getCurrentPhoneTypeForSlot(mPhoneId);
                if (phoneType == mPhoneType) {
                    log("handleRadioTechnologyChanged, skip for phoneType="
                            + phoneType + " not matched.");
                    return;
                }
            } else {
                log("handleRadioTechnologyChanged, skip for invalid phoneId.");
                return;
            }

            final SubscriptionInfo sir = mSubscriptionManager
                    .getActiveSubscriptionInfo(mSubId);
            if (sir == null) {
                log("handleRadioTechnologyChanged, skip for inactive subId=" + mSubId);
                return;
            }

            dismissAllDialog();
            mGsmUmtsOptions = null;
            mCdmaOptions = null;
            initializeSubscriptions();
        }

        private void handleSimApplicationStateChange(Intent intent) {
            List<SubscriptionInfo> curList =
                    mSubscriptionManager.getSelectableSubscriptionInfoList();

            if (SimHotSwapHandler.hasHotSwapHappened(mActiveSubInfos, curList)) {
                finishActivity();
                return;
            }

            mActiveSubInfos = curList;

            if (!mSimOnOffEnabled) {
                return;
            }

            Bundle extra = intent.getExtras();
            if (extra == null) {
                log("handleSimApplicationStateChange, extra=null");
                return;
            }

            int slotId = extra.getInt(PhoneConstants.SLOT_KEY,
                    SubscriptionManager.INVALID_SIM_SLOT_INDEX);
            int subId = extra.getInt(PhoneConstants.SUBSCRIPTION_KEY,
                    SubscriptionManager.INVALID_SUBSCRIPTION_ID);
            boolean isSimOn = (TelephonyUtils.getSimOnOffState(slotId)
                    == TelephonyUtils.SIM_ONOFF_STATE_ON);
            if (SubscriptionManager.isValidSubscriptionId(subId)
                    && (mSubId == subId)
                    && (mIsSimOn != isSimOn)) {
                log("handleSimApplicationStateChange, subId=" + subId
                        + ", preSimOn=" + mIsSimOn + ", curSimOn =" + isSimOn);
                mIsSimOn = isSimOn;
                updateScreenStatus();
            }
        }

        private boolean shouldEnableCellDataPrefForSimLock() {
            if (mPhoneId == SubscriptionManager.INVALID_SIM_SLOT_INDEX) {
                return true;
            }

            boolean enabledForSimLock = true;
            MtkTelephonyManagerEx tmEx = MtkTelephonyManagerEx.getDefault();
            int policy = tmEx.getSimLockPolicy();

            switch (policy) {
                case MtkIccCardConstants.SML_SLOT_LOCK_POLICY_UNKNOWN:
                case MtkIccCardConstants.SML_SLOT_LOCK_POLICY_ONLY_SLOT1:
                case MtkIccCardConstants.SML_SLOT_LOCK_POLICY_ONLY_SLOT2:
                case MtkIccCardConstants.SML_SLOT_LOCK_POLICY_ALL_SLOTS_INDIVIDUAL:
                case MtkIccCardConstants.SML_SLOT_LOCK_POLICY_LK_SLOT1:
                case MtkIccCardConstants.SML_SLOT_LOCK_POLICY_LK_SLOT2:
                case MtkIccCardConstants.SML_SLOT_LOCK_POLICY_LK_SLOTA:
                case MtkIccCardConstants.SML_SLOT_LOCK_POLICY_LK_SLOTA_RESTRICT_INVALID_CS:
                    int simValid = tmEx.getShouldServiceCapability(mPhoneId);
                    if (simValid != MtkIccCardConstants
                            .SML_SLOT_LOCK_POLICY_SERVICE_CAPABILITY_FULL
                            && simValid != MtkIccCardConstants
                                    .SML_SLOT_LOCK_POLICY_SERVICE_CAPABILITY_PS_ONLY) {
                        enabledForSimLock = false;
                    }
                    break;

                default:
                    break;
            }

            if (!enabledForSimLock) {
                log("shouldEnableCellDataPrefForSimLock, policy=" + policy
                        + ", enabled=" + enabledForSimLock);
            }
            return enabledForSimLock;
        }

        private void handleSimLockStateChange() {
            if (mMobileDataPref != null) {
                mMobileDataPref.setEnabled(hasActiveSubscriptions()
                        && shouldEnableCellDataPrefForSimLock());
            }
        }
    }

    private static final class SetPreferredNetworkAsyncTask extends AsyncTask<Void, Void, Boolean> {

        private final TelephonyManager mTelephonyManager;
        private final int mSubId;
        private final int mNetworkType;
        private final Message mCallback;

        SetPreferredNetworkAsyncTask(
                TelephonyManager tm, int subId, int networkType, Message callback) {
            mTelephonyManager = tm;
            mSubId = subId;
            mNetworkType = networkType;
            mCallback = callback;
        }

        @Override
        protected Boolean doInBackground(Void... voids) {
            if (mTelephonyManager.setPreferredNetworkTypeBitmask(
                    MobileNetworkUtils.getRafFromNetworkType(mNetworkType))) {
                Log.e(LOG_TAG, "SetPreferredNetworkAsyncTask.doInBackground"
                        + ", set preferred network type=" + mNetworkType
                        + " success, subId=" + mSubId);
                return new Boolean(true);
            } else {
                Log.e(LOG_TAG, "SetPreferredNetworkAsyncTask.doInBackground"
                        + ", set preferred network type=" + mNetworkType
                        + " failed, subId=" + mSubId);
                return new Boolean(false);
            }
        }

        @Override
        protected void onPostExecute(Boolean isSuccessed) {
            mCallback.obj = isSuccessed.booleanValue();
            mCallback.sendToTarget();
        }
    }

    private static final class Disable2gAsyncTask extends AsyncTask<Void, Void, Integer> {

        private final TelephonyManager mTelephonyManager;
        private final int mPhoneId;
        private final boolean mState;
        private final boolean mIsSet;
        private final Message mCallback;

        Disable2gAsyncTask(
                TelephonyManager tm, int phoneId, boolean state,
                boolean isSet, Message callback) {
            mTelephonyManager = tm;
            mPhoneId = phoneId;
            mState = state;
            mIsSet = isSet;
            mCallback = callback;
        }

        @Override
        protected Integer doInBackground(Void... voids) {
            if (mIsSet) {
                if (MtkTelephonyManagerEx.getDefault().setDisable2G(mPhoneId, mState)) {
                    Log.e(LOG_TAG, "Disable2gAsyncTask.doInBackground, set disable 2g"
                            + " state=" + mState + " success, phoneId=" + mPhoneId);
                    return new Integer(mState
                            ? MobileNetworkFragment.DISABLE_2G_MODE_ENABLED
                            : MobileNetworkFragment.DISABLE_2G_MODE_DISABLED);
                } else {
                    Log.e(LOG_TAG, "Disable2gAsyncTask.doInBackground, set disable 2g"
                            + " state=" + mState + " failed, phoneId=" + mPhoneId);
                    return new Integer(MobileNetworkFragment.DISABLE_2G_MODE_INVALID);
                }
            } else {
                int mode = MtkTelephonyManagerEx.getDefault().getDisable2G(mPhoneId);
                if (mode >= 0) {
                    Log.e(LOG_TAG, "Disable2gAsyncTask.doInBackground, get disable 2g"
                            + " state=" + mode + " success, phoneId=" + mPhoneId);
                } else {
                    Log.e(LOG_TAG, "Disable2gAsyncTask.doInBackground, get disable 2g"
                            + " state=" + mode + " failed, phoneId=" + mPhoneId);
                }
                return new Integer(mode);
            }
        }

        @Override
        protected void onPostExecute(Integer result) {
            mCallback.obj = result.intValue();
            mCallback.sendToTarget();
        }
    }

    private static final class FemtocellGetAsyncTask extends AsyncTask<Void, Void, List<FemtoCellInfo>> {

        private final TelephonyManager mTelephonyManager;
        private final int mPhoneId;
        private final boolean mIsStart;
        private final Message mCallback;

        FemtocellGetAsyncTask(
                TelephonyManager tm, int phoneId, boolean isStart, Message callback) {
            mTelephonyManager = tm;
            mPhoneId = phoneId;
            mIsStart = isStart;
            mCallback = callback;
        }

        @Override
        protected List<FemtoCellInfo> doInBackground(Void... voids) {
            if (mIsStart) {
                List<FemtoCellInfo> femtocellList = MtkTelephonyManagerEx.getDefault()
                        .getFemtoCellList(mPhoneId);
                Log.e(LOG_TAG, "FemtocellGetAsyncTask.doInBackground, phoneId="
                        + mPhoneId + ", femtocellList="
                        + (femtocellList == null ? "null" : femtocellList));
                return femtocellList;
            } else {
                boolean result = MtkTelephonyManagerEx.getDefault().abortFemtoCellList(mPhoneId);
                Log.e(LOG_TAG, "FemtocellGetAsyncTask.doInBackground, phoneId="
                        + mPhoneId + ", result=" + result);
                return null;
            }
        }

        @Override
        protected void onPostExecute(List<FemtoCellInfo> result) {
            if (mCallback != null) {
                mCallback.obj = result;
                mCallback.sendToTarget();
            }
        }
    }

    private static final class FemtocellSelectAsyncTask extends AsyncTask<Void, Void, Boolean> {

        private final TelephonyManager mTelephonyManager;
        private final int mPhoneId;
        private final FemtoCellInfo mInfo;
        private final Message mCallback;

        FemtocellSelectAsyncTask(
                TelephonyManager tm, int phoneId, FemtoCellInfo info, Message callback) {
            mTelephonyManager = tm;
            mPhoneId = phoneId;
            mInfo = info;
            mCallback = callback;
        }

        @Override
        protected Boolean doInBackground(Void... voids) {
            if (MtkTelephonyManagerEx.getDefault().selectFemtoCell(mPhoneId, mInfo)) {
                Log.e(LOG_TAG, "FemtocellSelectAsyncTask.doInBackground"
                        + ", select femtocell success"
                        + ", phoneId=" + mPhoneId + ", info=" + mInfo);
                return new Boolean(true);
            } else {
                Log.e(LOG_TAG, "FemtocellSelectAsyncTask.doInBackground"
                        + ", select femtocell failed"
                        + ", phoneId=" + mPhoneId + ", info=" + mInfo);
                return new Boolean(false);
            }
        }

        @Override
        protected void onPostExecute(Boolean result) {
            mCallback.obj = result.booleanValue();
            mCallback.sendToTarget();
        }
    }

    private static final class FemtocellModeAsyncTask extends AsyncTask<Void, Void, Integer> {

        private final TelephonyManager mTelephonyManager;
        private final int mPhoneId;
        private final int mMode;
        private final boolean mIsSet;
        private final Message mCallback;

        FemtocellModeAsyncTask(
                TelephonyManager tm, int phoneId, int mode,
                boolean isSet, Message callback) {
            mTelephonyManager = tm;
            mPhoneId = phoneId;
            mMode = mode;
            mIsSet = isSet;
            mCallback = callback;
        }

        @Override
        protected Integer doInBackground(Void... voids) {
            if (mIsSet) {
                if (MtkTelephonyManagerEx.getDefault()
                        .setFemtoCellSystemSelectionMode(mPhoneId, mMode)) {
                    Log.e(LOG_TAG, "FemtocellModeAsyncTask.doInBackground"
                            + ", set femtocell mode=" + mMode
                            + " success, phoneId=" + mPhoneId);
                    return new Integer(mMode);
                } else {
                    Log.e(LOG_TAG, "FemtocellModeAsyncTask.doInBackground"
                            + ", set femtocell mode=" + mMode
                            + " failed, phoneId=" + mPhoneId);
                    return new Integer(MobileNetworkFragment.FEMTOCELL_MODE_INVALID);
                }
            } else {
                int mode = MtkTelephonyManagerEx.getDefault()
                        .queryFemtoCellSystemSelectionMode(mPhoneId);
                if (mode >= 0) {
                    Log.e(LOG_TAG, "FemtocellModeAsyncTask.doInBackground"
                            + ", get femtocell mode=" + mode
                            + " success, phoneId=" + mPhoneId);
                } else {
                    Log.e(LOG_TAG, "FemtocellModeAsyncTask.doInBackground"
                            + ", get femtocell mode=" + mode
                            + " failed, phoneId=" + mPhoneId);
                }
                return new Integer(mode);
            }
        }

        @Override
        protected void onPostExecute(Integer result) {
            mCallback.obj = result.intValue();
            mCallback.sendToTarget();
        }
    }
}
