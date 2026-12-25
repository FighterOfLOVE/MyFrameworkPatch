/*
 * Based on NtpAPP (com.aoro.ntpapp.NtpResult).
 */
package com.android.settings.datetime;

import android.os.SystemClock;

/** Result of an NTP query, with helpers to compute current NTP-based time. */
public class NtpResult {
    public final long clockOffsetMillis;
    public final long elapsedRealtimeMillis;
    public final long ntpTimeMillis;
    public final long roundTripDelayMillis;

    public NtpResult(long ntpTimeMillis, long elapsedRealtimeMillis,
            long roundTripDelayMillis, long clockOffsetMillis) {
        this.ntpTimeMillis = ntpTimeMillis;
        this.elapsedRealtimeMillis = elapsedRealtimeMillis;
        this.roundTripDelayMillis = roundTripDelayMillis;
        this.clockOffsetMillis = clockOffsetMillis;
    }

    public long currentTimeMillis() {
        return (this.ntpTimeMillis + SystemClock.elapsedRealtime()) - this.elapsedRealtimeMillis;
    }
}
