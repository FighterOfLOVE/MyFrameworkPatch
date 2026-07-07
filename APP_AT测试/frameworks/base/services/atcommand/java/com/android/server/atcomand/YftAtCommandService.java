package com.android.server.atcommand;

import static com.android.server.atcommand.jssc.SerialPort.FLOWCONTROL_XONXOFF_IN;
import static com.android.server.atcommand.jssc.SerialPort.FLOWCONTROL_XONXOFF_OUT;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;

import com.yft.atcommand.IYftAtCommand;

import com.yft.atcommand.YftAtCommandManager;

import android.os.SystemClock;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

import com.android.server.SystemService;
import com.android.server.atcommand.api.InitException;
import com.android.server.atcommand.exception.ParseException;
import com.android.server.atcommand.exception.ResponseException;
import com.android.server.atcommand.exception.SerialException;
import com.android.server.atcommand.exception.TimeoutException;
import com.android.server.atcommand.jssc.JsscSerial;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import log.LogManager;
import com.android.server.atcommand.*;

public class YftAtCommandService extends IYftAtCommand.Stub {

    private static final String TAG = YftAtCommandService.class.getSimpleName();

    private final Context mContext;


    com.android.server.atcommand.CalttaModem calttaModem;

    private final static String CALTTA_MODEM_POWER_ON =
            "/sys/devices/platform/extcon_usb/huben";

    private final static String NODE_ON = "1";

    private final static String NODE_OFF = "0";

    private boolean isFourgDown = false;

    //yft silence add for "4G down action no need when register LTE progressing"
    private volatile boolean isRegisterLTEProgressing = false;

    private long lastRegisterLTETime;
    //yft silence add for "4G down action no need when register LTE progressing" end


    private static final String YFT_PRIVATE_NET_MODEM_SIM_IN = "yft_private_net_sim_in";

    private boolean isModeDone = false;

    private boolean isModemNetWorkRegister = false;

    private static final int MSG_INIT_MODEM = 1000;

    private static final int MSG_DEINT_MODEM = 1001;

    private static final int MSG_UPDATE_MODEM_SIGNAL = 1002;

    private static final int MSG_REGISTER_MODEM_BY_SYS = 1003;


    //yft silence add for register lte by simin unsolicited when at+cimi exception
    private static final int MSG_REGISTER_BY_SIMCARD_READY = 1004;
    //yft silence add for register lte by simin unsolicited when at+cimi exception end

    private static final int QUERY_SIGNAL_FREQUENCE = 10 * 1000;

    /**
     * USB获取到attach状态之后，caltta的设备ttyUSB0不能立马连接
     * 延时连接
     * usb may can't ready, so delay from 200ms to 2500ms
     */
    private static final int MODEM_DELAY_INIT_TIME = 2500;
    private static final String MODEM_USB_PORT = "/dev/ttyUSB1";

    private static final int MODEM_CONFIG_BAUD = 115200;


    private static final String YFT_PRIVATE_NET_POWER_ON_KEY = "yft_private_net_power_on";

    private static final String YFT_PRIVATE_NET_SIGNAL_KEY = "yft_private_net_signal";


    private static final String YFT_PRIVATE_NET_MODEM_ACTION_KEY = "yft_private_net_modem_on";


    private HandlerThread mLogHandlerThread;
    private Handler mLogHandler;

    private int mRssi;


    private Toast mToast;

    private void showToast(String content) {
        if (null == mToast) {
            mToast = Toast.makeText(mContext, null, Toast.LENGTH_SHORT);
        }
        mToast.setText(content);
        mToast.show();
    }


    public boolean isModeDone() {
        return isModeDone && !isFourgDown;
    }

