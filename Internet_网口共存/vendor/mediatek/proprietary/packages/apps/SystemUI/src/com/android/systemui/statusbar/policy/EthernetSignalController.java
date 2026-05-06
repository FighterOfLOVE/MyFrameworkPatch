/*
 * Copyright (C) 2015 The Android Open Source Project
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
package com.android.systemui.statusbar.policy;

import android.content.Context;
import android.database.ContentObserver;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.Log;

import com.android.settingslib.AccessibilityContentDescriptions;
import com.android.mtksettingslib.mobile.SignalIcon.IconGroup;
import com.android.mtksettingslib.mobile.SignalIcon.State;
import com.android.systemui.statusbar.policy.NetworkController.IconState;
import com.android.systemui.statusbar.policy.NetworkController.SignalCallback;

import java.util.BitSet;
import com.android.systemui.R;

public class EthernetSignalController extends
        SignalController<State, IconGroup> {


    //yft silence add for private net
    private static final String TAG = EthernetSignalController.class.getSimpleName();


    private static final String YFT_PRIVATE_NET_SIGNAL_STRENTH = "yft_private_net_signal";


    private static final String YFT_PRIVATE_NET_MODEM_SIM_IN = "yft_private_net_sim_in";

    private int mYftSignalStrenth = 0;

    private boolean isSimCardIn = false;

    private final boolean isPrivateNet;

    //yft silence add for private net end

    //yft silence add for private net
    private ContentObserver mSettingsObserver = new ContentObserver(new Handler()) {
        @Override
        public void onChange(boolean selfChange) {
            mYftSignalStrenth = Settings.Global.getInt(mContext.getContentResolver(),
                    YFT_PRIVATE_NET_SIGNAL_STRENTH, 0);
            isSimCardIn = Settings.Global.getInt(
                    mContext.getContentResolver(), YFT_PRIVATE_NET_MODEM_SIM_IN, 0) == 1;
            Log.d(TAG, "data changed " + selfChange + " mYftSignalStrenth " + mYftSignalStrenth
                    + " isSimCardIn " + isSimCardIn);
            notifyListeners();
        }

    };
    //yft silence add for private net

    public EthernetSignalController(Context context,
            CallbackHandler callbackHandler, NetworkControllerImpl networkController) {
        super("EthernetSignalController", context, NetworkCapabilities.TRANSPORT_ETHERNET,
                callbackHandler, networkController);
        mCurrentState.iconGroup = mLastState.iconGroup = new IconGroup(
                "Ethernet Icons",
                EthernetIcons.ETHERNET_ICONS,
                null,
                AccessibilityContentDescriptions.ETHERNET_CONNECTION_VALUES,
                0, 0, 0, 0,
                AccessibilityContentDescriptions.ETHERNET_CONNECTION_VALUES[0]);

        //yft silence add for private net ui
        isPrivateNet = SystemProperties.getBoolean("ro.yft_atcommand_support", false);
        if (isPrivateNet) {
            mContext.getContentResolver().registerContentObserver(
                    Settings.Global.getUriFor(
                            YFT_PRIVATE_NET_SIGNAL_STRENTH),
                    true, mSettingsObserver);


            mContext.getContentResolver().registerContentObserver(
                    Settings.Global.getUriFor(
                            YFT_PRIVATE_NET_MODEM_SIM_IN),
                    true, mSettingsObserver);


            mYftSignalStrenth = Settings.Global.getInt(mContext.getContentResolver(),
                    YFT_PRIVATE_NET_SIGNAL_STRENTH, 0);

            isSimCardIn = Settings.Global.getInt(
                    mContext.getContentResolver(), YFT_PRIVATE_NET_MODEM_SIM_IN, 0) == 1;
        }
        //yft silence add for private net ui end

    }

    @Override
    public void updateConnectivity(BitSet connectedTransports, BitSet validatedTransports) {
        mCurrentState.connected = connectedTransports.get(mTransportType);
        super.updateConnectivity(connectedTransports, validatedTransports);
    }

    @Override
    public void notifyListeners(SignalCallback callback) {
        boolean ethernetVisible = mCurrentState.connected;
        //yft silence add for private net ui
        if (isPrivateNet) {
            if (!ethernetVisible) {
                ethernetVisible = isSimCardIn;
            }
        }
        //yft silence add for private net ui end
        String contentDescription = getTextIfExists(getContentDescription()).toString();
        // TODO: wire up data transfer using WifiSignalPoller.

        //yft silence remove for private net ui
//        callback.setEthernetIndicators(new IconState(ethernetVisible, getCurrentIconId(),
//                contentDescription));
        //yft silence remove for private net ui

        //yft silence add for private net ui
        if (isPrivateNet) {
            callback.setEthernetIndicators(new IconState(ethernetVisible, getYftEthernetIcon(),
                    contentDescription));
        } else {
            callback.setEthernetIndicators(new IconState(ethernetVisible, getCurrentIconId(),
                    contentDescription));
        }
        //yft silence add for private net ui end
    }

    //modify by lrenjie begin
    private int getSignalIconByStrength() {
        int currentSignal = mYftSignalStrenth - 240;
        if (currentSignal > -44) {
            return EthernetIcons.ETHERNET_CALL_STRENGTH_ICONS[4];
        } else if (currentSignal >= -97) {
            return EthernetIcons.ETHERNET_CALL_STRENGTH_ICONS[4];
        } else if (currentSignal >= -105) {
            return EthernetIcons.ETHERNET_CALL_STRENGTH_ICONS[3];
        } else if (currentSignal >= -113) {
            return EthernetIcons.ETHERNET_CALL_STRENGTH_ICONS[2];
        } else if (currentSignal >= -120) {
            return EthernetIcons.ETHERNET_CALL_STRENGTH_ICONS[1];
        } else if (currentSignal >= -140) {
            return EthernetIcons.ETHERNET_CALL_STRENGTH_ICONS[0];
        }
        return EthernetIcons.ETHERNET_CALL_STRENGTH_ICONS[0];
    }

    //yft silence add for private net ui
    public int getYftEthernetIcon() {
        if (mCurrentState.connected) {
            return getSignalIconByStrength();
        } else if (mCurrentState.enabled) {
            if (isSimCardIn) {
                if("0".equals(SystemProperties.get("persist.sys.etherent_coexistence", "0"))){
                    return R.drawable.ic_qs_sim_card;
                }
                else{
                    return getSignalIconByStrength();
                }
            }
            return getIcons().sbDiscState;
        } else {
            if (isSimCardIn) {
                if("0".equals(SystemProperties.get("persist.sys.etherent_coexistence", "0"))){
                    return R.drawable.ic_qs_sim_card;
                }
                else{
                    return getSignalIconByStrength();
                }
            }
            return getIcons().sbNullState;
        }
    }
    //yft silence add for private net ui
    //modify by lrenjie end

    @Override
    public int getContentDescription() {
        if (mCurrentState.connected) {
            return getIcons().contentDesc[1];
        } else {
            return getIcons().discContentDesc;
        }
    }

    @Override
    public State cleanState() {
        return new State();
    }
}
