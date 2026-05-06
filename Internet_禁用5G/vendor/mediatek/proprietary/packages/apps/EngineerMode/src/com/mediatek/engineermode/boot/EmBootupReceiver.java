package com.mediatek.engineermode.boot;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.telephony.TelephonyManager;

import com.mediatek.engineermode.Elog;
import com.mediatek.engineermode.R;
import com.mediatek.engineermode.bluetooth.BtTestTool;
import com.mediatek.engineermode.bluetooth.BtWatchService;
import com.mediatek.engineermode.bypass.BypassService;
import com.mediatek.engineermode.bypass.BypassSettings;
import com.mediatek.engineermode.wifi.MtkCTIATestDialog;
import com.mediatek.engineermode.wifi.WifiWatchService;

import com.android.internal.telephony.PhoneConstants;
import com.mediatek.engineermode.EmUtils;;

/**
 * The broadcast receiver of device boot complete.
 */
public class EmBootupReceiver extends BroadcastReceiver {

    private static final String TAG = "BootupReceiver";
    private static final String MODEM_FILTER_SHAREPRE = "telephony_modem_filter_settings";


    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            onBootupCompleted(context, intent);
        }
    }

    private void onBootupCompleted(Context context, Intent intent) {
        Elog.d(TAG, "Start onBootupCompleted");

        //MD EM filter
        writeSharedPreference(context, false);

        //ShortVolteInterrupt EM disabled
        writeShortVolteInterruptPreference(context);

        //Dsda EM disabled
        writeDsdaFloatingWindowPreference(context);

        //ULPacketConfig EM disabled
        writeULPacketConfigPreference(context);

        tryInvokeBypassService(context);

        if (MtkCTIATestDialog.isWifiCtiaEnabled(context)) {
            WifiWatchService.enableService(context, true);
        }

        if (BtTestTool.getAlwaysVisible(context)) {
            BtTestTool.setAlwaysVisible(true);
            BtWatchService.enableService(context, true);
        }
        Elog.d(TAG, "End onBootupCompleted");

        //add by lrj begin
        EmUtils.invokeOemRilRequestStringsEm(PhoneConstants.SIM_ID_1, new String[]{"AT+E5GOPT=1", ""}, null);
        EmUtils.invokeOemRilRequestStringsEm(PhoneConstants.SIM_ID_2, new String[]{"AT+E5GOPT=1", ""}, null);
        //add by lrj end
    }

    private void tryInvokeBypassService(Context context) {
        SharedPreferences settings = context
            .getSharedPreferences(BypassSettings.PREF_SERV_ENABLE, 0);
        boolean prefServEnable = settings.getBoolean(BypassSettings.PREF_SERV_ENABLE, false);
        if (prefServEnable) {
            BypassService.enableService(context, true);
            Elog.w(TAG, "ready to start BypassService");
        }
    }

    private void writeSharedPreference(Context context, boolean flag) {
        final SharedPreferences modemFilterSh = context.getSharedPreferences(
                         MODEM_FILTER_SHAREPRE, android.content.Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = modemFilterSh.edit();
        editor.putBoolean(context.getString(R.string.enable_md_filter_sim1), flag);
        editor.putBoolean(context.getString(R.string.enable_md_filter_sim2), flag);
        editor.commit();
    }

    private void writeShortVolteInterruptPreference(Context context) {
        Elog.d(TAG, "writeShortVolteInterruptPreference false");
        //NRGwsdConfigure
        SharedPreferences mPref = context.getSharedPreferences("GwsdConfigure",
                Context.MODE_PRIVATE);
        SharedPreferences.Editor mPrefEditor = mPref.edit();
        mPrefEditor.putBoolean("gwsd_dual_capability", false);
        mPrefEditor.commit();
        //LteGwsdConfigure
        SharedPreferences mPref2 = context.getSharedPreferences("LteGwsdConfigure",
                Context.MODE_PRIVATE);
        SharedPreferences.Editor mPrefEditor2 = mPref2.edit();
        mPrefEditor2.putBoolean("gwsd_dual_capability", false);
        mPrefEditor2.commit();
    }

    private void writeDsdaFloatingWindowPreference(Context context) {
        Elog.d(TAG, "writeDsdaFloatingWindowPreference false");
        SharedPreferences mPref = context.getSharedPreferences("DsdaMonitor",
                Context.MODE_PRIVATE);
        SharedPreferences.Editor mPrefEditor = mPref.edit();
        mPrefEditor.putBoolean("Dsda_floating", false);
        mPrefEditor.commit();
    }

    private void writeULPacketConfigPreference(Context context) {
        Elog.d(TAG, "writeULPacketConfigPreference false");
        SharedPreferences packetConfigSh = context.getSharedPreferences("ul_packet_config",
                android.content.Context.MODE_PRIVATE);
        SharedPreferences.Editor mPrefEditor = packetConfigSh.edit();
        for (int i = 0; i < TelephonyManager.getDefault().getSimCount(); i++) {
            mPrefEditor.putInt("ui_packet_status" + i, 0);
            mPrefEditor.putInt("all_packet_status" + i, 0);
            mPrefEditor.putInt("partial_packet_status" + i, 0);
        }
        mPrefEditor.commit();
    }

}