    private void initModem() {
        isModeDone = false;
        Settings.Global.putInt(mContext.getContentResolver(), "enable_private_net_power", 0);
        if (calttaModem == null) {
            calttaModem = new com.android.server.atcommand.CalttaModem(
                    new JsscSerial(MODEM_USB_PORT, MODEM_CONFIG_BAUD,
                            FLOWCONTROL_XONXOFF_IN | FLOWCONTROL_XONXOFF_OUT,
                            new UnsolicitedCallback(
                                    new UnsolicitedCallback.reRegisterNetworkCallBack() {
                                        @Override
                                        public void registerNetwork() {
                                            //yft silence add for "4G down action no need when register LTE progressing"
                                            if (isRegisterLTEProgressing || (
                                                    SystemClock.elapsedRealtime()
                                                            - lastRegisterLTETime
                                                            < 2 * 60 * 1000)) {
                                                LogManager.i(TAG, " ignore 4G DOWN action ");
                                                return;
                                            }
                                            //yft silence add for "4G down action no need when register LTE progressing" end
                                            LogManager.i(TAG, " 4G DOWN, need register now --- ");
                                            isFourgDown = true;
                                            isModemNetWorkRegister = false;
                                            Settings.Global.putInt(
                                                    mContext.getContentResolver(),
                                                    YFT_PRIVATE_NET_MODEM_ACTION_KEY,
                                                    0);

//                                            showToast("4G down!!!!");
                                        }

                                        @Override
                                        public void reRegisterLteBySys() {
                                            LogManager.i(TAG,
                                                    " silence !!!!!! 4G sys read , need register "
                                                            + "now --- ");
                                            queueEvent(MSG_REGISTER_MODEM_BY_SYS, 100);
                                        }

                                        @Override
                                        public void simCardInitReady() {
                                            //yft silence add for register lte by simin unsolicited when at+cimi exception
                                            LogManager.i(TAG,
                                                    " silence !!!!!! simcard in , need register "
                                                            + "now --- ");
                                            queueEvent(MSG_REGISTER_BY_SIMCARD_READY, 500);
                                            //yft silence add for register lte by simin unsolicited when at+cimi exception end
                                        }
                                    })));
        }
        try {
            /**
             * yft silence add for sim out
             */
            Settings.Global.putInt(
                    mContext.getContentResolver(),
                    YFT_PRIVATE_NET_MODEM_SIM_IN,
                    0);
            /**
             * yft silence add for sim out end
             */
            calttaModem.init();
            LogManager.i(TAG, "Is the modem responsive?  " + calttaModem.isResponsive());
            if (calttaModem.isResponsive()) {
                showToast("Modem Init suc");
            }
            calttaModem.getSimpleCommand("AT").set();
            isModeDone = true;

        } catch (InitException e) {
            LogManager.e(TAG, "InitException " + e.getMessage());
            e.printStackTrace();
        } catch (SerialException e) {
            LogManager.e(TAG, "SerialException " + e.getMessage());
            e.printStackTrace();
        } catch (TimeoutException e) {
            LogManager.e(TAG, "TimeoutException " + e.getMessage());
            e.printStackTrace();
        } catch (ResponseException e) {
            LogManager.e(TAG, "ResponseException " + e.getMessage());
            e.printStackTrace();
        }
        Settings.Global.putInt(mContext.getContentResolver(), "enable_private_net_power", 1);
    }


    private void deinitModem() {
        if (calttaModem != null) {
            calttaModem.close();
            calttaModem = null;
            showToast("Modem deInit suc");
        }
    }


    public YftAtCommandService(Context context) {
        super();
        mContext = context;
        initHandler();
        registerBroadCastReceiver();
        initDatabaseContent();
    }

    private void initDatabaseContent() {
        mContext.getContentResolver().registerContentObserver(
                Settings.Global.getUriFor(
                        YFT_PRIVATE_NET_POWER_ON_KEY),
                true, mSettingsObserver);
    }


    private ContentObserver mSettingsObserver = new ContentObserver(new Handler()) {
        @Override
        public void onChange(boolean selfChange) {
            LogManager.i(TAG, "onchanged " + selfChange);
            boolean isModulePowerOn = Settings.Global.getInt(
                    mContext.getContentResolver(), YFT_PRIVATE_NET_POWER_ON_KEY, 0) == 1;
            if (isModulePowerOn) {
                writeSysFile(CALTTA_MODEM_POWER_ON, NODE_ON);
            } else {
                writeSysFile(CALTTA_MODEM_POWER_ON, NODE_OFF);
            }
        }
    };


    public String getIMSI() {
        if (calttaModem != null) {
            return calttaModem.getImsi();
        }
        return "";
    }


    //yft silence add for register lte by simin unsolicited when at+cimi exception
    public boolean registerLTEBySimIn() {
        isRegisterLTEProgressing = true;
        lastRegisterLTETime = SystemClock.elapsedRealtime();
        if (calttaModem != null) {
            boolean registeResutl = false;
            try {
                registeResutl = calttaModem.reRegisterLTEBySimIn(mContext);
            } catch (SerialException e) {
                e.printStackTrace();
            } catch (TimeoutException e) {
                e.printStackTrace();
            } catch (ResponseException e) {
                e.printStackTrace();
            } catch (ParseException e) {
                e.printStackTrace();
            } catch (IllegalStateException e) {
                e.printStackTrace();
            }
            if (registeResutl) {
                Settings.Global.putInt(
                        mContext.getContentResolver(),
                        YFT_PRIVATE_NET_MODEM_ACTION_KEY,
                        1);
                isFourgDown = false;
                isModemNetWorkRegister = true;
                isRegisterLTEProgressing = false;
                return true;
            }
        }
        isModemNetWorkRegister = false;
        isRegisterLTEProgressing = false;
        return false;
    }
    //yft silence add for register lte by simin unsolicited when at+cimi exception end


