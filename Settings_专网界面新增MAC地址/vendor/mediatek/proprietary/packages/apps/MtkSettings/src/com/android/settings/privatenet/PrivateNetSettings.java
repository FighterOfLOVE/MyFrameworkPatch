package com.android.settings.privatenet;

import android.app.ActivityManager;
import android.app.ProgressDialog;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;

import androidx.preference.Preference;
import androidx.preference.SwitchPreference;

import com.android.internal.logging.nano.MetricsProto;
import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;

public class PrivateNetSettings extends SettingsPreferenceFragment {
    private static final String TAG = PrivateNetSettings.class.getSimpleName();
    private Context mContext;

    private SwitchPreference mPowerSwitchPref,mPowerSwitchPrefe;

    private SwitchPreference mLogSwitchPref;

    private Preference mImsiPref;

    private Preference mIPAddressPref;

    private Preference mMacAddressPref;//add by lrj for private net MAC address

    private Preference mSignalPref, mHwVersionPref;

    private static final String POWER_SWITCH_KEY = "net_power_switch";
    private static final String LOG_SWITCH_KEY = "net_log_switch";
    private static final String IMSI_KEY = "net_imsi";


    private static final String SIGNAL_KEY = "net_signal";
    private static final String HW_VERSION_KEY = "net_hw_version";
    private static final String IP_ADDRESS_KEY = "net_ip_address";
    private static final String MAC_ADDRESS_KEY = "net_mac_address";//add by lrj for private net MAC address

    private static final String YFT_PRIVATE_NET_POWER_ON_KEY = "yft_private_net_power_on";

    private static final String YFT_PRIVATE_NET_MODEM_ACTION_KEY = "yft_private_net_modem_on";

    //yft silence add for private net ui
    private static final String YFT_PRIVATE_NET_MODEM_SIM_IN = "yft_private_net_sim_in";

    private static final String YFT_PRIVATE_NET_MODEM_IMSI = "yft_private_net_sim_imsi";

    private static final String YFT_PRIVATE_NET_SIGNAL_STRENTH = "yft_private_net_signal";
    private static final String YFT_PRIVATE_NET_HW_VERSION = "yft_private_net_hw_version";
    //yft silence add for private net ui end


    ConnectivityManager manager;


    ProgressDialog progressDialog;

    //yft silence add for private net ui
    NetWorkChangeReceiver receiver;
    //yft silence add for private net ui end


    private ContentObserver mContentObserver = new ContentObserver(new Handler()) {
        @Override
        public void onChange(boolean selfChange) {
            boolean isModemWork = Settings.Global.getInt(
                    mContext.getContentResolver(), YFT_PRIVATE_NET_MODEM_ACTION_KEY, 0) == 1;
            //yft silence add for private net ui
            boolean isSimIn = Settings.Global.getInt(
                    mContext.getContentResolver(), YFT_PRIVATE_NET_MODEM_SIM_IN, 0) == 1;
                    
                        boolean isLogSwitch = Settings.Global.getInt(
                            mContext.getContentResolver(),LOG_SWITCH_KEY , 0) == 1;
            if (isModemWork) {
                mPowerSwitchPref.setSummary(R.string.yft_private_net_modem_on);
                mLogSwitchPref.setSummary(R.string.yft_private_net_modem_on);

                mIPAddressPref.setSummary(getIP());
            } else {
                mIPAddressPref.setSummary(R.string.yft_private_net_modem_off);
                mPowerSwitchPref.setSummary(R.string.yft_private_net_modem_off);
                mLogSwitchPref.setSummary(R.string.yft_private_net_modem_off);

            }
            if (isLogSwitch) {
                
                mLogSwitchPref.setSummary(R.string.yft_private_net_log_on);

                
            } else {
                mIPAddressPref.setSummary(R.string.yft_private_net_modem_off);
                mPowerSwitchPref.setSummary(R.string.yft_private_net_modem_off);
                mLogSwitchPref.setSummary(R.string.yft_private_net_log_off);

            }

            if (isSimIn) {

                
              
                mPowerSwitchPref.setSummary(R.string.yft_private_net_modem_on);
                mIPAddressPref.setSummary(getIP());
                mMacAddressPref.setSummary(getMAC());//add by lrj for private net MAC address
                String imsi = Settings.Global.getString(
                        mContext.getContentResolver(), YFT_PRIVATE_NET_MODEM_IMSI);
                if (!TextUtils.isEmpty(imsi)) {
                    mImsiPref.setSummary(imsi);
                }

                int signalStrenth = Settings.Global.getInt(mContext.getContentResolver(),
                        YFT_PRIVATE_NET_SIGNAL_STRENTH, 0);
                //modify by lrenjie begin
                if(signalStrenth == 0)
                    mSignalPref.setSummary(R.string.yft_private_net_modem_off);
                else
                    mSignalPref.setSummary(String.valueOf(signalStrenth - 240) + "dbm");
                //modify by lrenjie end
            } else {
                mImsiPref.setSummary(R.string.yft_private_net_modem_off);
                mSignalPref.setSummary(R.string.yft_private_net_modem_off);
            }


            String hwVersion = Settings.Global.getString(
                    mContext.getContentResolver(), YFT_PRIVATE_NET_HW_VERSION);
            if (!TextUtils.isEmpty(hwVersion)) {
                mHwVersionPref.setSummary(hwVersion);
            }

            //yft silence add for private net ui end
        }
    };


