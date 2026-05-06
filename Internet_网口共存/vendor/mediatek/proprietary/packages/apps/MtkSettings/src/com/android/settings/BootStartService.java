/** 
 * create by lrenjie
 */

package com.android.settings;

import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.IBinder;
import android.os.SystemProperties;

public class BootStartService extends Service {

    private BroadcastReceiver networkPortCoexistenceReceiver;

    @Override
    public void onCreate() {
        networkPortCoexistenceReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                boolean enable = intent.getBooleanExtra("enable", false);
                SystemProperties.set("persist.sys.etherent_coexistence", enable ? "1" : "0");
            }
        };
        registerReceiver(networkPortCoexistenceReceiver,new IntentFilter("com.android.networkportcoexistence"));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        unregisterReceiver(networkPortCoexistenceReceiver);
    }
}