    public boolean registerLTESys() {
        //yft silence add for "4G down action no need when register LTE progressing"
        isRegisterLTEProgressing = true;
        lastRegisterLTETime = SystemClock.elapsedRealtime();
        //yft silence add for "4G down action no need when register LTE progressing" end
        if (calttaModem != null) {
            boolean registeResutl = false;
            try {
                registeResutl = calttaModem.reGisterLTEBySys(mContext);
            } catch (SerialException e) {
                e.printStackTrace();
            } catch (TimeoutException e) {
                e.printStackTrace();
            } catch (ResponseException e) {
                e.printStackTrace();
            } catch (ParseException e) {
                e.printStackTrace();
            } catch (IllegalStateException e) {
                e.printStackTrace();
            }
            if (registeResutl) {
                Settings.Global.putInt(
                        mContext.getContentResolver(),
                        YFT_PRIVATE_NET_MODEM_ACTION_KEY,
                        1);
                isFourgDown = false;
                isModemNetWorkRegister = true;
                //yft silence add for "4G down action no need when register LTE progressing"
                isRegisterLTEProgressing = false;
                //yft silence add for "4G down action no need when register LTE progressing" end
                return true;
            }
        }
        isModemNetWorkRegister = false;
        //yft silence add for "4G down action no need when register LTE progressing"
        isRegisterLTEProgressing = false;
        //yft silence add for "4G down action no need when register LTE progressing" end
        return false;
    }

    public boolean registerLTE() {
        //yft silence add for "4G down action no need when register LTE progressing"
        isRegisterLTEProgressing = true;
        lastRegisterLTETime = SystemClock.elapsedRealtime();
        //yft silence add for "4G down action no need when register LTE progressing" end
        if (calttaModem != null) {
            boolean registeResutl = false;
            try {
                registeResutl = calttaModem.reRegisterLTE(mContext);
            } catch (SerialException e) {
                e.printStackTrace();
            } catch (TimeoutException e) {
                e.printStackTrace();
            } catch (ResponseException e) {
                e.printStackTrace();
            } catch (ParseException e) {
                e.printStackTrace();
            } catch (IllegalStateException e) {
                e.printStackTrace();
            }
            if (registeResutl) {
                Settings.Global.putInt(
                        mContext.getContentResolver(),
                        YFT_PRIVATE_NET_MODEM_ACTION_KEY,
                        1);
                isFourgDown = false;
                isModemNetWorkRegister = true;
                //yft silence add for "4G down action no need when register LTE progressing"
                isRegisterLTEProgressing = false;
                //yft silence add for "4G down action no need when register LTE progressing" end
                showToast("registerLTE success");
                return true;
            }
        }
        isModemNetWorkRegister = false;
        //yft silence add for "4G down action no need when register LTE progressing"
        isRegisterLTEProgressing = false;
        //yft silence add for "4G down action no need when register LTE progressing" end
        showToast("注网失败，请关闭专网重试");
        return false;
    }


    public static class Lifecycle extends SystemService {
        private final YftAtCommandService mService;

        private final Context mContext;

        public Lifecycle(Context context) {
            super(context);
            mService = new YftAtCommandService(context);
            mContext = context;
        }

        @Override
        public void onStart() {
            publishBinderService(YftAtCommandManager.SERVICE, mService);
        }


        @Override
        public void onBootPhase(int phase) {
            switch (phase) {
                case SystemService.PHASE_BOOT_COMPLETED:
                    LogManager.i(TAG," SystemService.PHASE_BOOT_COMPLETED ----- ");
                    //yft silence add for boot auto start
                    boolean isModulePowerOn = Settings.Global.getInt(
                            mContext.getContentResolver(), YFT_PRIVATE_NET_POWER_ON_KEY, 0) == 1;

                    if (isModulePowerOn) {
                        LogManager.i(TAG," SystemService.PHASE_BOOT_COMPLETED -----  start");
                        mService.start();
                    }
                    //yft silence add for boot auto start end
                    break;
                case SystemService.PHASE_SYSTEM_SERVICES_READY:
                    break;
                case SystemService.PHASE_ACTIVITY_MANAGER_READY:
                    break;
            }
            super.onBootPhase(phase);
        }

