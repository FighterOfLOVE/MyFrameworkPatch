/*
 * Based on NtpAPP (com.aoro.ntpapp.NtpTimeUtils) / AOSP SntpClient.
 */
package com.android.settings.datetime;

import android.os.SystemClock;
import android.text.TextUtils;
import android.util.Log;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;

/** Minimal SNTP client used to query an NTP server. */
public class NtpTimeUtils {
    private static final int NTP_PACKET_SIZE = 48;
    private static final int NTP_PORT = 123;
    private static final long NTP_TIMESTAMP_OFFSET = 2208988800L;
    private static final String TAG = "NtpTimeUtils";

    private static final int OFFSET_ORIGINATE = 24;
    private static final int OFFSET_RECEIVE = 32;
    private static final int OFFSET_TRANSMIT = 40;

    private NtpTimeUtils() {
    }

    public static NtpResult requestNtpTime(String server, int timeoutMs) throws Exception {
        final String host = normalizeHost(server);
        if (TextUtils.isEmpty(host)) {
            throw new IllegalArgumentException("empty ntp server");
        }

        DatagramSocket socket = null;
        try {
            socket = new DatagramSocket();
            socket.setSoTimeout(timeoutMs);
            final InetAddress address = InetAddress.getByName(host);
            final byte[] buffer = new byte[NTP_PACKET_SIZE];
            final DatagramPacket request =
                    new DatagramPacket(buffer, buffer.length, address, NTP_PORT);

            // LI = 0, VN = 3, Mode = 3 (client)
            buffer[0] = 0x1B;

            final long requestTime = System.currentTimeMillis();
            final long requestTicks = SystemClock.elapsedRealtime();
            writeTimestamp(buffer, OFFSET_TRANSMIT, requestTime);

            socket.send(request);

            final DatagramPacket response = new DatagramPacket(buffer, buffer.length);
            socket.receive(response);

            final long responseTicks = SystemClock.elapsedRealtime();
            final long responseTime = requestTime + (responseTicks - requestTicks);

            final long originateTime = readTimestamp(buffer, OFFSET_ORIGINATE);
            final long receiveTime = readTimestamp(buffer, OFFSET_RECEIVE);
            final long transmitTime = readTimestamp(buffer, OFFSET_TRANSMIT);

            final long roundTripDelay =
                    (responseTicks - requestTicks) - (transmitTime - receiveTime);
            final long clockOffset =
                    ((receiveTime - originateTime) + (transmitTime - responseTime)) / 2;
            final long ntpTime = responseTime + clockOffset;

            Log.d(TAG, "NTP ok host=" + host
                    + " roundTrip=" + roundTripDelay
                    + " offset=" + clockOffset);
            return new NtpResult(ntpTime, responseTicks, roundTripDelay, clockOffset);
        } finally {
            if (socket != null) {
                socket.close();
            }
        }
    }

    /** Accepts plain host/IP or ntp://host[:port] from Settings.Global.NTP_SERVER. */
    static String normalizeHost(String server) {
        if (server == null) {
            return null;
        }
        String s = server.trim();
        if (s.regionMatches(true, 0, "ntp://", 0, 6)) {
            s = s.substring(6);
        }
        final int slash = s.indexOf('/');
        if (slash >= 0) {
            s = s.substring(0, slash);
        }
        // Datagram uses fixed NTP_PORT; drop optional :port for InetAddress.
        final int colon = s.indexOf(':');
        if (colon >= 0) {
            s = s.substring(0, colon);
        }
        return s;
    }

    private static long readTimestamp(byte[] buffer, int offset) {
        return ((read32(buffer, offset) - NTP_TIMESTAMP_OFFSET) * 1000)
                + ((read32(buffer, offset + 4) * 1000) / 4294967296L);
    }

    private static long read32(byte[] buffer, int offset) {
        return ((((long) buffer[offset]) & 255) << 24)
                | ((((long) buffer[offset + 1]) & 255) << 16)
                | ((((long) buffer[offset + 2]) & 255) << 8)
                | (((long) buffer[offset + 3]) & 255);
    }

    private static void writeTimestamp(byte[] buffer, int offset, long time) {
        long seconds = (time / 1000) + NTP_TIMESTAMP_OFFSET;
        long fraction = ((time % 1000) * 4294967296L) / 1000;
        buffer[offset] = (byte) (seconds >> 24);
        buffer[offset + 1] = (byte) (seconds >> 16);
        buffer[offset + 2] = (byte) (seconds >> 8);
        buffer[offset + 3] = (byte) seconds;
        buffer[offset + 4] = (byte) (fraction >> 24);
        buffer[offset + 5] = (byte) (fraction >> 16);
        buffer[offset + 6] = (byte) (fraction >> 8);
        // low 8 bits of fraction are randomized in AOSP; keep deterministic here
        buffer[offset + 7] = (byte) (fraction);
    }
}
