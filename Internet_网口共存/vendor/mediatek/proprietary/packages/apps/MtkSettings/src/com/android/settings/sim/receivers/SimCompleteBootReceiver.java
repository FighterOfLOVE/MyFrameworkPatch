/*
 * Copyright (C) 2020 The Android Open Source Project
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

package com.android.settings.sim.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.android.settings.sim.SimActivationNotifier;
import com.android.settings.sim.SimNotificationService;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.File;
import java.io.FileInputStream;
import android.provider.Settings;
import android.os.SystemProperties;

import android.provider.Settings;
import android.content.ContentResolver;


/** This class manage all SIM operations after device boot up. */
public class SimCompleteBootReceiver extends BroadcastReceiver {
    private static final String TAG = "SimCompleteBootReceiver";
    private static final String bq28z610_path = "/sys/devices/platform/i2c1/i2c-1/1-0055/check_status_handler";
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            Log.e(TAG, "Invalid broadcast received.");
            return;
        }
        context.startService(new Intent(context, com.android.settings.BootStartService.class));//add by lrenjie
        if (SimActivationNotifier.getShowSimSettingsNotification(context)) {
            SimNotificationService.scheduleSimNotification(
                    context, SimActivationNotifier.NotificationType.NETWORK_CONFIG);
        }
        setGpioStatus(Settings.Global.getInt(context.getContentResolver(), "yft_private_net_power_on", 0)==1);
 Log.e("SimCompleteBootReceiver", "rtk_power" + Settings.Secure.getInt(context.getContentResolver(), "rtk_power", 0));
 if (Settings.Secure.getInt(context.getContentResolver(), "rtk_power", 0) == 1) {
            Log.e("SimCompleteBootReceiver", "rtk_power on");
            writeFile("/sys/devices/platform/beidou/beidou_poweron", "1");
        }
        initRtkConfig();

        if (Settings.Global.getInt(context.getContentResolver(), "yft_private_net_power_on", 0) == 1) {
            Log.e("SimCompleteBootReceiver", "ZhuangWang_power on");
            writeFile("/sys/devices/platform/extcon_usb/usbhub_mode_switch", "on");
            
        }
       
        writeFile(bq28z610_path,"1");

    }
    
    public boolean setGpioStatus(boolean status){
        String deviceDescriptorPath = "/sys/devices/platform/extcon_usb/huben";
        String dataToWrite = "0";
        try {
            FileOutputStream outputStream = new FileOutputStream(new File(deviceDescriptorPath));
            
            if(status){
               dataToWrite = "1";
            }else{
               dataToWrite = "0";
            }
            outputStream.write(dataToWrite.getBytes());
            outputStream.close();
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    return true;               
   }
   private void writeFile(String path, String content) {
        FileWriter fileWriter = null;
        try {
            fileWriter = new FileWriter(path);
            if (fileWriter != null) {
                fileWriter.write(content);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (fileWriter != null)
                try {
                    fileWriter.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
        }
    }
    
    public void initRtkConfig(){
        SystemProperties.set("persist.vendor.qxwz.serial_device","/dev/ttyS1");
        SystemProperties.set("persist.vendor.qxwz.serial_baudrate","115200");
        SystemProperties.set("persist.vendor.qxwz.rtk_status","enable");
        SystemProperties.set("persist.vendor.qxwz.rtcm_mode","ntrip");
        SystemProperties.set("persist.vendor.qxwz.auth_mode","ntrip");
        SystemProperties.set("persist.vendor.qxwz.log_status","enable");
    }
}