        @Override
        public void onUserUnlocking(TargetUser user) {
            super.onUserUnlocking(user);
        }

        @Override
        public void onUserStarting(TargetUser user) {
            super.onUserStarting(user);
        }
    }


    private void initHandler() {
        if (mLogHandlerThread == null) {
            mLogHandlerThread = new HandlerThread("YftAtCommandHandler");
            mLogHandlerThread.start();
        }

        if (mLogHandler == null) {
            mLogHandler = new Handler(mLogHandlerThread.getLooper()) {
                @Override
                public void handleMessage(Message msg) {
                    if (msg == null) {
                        return;
                    }
                    switch (msg.what) {
                        //yft silence add for register lte by simin unsolicited when at+cimi exception
                        case MSG_REGISTER_BY_SIMCARD_READY:
                            if (calttaModem != null) {
                                boolean isSimCardIN = Settings.Global.getInt(
                                        mContext.getContentResolver(), YFT_PRIVATE_NET_MODEM_SIM_IN,
                                        0) == 1;
                                if (!isSimCardIN) {
                                    registerLTEBySimIn();
                                }
                            }
                            break;
                        //yft silence add for register lte by simin unsolicited when at+cimi exception end
                        case MSG_REGISTER_MODEM_BY_SYS:
                            if (calttaModem != null) {
                                if (!isModemNetWorkRegister) {
                                    registerLTESys();
                                }
                            }
                            break;
                        case MSG_INIT_MODEM:
                            Settings.Global.putInt(
                                    mContext.getContentResolver(),
                                    YFT_PRIVATE_NET_MODEM_ACTION_KEY,
                                    0);
                            initModem();
                            if (!isModeDone || calttaModem == null) {
                                showToast("Modem Init failed");
                            }
                            Settings.Global.putInt(mContext.getContentResolver(), "enable_private_net_power", 0);
                            registerLTE();
                            Settings.Global.putInt(mContext.getContentResolver(), "enable_private_net_power", 1);
                            queueEvent(MSG_UPDATE_MODEM_SIGNAL, 5000);
                            break;
                        case MSG_DEINT_MODEM:
                            Settings.Global.putInt(
                                    mContext.getContentResolver(),
                                    YFT_PRIVATE_NET_MODEM_SIM_IN,
                                    0);
                            deinitModem();
                            break;
                        case MSG_UPDATE_MODEM_SIGNAL:
                            if (!isModeDone || calttaModem == null) {
                                queueEvent(MSG_UPDATE_MODEM_SIGNAL, QUERY_SIGNAL_FREQUENCE);
                                return;
                            }

                            if (isModemNetWorkRegister) {
                                com.android.server.atcommand.caltta.constant.SignalQuality
                                        signalQuality = null;
                                try {
                                    signalQuality = calttaModem.getSignalQuality();
                                } catch (SerialException e) {
                                    e.printStackTrace();
                                } catch (TimeoutException e) {
                                    e.printStackTrace();
                                } catch (ResponseException e) {
                                    e.printStackTrace();
                                } catch (ParseException e) {
                                    e.printStackTrace();
                                } catch (IllegalStateException e) {
                                    e.printStackTrace();
                                }

                                if (signalQuality != null) {
                                    mRssi = signalQuality.getRssi();
//                                    showToast("get SignalQuality " + (signalQuality.getRssi() -
//                                    240)
//                                            + "dbm");
                                    Settings.Global.putInt(
                                            mContext.getContentResolver(),
                                            YFT_PRIVATE_NET_SIGNAL_KEY,
                                            mRssi);
                                } else {
//                                    showToast("get SignalQuality null ");
                                }
                            } else {
                                if (isFourgDown) {
                                    registerLTE();
                                }
                            }
                            sendEmptyMessageDelayed(MSG_UPDATE_MODEM_SIGNAL,
                                    QUERY_SIGNAL_FREQUENCE);
                            break;
                    }
                    super.handleMessage(msg);

                }
            };
        }

    }


    private void deinitHandler() {
        mLogHandlerThread.quitSafely();
        mLogHandlerThread = null;
    }

