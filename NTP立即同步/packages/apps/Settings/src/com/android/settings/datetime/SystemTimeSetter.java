/*
 * Based on NtpAPP (com.aoro.ntpapp.SystemTimeSetter).
 */
package com.android.settings.datetime;

import android.os.SystemClock;
import android.util.Log;

import java.util.Date;

/** Queries NTP and applies the result to the system clock. */
public class SystemTimeSetter {
    private static final String TAG = "SystemTimeSetter";
    private static final int NTP_TIMEOUT_MS = 5000;

    private SystemTimeSetter() {
    }

    public static boolean syncTimeByNtp(String server) {
        try {
            NtpResult result = NtpTimeUtils.requestNtpTime(server, NTP_TIMEOUT_MS);
            long timeMillis = result.currentTimeMillis();
            Log.d(TAG, "准备设置系统时间: " + timeMillis);
            Log.d(TAG, "准备设置系统时间: " + new Date(timeMillis));
            Log.d(TAG, "NTP roundTripDelay: " + result.roundTripDelayMillis);
            Log.d(TAG, "NTP clockOffset: " + result.clockOffsetMillis);
            boolean ok = SystemClock.setCurrentTimeMillis(timeMillis);
            Log.d(TAG, "设置系统时间结果: " + ok);
            Log.d(TAG, "设置后系统时间: " + new Date(System.currentTimeMillis()));
            return ok;
        } catch (Exception e) {
            Log.e(TAG, "NTP 同步系统时间失败", e);
            return false;
        }
    }
}