    class NetWorkChangeReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent.getAction().equals(ConnectivityManager.CONNECTIVITY_ACTION)) {
                mIPAddressPref.setSummary(getIP());
            }
        }
    }

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        mContext = getActivity();
        addPreferencesFromResource(R.xml.private_net_settings);

        mPowerSwitchPref = findPreference(POWER_SWITCH_KEY);

        boolean isModulePowerOn = Settings.Global.getInt(
                mContext.getContentResolver(), YFT_PRIVATE_NET_POWER_ON_KEY, 0) == 1;

        boolean isModemWork = Settings.Global.getInt(
                mContext.getContentResolver(), YFT_PRIVATE_NET_MODEM_ACTION_KEY, 0) == 1;

       

       boolean isLogSwitch = Settings.Global.getInt(
                        mContext.getContentResolver(),LOG_SWITCH_KEY , 0) == 1;
        Log.d("silence", "mPowerSwitchPref setChecked  before " + isModulePowerOn + " isModemWork "
                + isModemWork);
                mPowerSwitchPrefe = findPreference(POWER_SWITCH_KEY);
        mPowerSwitchPrefe.setChecked(isModulePowerOn);

        Log.d("silence", "mPowerSwitchPref setChecked  " + isModulePowerOn);
        mPowerSwitchPref.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
            @Override
            public boolean onPreferenceClick(Preference preference) {
                Log.d("silence", "setOnPreferenceClickListener  ");
                return false;
            }
        });
        mPowerSwitchPrefe.setSummary(
                (isModulePowerOn && isModemWork) ? R.string.yft_private_net_modem_on
                        : R.string.yft_private_net_modem_off);
                      
        mPowerSwitchPref.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            @Override
            public boolean onPreferenceChange(Preference preference, Object o) {
                boolean isChecked = (boolean) o;
                Log.d("silence", "onPreferenceChange changed " + isChecked);
//                if (isChecked) {
//                    Log.d("silence", "onPreferenceChange changed want to start" );
//                    YftAtCommandManager.getInstance().start();
//                } else {
//                    Log.d("silence", "onPreferenceChange changed want to stop" );
//                    YftAtCommandManager.getInstance().stop();
//                }
                Settings.Global.putInt(
                        mContext.getContentResolver(), YFT_PRIVATE_NET_POWER_ON_KEY,
                        isChecked ? 1 : 0);

                try {
                    progressDialog.setCancelable(false);
                    progressDialog.setMessage(mContext.getString(R.string.yft_private_net_switch));
                    progressDialog.setIndeterminate(true);
                    progressDialog.show();
                } catch (Exception e) {
                    e.printStackTrace();
                }

                new Handler().postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            if (progressDialog != null && progressDialog.isShowing()) {
                                progressDialog.dismiss();
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }, 5000);


                return true;
            }
        });


        mLogSwitchPref = findPreference(LOG_SWITCH_KEY);


        String logDebug = SystemProperties.get("persist.log.tag.YFT_PRIVATE_NET", "");


        mLogSwitchPref.setChecked(
                !TextUtils.isEmpty(logDebug) && logDebug.equalsIgnoreCase("DEBUG"));
       /*  mLogSwitchPref.setSummary(
                (isModulePowerOn && isLogSwitch) ? R.string.yft_private_net_modem_on
                        : R.string.yft_private_net_modem_off);*/

        mLogSwitchPref.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
            @Override
            public boolean onPreferenceClick(Preference preference) {
                return false;
            }
        });


        mLogSwitchPref.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            @Override
            public boolean onPreferenceChange(Preference preference, Object o) {
                boolean isChecked = (boolean) o;
                if (isChecked) {
                    mLogSwitchPref.setSummary(getString(R.string.yft_private_net_log_on));
                    SystemProperties.set("persist.log.tag.YFT_PRIVATE_NET", "DEBUG");
                } else {
                    mLogSwitchPref.setSummary(getString(R.string.yft_private_net_log_off));
                    SystemProperties.set("persist.log.tag.YFT_PRIVATE_NET", "");
                }

                return true;
            }
        });


        mImsiPref = findPreference(IMSI_KEY);

        //yft silence add for private net ui
        boolean isSimIn = Settings.Global.getInt(
                mContext.getContentResolver(), YFT_PRIVATE_NET_MODEM_SIM_IN, 0) == 1;

        if (isSimIn) {
            String imsi = Settings.Global.getString(
                    mContext.getContentResolver(), YFT_PRIVATE_NET_MODEM_IMSI);
            if (!TextUtils.isEmpty(imsi)) {
                mImsiPref.setSummary(imsi);
            } else {
                mImsiPref.setSummary(R.string.yft_private_net_modem_off);
            }
        } else {
            mImsiPref.setSummary(R.string.yft_private_net_modem_off);
        }
        //yft silence add for private net ui end


        mHwVersionPref = findPreference(HW_VERSION_KEY);

        String hwVersion = Settings.Global.getString(
                mContext.getContentResolver(), YFT_PRIVATE_NET_HW_VERSION);
        if (!TextUtils.isEmpty(hwVersion)) {
            mHwVersionPref.setSummary(hwVersion);
        } else {
            mHwVersionPref.setSummary(R.string.yft_private_net_modem_off);
        }


        mSignalPref = findPreference(SIGNAL_KEY);
        if (isSimIn) {
            int signalStrenth = Settings.Global.getInt(mContext.getContentResolver(),
                    YFT_PRIVATE_NET_SIGNAL_STRENTH, 0);
            //modify by lrenjie begin
            if(signalStrenth == 0)
                mSignalPref.setSummary(R.string.yft_private_net_modem_off);
            else
                mSignalPref.setSummary(String.valueOf(signalStrenth - 240) + "dbm");
            //modify by lrenjie end
        } else {
            mSignalPref.setSummary(R.string.yft_private_net_modem_off);
        }
        //yft silence add for private net ui end


        mIPAddressPref = findPreference(IP_ADDRESS_KEY);
        mIPAddressPref.setSummary(
                (isModulePowerOn && isModemWork) ? R.string.yft_private_net_modem_on
                        : R.string.yft_private_net_modem_off);

        //add by lrj for private net MAC address begin
        mMacAddressPref = findPreference(MAC_ADDRESS_KEY);
        mMacAddressPref.setSummary(
                (isModulePowerOn && isModemWork) ? R.string.yft_private_net_modem_on
                        : R.string.yft_private_net_modem_off);
        //add by lrj for private net MAC address end

        manager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);


        progressDialog = new ProgressDialog(mContext);

        final ContentResolver cr = mContext.getContentResolver();
        if (cr != null) {
            cr.registerContentObserver(
                    Settings.Global.getUriFor(YFT_PRIVATE_NET_MODEM_ACTION_KEY),
                    false, mContentObserver,
                    ActivityManager.getCurrentUser());
            cr.registerContentObserver(
                    Settings.Global.getUriFor(YFT_PRIVATE_NET_MODEM_SIM_IN),
                    false, mContentObserver,
                    ActivityManager.getCurrentUser());

            cr.registerContentObserver(
                    Settings.Global.getUriFor(
                            YFT_PRIVATE_NET_SIGNAL_STRENTH),
                    false, mContentObserver,
                    ActivityManager.getCurrentUser());

            cr.registerContentObserver(
                    Settings.Global.getUriFor(
                            YFT_PRIVATE_NET_HW_VERSION),
                    false, mContentObserver,
                    ActivityManager.getCurrentUser());
        }
        mIPAddressPref.setSummary(getIP());
        mMacAddressPref.setSummary(getMAC());//add by lrj for private net MAC address
        registerBroadcast();
    }


    //yft silence add for private net ui
    private void registerBroadcast() {
        IntentFilter filter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
        receiver = new NetWorkChangeReceiver();
        mContext.registerReceiver(receiver, filter);
    }

    private void unRegisterBroadcast() {
        mContext.unregisterReceiver(receiver);
    }
    //yft silence add for private net ui

    @Override
    public void onDestroy() {
        unRegisterBroadcast();
        if (mContentObserver != null) {
            mContext.getContentResolver().unregisterContentObserver(mContentObserver);
            mContentObserver = null;
        }
        super.onDestroy();
    }


    public String getIP() {
        NetworkInfo info = manager.getActiveNetworkInfo();
        if (info != null && info.isConnected()) {
            if (info.getType() == ConnectivityManager.TYPE_ETHERNET) {
                return getLocalIp();
            }
            //add by lrenjie begin
            else{
                boolean isModulePowerOn = Settings.Global.getInt(mContext.getContentResolver(), YFT_PRIVATE_NET_POWER_ON_KEY, 0) == 1;
                if(isModulePowerOn && "1".equals(SystemProperties.get("persist.sys.etherent_coexistence", "0")))
                    return getLocalIp();
            }
            //add by lrenjie end
        }
        return mContext.getString(R.string.yft_private_net_modem_off);
    }

    //add by lrj for private net MAC address begin
    public String getMAC() {
        try {
            NetworkInterface ni = NetworkInterface.getByName("eth0");
            if (ni != null) {
                byte[] macBytes = ni.getHardwareAddress();
                if (macBytes != null) {
                    return formatMacAddress(macBytes);
                }
            }
        } catch (SocketException e) {
            android.util.Log.e("MACUtil", "Failed to get MAC address", e);
        }
        return mContext.getString(R.string.yft_private_net_modem_off);
    }

    private String formatMacAddress(byte[] mac) {
        StringBuilder sb = new StringBuilder(17);
        for (int i = 0; i < mac.length; i++) {
            if (i > 0) sb.append(':');
            sb.append(String.format("%02X", mac[i] & 0xFF));
        }
        return sb.toString();
    }
    //add by lrj for private net MAC address begin

    private String getLocalIp() {
        //modify by lrenjie begin
        String ethernetIp = null;
        try {
            for (Enumeration<NetworkInterface> en = NetworkInterface
                    .getNetworkInterfaces(); en.hasMoreElements(); ) {
                NetworkInterface intf = en.nextElement();
                String interfaceName = intf.getName();
                boolean isEthernet = interfaceName.startsWith("eth") || interfaceName.startsWith("ethernet");
                for (Enumeration<InetAddress> enumIpAddr = intf
                        .getInetAddresses(); enumIpAddr.hasMoreElements(); ) {
                    InetAddress inetAddress = enumIpAddr.nextElement();
                    if (!inetAddress.isLoopbackAddress()
                            && inetAddress instanceof Inet4Address) {
                        String ip = inetAddress.getHostAddress();
                        if (isEthernet) {
                            return ip;
                        }
                    }
                }
            }
        } catch (SocketException ex) {

        }
        //modify by lrenjie end
        return mContext.getString(R.string.yft_private_net_modem_off);
    }

    @Override
    public int getMetricsCategory() {
        return MetricsProto.MetricsEvent.ACCESSIBILITY;
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
    }

    @Override
    public void onResume() {
        super.onResume();
    }


    public void refreshPreference() {
    }


    @Override
    public boolean onPreferenceTreeClick(Preference pref) {
        String key = pref.getKey();
        Log.d("silence", "key " + key);
        return true;
    }

}