    private void registerBroadCastReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED);
        filter.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
        mContext.registerReceiver(usBroadcastReceiver, filter);
    }


    private void unRegisterBroadCastReceiver() {
        mContext.unregisterReceiver(usBroadcastReceiver);
    }


    private final synchronized void queueEvent(final int msg, final long delayMillis) {
        if (mLogHandler == null) {
            return;
        }
        try {
            mLogHandler.removeMessages(msg);
            if (delayMillis > 0) {
                mLogHandler.sendEmptyMessageDelayed(msg, delayMillis);
            } else {
                mLogHandler.sendEmptyMessage(msg);
            }

        } catch (final Exception e) {

        }
    }

    private void queueEvent(final Message msg, final long delayMillis) {
        if (mLogHandler == null) {
            return;
        }

        if (mLogHandler.hasMessages(msg.what)) {
            mLogHandler.removeMessages(msg.what);
        }
        if (delayMillis > 0) {
            mLogHandler.sendMessageDelayed(msg, delayMillis);
        } else {
            mLogHandler.sendMessage(msg);
        }
    }

    private final synchronized void queueEvent(final Runnable task, final long delayMillis) {
        if ((task == null) || (mLogHandler == null)) {
            return;
        }

        try {
            mLogHandler.removeCallbacks(task);
            if (delayMillis > 0) {
                mLogHandler.postDelayed(task, delayMillis);
            } else {
                mLogHandler.post(task);
            }

        } catch (final Exception e) {

        }
    }

    private final synchronized void removeEvent(final Runnable task) {
        if ((task == null) || (mLogHandler == null)) {
            return;
        }

        try {
            mLogHandler.removeCallbacks(task);
        } catch (Exception e) {

        }
    }

    private final synchronized void removeEvent(int msg) {
        if (mLogHandler == null) {
            return;
        }

        try {
            mLogHandler.removeMessages(msg);
        } catch (Exception e) {

        }
    }


    private BroadcastReceiver usBroadcastReceiver = new BroadcastReceiver() {

        @Override
        public void onReceive(Context context, Intent intent) {
            // TODO Auto-generated method stub
            String action = intent.getAction();
            if (action == null) {
                return;
            }
            if (action.equals(UsbManager.ACTION_USB_DEVICE_ATTACHED)) {
                UsbDevice device = (UsbDevice) intent.getParcelableExtra(UsbManager.EXTRA_DEVICE);
                device.getDeviceId();
                LogManager.i(TAG, "USB_DEVICE_ATTACHED " + device.getDeviceId() + " pid "
                        + device.getProductId() + " vid " + device.getVendorId());
                showToast("USB_DEVICE_ATTACHED = "+device.getProductId());
                //modify by lrj
                if("0".equals(SystemProperties.get("persist.privatenet.testmode","0")))
                    queueEvent(MSG_INIT_MODEM, MODEM_DELAY_INIT_TIME);
            } else if (action.equals(UsbManager.ACTION_USB_DEVICE_DETACHED)) {
                UsbDevice device = (UsbDevice) intent.getParcelableExtra(UsbManager.EXTRA_DEVICE);
                device.getDeviceId();
                LogManager.i(TAG, "ACTION_USB_DEVICE_DETACHED " + device.getDeviceId() + " pid "
                        + device.getProductId() + " vid " + device.getVendorId());
                removeEvent(MSG_INIT_MODEM);
                removeEvent(MSG_UPDATE_MODEM_SIGNAL);
                removeEvent(MSG_REGISTER_MODEM_BY_SYS);
                removeEvent(MSG_REGISTER_BY_SIMCARD_READY);
                queueEvent(MSG_DEINT_MODEM, 0);
            }
        }
    };


    @Override
    public void start() {
        LogManager.i(TAG, "start ---- ");
        writeSysFile(CALTTA_MODEM_POWER_ON, NODE_ON);
    }

    @Override
    public void stop() {
        LogManager.i(TAG, "stop ---- ");
        writeSysFile(CALTTA_MODEM_POWER_ON, NODE_OFF);
    }

    @Override
    public int getSignalStrenth() {
        if (calttaModem != null && isModeDone()) {
            return mRssi;
        }
        return 0;
    }


    public static void writeSysFile(String sysPath, String value) {
        LogManager.i(TAG, "writeSysFile ---- " + value);
        OutputStream outputStream = null;
        try {
            outputStream = new FileOutputStream(sysPath);
            outputStream.write(value.getBytes());
        } catch (IOException e) {
            LogManager.e(TAG, "sysPath = " + sysPath + "  ; can't write error: " + e.getMessage());
        } finally {
            if (outputStream != null) {
                try {
                    outputStream.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }


}
