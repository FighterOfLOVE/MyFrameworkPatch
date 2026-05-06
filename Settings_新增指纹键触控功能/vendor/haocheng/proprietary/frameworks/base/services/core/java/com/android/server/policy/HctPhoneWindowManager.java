package com.android.server.policy;


import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;

import android.hardware.input.InputManager;
import android.nfc.NfcAdapter;
import android.os.IBinder;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.telecom.TelecomManager;
import android.view.KeyEvent;
import android.view.IWindowManager;

//add by fenghuan for 三指截屏
import static android.view.WindowManager.TAKE_SCREENSHOT_FULLSCREEN;
import static android.view.WindowManager.ScreenshotSource.SCREENSHOT_KEY_CHORD;
//end

import android.util.Log;
import android.util.Slog;

import com.android.server.LocalServices;
import com.android.server.statusbar.StatusBarManagerInternal;
//HCT lishuo for single hand mode
import com.android.server.display.SingleHandModeManager;
//HCT lishuo for single hand mode end

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.function.Function;

import android.provider.MediaStore;
import android.view.WindowManager;

//hct.zhangningyu, 20180724, add for smartkey.
import android.widget.Toast;
import android.os.PowerManager;
import android.content.pm.PackageManager;
import android.os.Message;
import android.content.ActivityNotFoundException;
import android.os.SystemClock;
import android.content.pm.PackageInfo;

import java.io.BufferedReader;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
public class HctPhoneWindowManager extends PhoneWindowManager {
    private static final String TAG_HCT = "HctPhoneWindowManager";

    final HashMap<Integer, Function<KeyEvent,InterceptKeyResult>> mBeforeQueueingFunctionMap = new HashMap<>();
    final HashMap<Integer, Function<KeyEvent,InterceptKeyResult>> mBeforeDispatchingFunctionMap = new HashMap<>();
    //hct factorymode test
    private HctFactoryModePolicy mHctFactoryPolicy;
    //HCT lishuo for gestureWake
    private boolean isSupportGesturewake = false;
    private Class gestureWakeServiceClass = null;
    private Object gestureWakeService = null;

    // HCT liuyi for underwater camera start
    private boolean isHctCameraSupport = false;
    public static final String KEY_UNDER_WATER = "mode_under_water";
    private boolean isSupportUnderWaterDialog = false;
    private String cameraArray[];
    // HCT liuyi for underwater camera end

    //*/ hct.zhangningyu, 20180724, add for smartkey.
    private PowerManager.WakeLock mF1wakeLock = null;
    private String longModeDefaultValue;
    private String longModeDefaultPosition;
    private boolean sosOnlySupportSmartkey = false;
    private boolean isHctF1AsWakeUpKey = false;
    private boolean isHctF10AsWakeUpKey = false;
    private boolean isHctF1AsWakeUpForSOS = false;
    private boolean isSetSmartkeyLongpress = false;
    //*/

    //*/ hct.lining, 20191007, add for fingerprint touch 360 camera. start
    private boolean is360Camera = false;
    //*/ hct.lining, 20191007, add for fingerprint touch 360 camera. end

    //*/ hct.lining.
    private boolean isSmartkeyLongPress = false;
    private int smartkeyLongPressTime;
    private String defaultOpenSmartkeyMode;
    private boolean isOpenSmartkeySettings = false;
    private boolean isOpenSmartkeySelect = false;
    private boolean isGeChuangBranch = false;
    private boolean mFNSupportWeiLaTalkie = false;
    //*/ hct.lining end.

    // HCT liuyi for zf custom key start
    private boolean isAIDown = false;
    private boolean isPTTDown = false;
    private boolean isFNDown = false;
    private static final String AI_KEY_ACTION_DOWN = "com.android.action.tdccamera.down";
    private static final String AI_KEY_ACTION_UP = "com.android.action.tdccamera.up";
    private static final String PTT_KEY_ACTION_DOWN = "com.chivin.action.MEDIA_PTT_DOWN";
    private static final String PTT_KEY_ACTION_UP = "com.chivin.action.MEDIA_PTT_UP";
    private static final String SQ_PTT_KEY_ACTION_DOWN = "android.intent.action.PTT.down";
    private static final String SQ_PTT_KEY_ACTION_UP = "android.intent.action.PTT.up";
    private static final String FN_KEY_ACTION = "android.intent.action.FN";
    private static final String FN_KEY_ACTION_GECHUANG = "com.yt.action.scan";
    private static final String ZFKEY_AI = "zfkey_camera";
    private static final String ZFKEY_FN = "zfkey_fn";
    private static final String ZFKEY_PTT = "zfkey_ptt";
    private boolean mIsOpenSmartkey = true;
    public static final String ACTION_CALL_SWITCH_SPEAKER =
            "com.android.server.telecom.SWITCH_SPEAKER";
    // HCT liuyi for zf custom key end

    //merge by fenghuan for gesture motion double click to screen lockstart
    private boolean mHctHomeKeyDownJust = false;
    //add by fenghuan for for fingerprint feature.
    private IBinder tmpfocusedToken =null;
    private boolean isActionDown = true;
    private boolean mKeyBackLongpress = false;
    //end
    private final static int SMART_KEY_TIME = 400;
    //hct lining add flashlight low power toast
    private static final int MSG_SMART_KEY_FLASHLIGHT = 31;
    @Override
    public int interceptKeyBeforeQueueing(KeyEvent event, int policyFlags) {
        if (!mSystemBooted) {
            // If we have not yet booted, don't let key events do anything.
            return 0;
        }
        //hct factorymode test
        InterceptKeyResult iKBQueueingResult
                = mHctFactoryPolicy.hctFactoryIKBQueueing(event, policyFlags);
        if(iKBQueueingResult != null){
            Slog.i(TAG_HCT, "hctFactoryIKBQueueing event:" + event
                    + ", result:" + iKBQueueingResult.getResult());
            if(iKBQueueingResult.isNeedReturn()){
                return iKBQueueingResult.getResult();
            }else{
                return (iKBQueueingResult.getResult() | super.interceptKeyBeforeQueueing(event, policyFlags));
            }
        }
        //HCT add for interceptKeyBeforeQueueing
        Function<KeyEvent,InterceptKeyResult> function = mBeforeQueueingFunctionMap.get(event.getKeyCode());
        if(function != null){
            iKBQueueingResult = function.apply(event);
            if(iKBQueueingResult != null){
                Slog.i(TAG_HCT, "mBeforeQueueingFunctionMap event:" + event
                        + ", result:" + iKBQueueingResult.getResult());
                if(iKBQueueingResult.isNeedReturn()){
                    return iKBQueueingResult.getResult();
                }else{
                    return (iKBQueueingResult.getResult() | super.interceptKeyBeforeQueueing(event, policyFlags));
                }
            }
        }

        return super.interceptKeyBeforeQueueing(event, policyFlags);
    }

    @Override
    public long interceptKeyBeforeDispatching(IBinder focusedToken, KeyEvent event, int policyFlags) {
        tmpfocusedToken = focusedToken;
        //hct factorymode test
        InterceptKeyResult iKBDispatchingResult
                = mHctFactoryPolicy.hctFactoryIKBDispatching(event, policyFlags);
        if(iKBDispatchingResult != null && iKBDispatchingResult.isNeedReturn()){
            Slog.i(TAG_HCT, "hctFactoryIKBDispatching event:" + event
                    + ", result:" + iKBDispatchingResult.getResult());
            return iKBDispatchingResult.getResult();
        }
        //HCT add for interceptKeyBeforeDispatching
        Function<KeyEvent,InterceptKeyResult> function = mBeforeDispatchingFunctionMap.get(event.getKeyCode());
        if(function != null){
            iKBDispatchingResult = function.apply(event);
            if(iKBDispatchingResult != null && iKBDispatchingResult.isNeedReturn()){
                Slog.i(TAG_HCT, "mBeforeDispatchingFunctionMap event:" + event
                        + ", result:" + iKBDispatchingResult.getResult());
                return iKBDispatchingResult.getResult();
            }
        }
        tmpfocusedToken = null;
        return super.interceptKeyBeforeDispatching(focusedToken, event, policyFlags);
    }


    @Override
    public void init(Context context, IWindowManager windowManager,
            WindowManagerFuncs windowManagerFuncs) {
        super.init(context, windowManager, windowManagerFuncs);
        //hct factorymode test
        mHctFactoryPolicy = new HctFactoryModePolicy();
        mHctFactoryPolicy.initHctFactory(context, this);
        //HCT lishuo for gestureWake
        isSupportGesturewake = SystemProperties.get("ro.hct_support_gesturewake").equals("1");
        //HCT add for interceptKeyBeforeQueueing
        mBeforeQueueingFunctionMap.put(KeyEvent.KEYCODE_HOME,QUEUEING_FUN_KEYCODE_HOME);
        mBeforeQueueingFunctionMap.put(KeyEvent.KEYCODE_F1,QUEUEING_FUN_KEYCODE_F1);
        mBeforeQueueingFunctionMap.put(KeyEvent.KEYCODE_F2,QUEUEING_FUN_KEYCODE_F2);
        mBeforeQueueingFunctionMap.put(KeyEvent.KEYCODE_F3,QUEUEING_FUN_KEYCODE_F3);
        mBeforeQueueingFunctionMap.put(KeyEvent.KEYCODE_F6,QUEUEING_FUN_KEYCODE_F6);
        mBeforeQueueingFunctionMap.put(KeyEvent.KEYCODE_F10,QUEUEING_FUN_KEYCODE_F10);
        //HCT add for interceptKeyBeforeDispatching
        mBeforeDispatchingFunctionMap.put(KeyEvent.KEYCODE_HOME,DISPATCHING_FUN_KEYCODE_HOME);
        mBeforeDispatchingFunctionMap.put(KeyEvent.KEYCODE_VOLUME_UP,DISPATCHING_FUN_KEYCODE_VOLUME);
        mBeforeDispatchingFunctionMap.put(KeyEvent.KEYCODE_VOLUME_DOWN,DISPATCHING_FUN_KEYCODE_VOLUME);
        mBeforeDispatchingFunctionMap.put(KeyEvent.KEYCODE_VOLUME_MUTE,DISPATCHING_FUN_KEYCODE_VOLUME);
        mBeforeDispatchingFunctionMap.put(KeyEvent.KEYCODE_F1,DISPATCHING_FUN_KEYCODE_F1);
        mBeforeDispatchingFunctionMap.put(KeyEvent.KEYCODE_F2,DISPATCHING_FUN_KEYCODE_F2);
        mBeforeDispatchingFunctionMap.put(KeyEvent.KEYCODE_F3,DISPATCHING_FUN_KEYCODE_F3);
        mBeforeDispatchingFunctionMap.put(KeyEvent.KEYCODE_F6,DISPATCHING_FUN_KEYCODE_F6);
        mBeforeDispatchingFunctionMap.put(KeyEvent.KEYCODE_F10,DISPATCHING_FUN_KEYCODE_F10);
        mBeforeDispatchingFunctionMap.put(KeyEvent.KEYCODE_F11,DISPATCHING_FUN_KEYCODE_F11);
        mBeforeDispatchingFunctionMap.put(KeyEvent.KEYCODE_CAMERA,DISPATCHING_FUN_KEYCODE_CAMERA);
        //add by fenghuan for 三指截屏
        IntentFilter filter = new IntentFilter();
        filter = new IntentFilter("android.intent.action.THREE_POINT_SCREEN_SHOT");
        filter.addAction("com.hct.skipped_setupwizard");
        context.registerReceiver(mScreenShotReceiver, filter);
        //end
        Resources r = mContext.getResources();
        // HCT liuyi for underwater camera start
        isHctCameraSupport ="1".equals(SystemProperties.get("ro.hct_camera_support"));
        isSupportUnderWaterDialog = r.getBoolean(com.android.internal.R.bool.hct_under_water_dialog_support);
        cameraArray = r.getStringArray(com.android.internal.R.array.config_disable_quick_open_camera_whitelist);
        // HCT liuyi for underwater camera end

        //*/ hct.zhangningyu, 20180724, add for smartkey.
        mF1wakeLock = mPowerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "KeyF1");

        isSetSmartkeyLongpress = r.getBoolean(com.android.internal.R.bool.config_set_smartkey_longpress_default);
        longModeDefaultValue = r.getString(com.android.internal.R.string.smartkey_long_press_default_function);
        longModeDefaultPosition = r.getString(com.android.internal.R.string.smartkey_long_press_default_position);
        /*hct-fangkou add for quick start sos only support smartkey ,
         * donnot support five click power start sos*/
        sosOnlySupportSmartkey = r.getBoolean(com.android.internal.R.bool.startsos_only_support_smartkey);

        isHctF1AsWakeUpKey = r.getBoolean(com.android.internal.R.bool.hct_config_f1_as_wakeup_key);
        isHctF10AsWakeUpKey = r.getBoolean(com.android.internal.R.bool.hct_config_f10_as_wakeup_key);
        isHctF1AsWakeUpForSOS = r.getBoolean(com.android.internal.R.bool.hct_config_f1_wakeup_screen_for_sos);
        //*/

        //*/ hct.lining, 20191007, add for fingerprint touch 360 camera. start
        is360Camera = r.getBoolean(com.android.internal.R.bool.hct_config_f11_touch_360_camera);
        //*/ hct.lining, 20191007, add for fingerprint touch 360 camera. end

        //*/ hct.lining.
        isSmartkeyLongPress = r.getBoolean(com.android.internal.R.bool.config_smartkey_long_press_time);
        smartkeyLongPressTime = r.getInteger(com.android.internal.R.integer.smartkey_long_press_time);
        defaultOpenSmartkeyMode = r.getString(com.android.internal.R.string.config_open_smartkey_settings_mode);
        isOpenSmartkeySettings = r.getBoolean(com.android.internal.R.bool.config_open_smartkey_settings);
        isOpenSmartkeySelect = r.getBoolean(com.android.internal.R.bool.config_open_smartkey_select);
        isGeChuangBranch = r.getBoolean(com.android.internal.R.bool.config_gecuang_format_action);
        mFNSupportWeiLaTalkie = r.getBoolean(com.android.internal.R.bool.config_fn_support_weila_action);
        //*/ hct.lining end.

        //add by wangshuoshuo for show toast when prepare to trun on flashlight with low power
        mLowBattery = r.getInteger(com.android.internal.R.integer.hct_disable_flashlight_battery_level);
        lowPowerDisableFlashlight = r.getBoolean(com.android.internal.R.bool.hct_config_low_power_disable_flashlight);
        //end
        //hct.fangkou add for lowpower monitor start
        filter = new IntentFilter();
        filter.addAction(Intent.ACTION_BATTERY_CHANGED);
        context.registerReceiver(mHctBatteryReceiver, filter);
        //hct.fangkou add for lowpower monitor end
        //add by fenghuan for 静默安装sdcard路径的apk
        if(SystemProperties.get("ro.hct_zf_pm_install").equals("1")){
            filter = new IntentFilter();
            filter.addAction("android.intent.action.SILENT_INSTALL_PACKAGE");
            context.registerReceiver(mHctPmInstallReceiver,filter);
        }
        //add by fenghuan for 静默安装sdcard路径的apk end
    }

    @Override
    public void screenTurnedOff(int displayId) {
        super.screenTurnedOff(displayId);
        //HCT lishuo for gestureWake
        if(isSupportGesturewake){
            gestureWakeScreenTurnedOff();
        }
        //HCT lishuo for single hand mode
        if(SingleHandModeManager.getInstance() != null)
            SingleHandModeManager.getInstance().exit();
    }


    @Override
    public void screenTurningOn(int displayId, final ScreenOnListener screenOnListener) {
        //HCT lishuo for gestureWake
        if(isSupportGesturewake){
            gestureWakeScreenTurnedOn();
        }
        super.screenTurningOn(displayId, screenOnListener);
    }

    //HCT add for interceptKeyBeforeQueueing
    private Function<KeyEvent,InterceptKeyResult> QUEUEING_FUN_KEYCODE_HOME = event -> {
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        if(android.os.SystemProperties.getBoolean("persist.sys.duleclksl", false) && (UserHandle.USER_SYSTEM == ActivityManager.getCurrentUser())){
            if(down){
                if(mHctHomeKeyDownJust == false){
                    mHctHomeKeyDownJust = true;
                    mHandler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            mHctHomeKeyDownJust = false;
                        }
                    }, 300);
                } else {
                    mHctHomeKeyDownJust = false;
                    powerPress(event.getEventTime(), 1, false);
                    return new InterceptKeyResult(~ACTION_PASS_TO_USER,false);
                }
            }
        }
        return null;
    };

    //add by fenghuan for for fingerprint feature
    private Runnable mFingerPrintCallRunnable = new Runnable(){
        @Override
        public void run() {
            final Intent intent = new Intent(Intent.ACTION_MAIN, null);
            intent.setFlags(Intent.FLAG_ACTIVITY_NO_USER_ACTION | Intent.FLAG_ACTIVITY_NEW_TASK);
            intent.setClassName("com.android.dialer", "com.android.incallui.InCallActivity");
            try{
                mContext.startActivity(intent);
            }catch(Exception e){

            }
        }
    };
    //end

    private Function<KeyEvent,InterceptKeyResult> QUEUEING_FUN_KEYCODE_F1 = event -> {
        //*/ hct.zhangningyu, 20180724, add for smartkey.
        if (isHctF1AsWakeUpKey) {
            mPowerManager.wakeUp(SystemClock.uptimeMillis(), "android.policy:F1");
            return new InterceptKeyResult(ACTION_PASS_TO_USER,false);
        } else if (isHctF1AsWakeUpForSOS) {
            if (mF1wakeLock != null && !mF1wakeLock.isHeld() && KeyEvent.ACTION_DOWN == event.getAction()
                    && SystemProperties.get("ro.hct_smart_key").equals("1")) {
                Log.i("smartkey-wakelock", "mF1wakeLock acquire");
                mF1wakeLock.acquire();
            }
            return new InterceptKeyResult(ACTION_PASS_TO_USER,false);
        }
        //*/

        return null;
    };

    private Function<KeyEvent,InterceptKeyResult> QUEUEING_FUN_KEYCODE_F2 = event -> {
        if (mF1wakeLock != null && !mF1wakeLock.isHeld() && KeyEvent.ACTION_DOWN == event.getAction()) {
            Log.i(TAG_HCT+"KEYCODE_F2", "mF1wakeLock acquire");
            mF1wakeLock.acquire();
        }
        return new InterceptKeyResult(ACTION_PASS_TO_USER,false);
    };

    private Function<KeyEvent,InterceptKeyResult> QUEUEING_FUN_KEYCODE_F3 = event -> {
        if (mF1wakeLock != null && !mF1wakeLock.isHeld() && KeyEvent.ACTION_DOWN == event.getAction()) {
            Log.i(TAG_HCT+"KEYCODE_F3", "mF1wakeLock acquire");
            mF1wakeLock.acquire(500);
        }
        return new InterceptKeyResult(ACTION_PASS_TO_USER,false);
    };

    private Function<KeyEvent,InterceptKeyResult> QUEUEING_FUN_KEYCODE_F6 = event -> {
        if (mF1wakeLock != null && !mF1wakeLock.isHeld() && KeyEvent.ACTION_DOWN == event.getAction()) {
            Log.i(TAG_HCT+"KEYCODE_F6", "mF1wakeLock acquire");
            mF1wakeLock.acquire();
        }
        return new InterceptKeyResult(ACTION_PASS_TO_USER,false);
    };

    private Function<KeyEvent,InterceptKeyResult> QUEUEING_FUN_KEYCODE_F10 = event -> {
        //hct.fangkou add for ptt screenoff wakeUp start
        if (isHctF10AsWakeUpKey) {
            mPowerManager.wakeUp(SystemClock.uptimeMillis(), "android.policy:F10");
            return new InterceptKeyResult(ACTION_PASS_TO_USER,false);
        }
        //hct.fangkou add for ptt screenoff wakeUp end
        // HCT liuyi for zf custom key start
        if (SystemProperties.get("ro.hct_zf_customer_key").equals("1")
                || SystemProperties.get("ro.hct_zf_railway").equals("1")) {
            return new InterceptKeyResult(ACTION_PASS_TO_USER,false);
        }
        // HCT liuyi for zf custom key end
        //hct fangkou add for aoyou talkie app start
        if(mContext.getResources().getBoolean(com.android.internal.R.bool.hct_config_support_aoyou_talkie)){
            if (mF1wakeLock != null && !mF1wakeLock.isHeld() && KeyEvent.ACTION_DOWN == event.getAction()) {
                Log.d("aoyou-talkie"+TAG_HCT, "aoyou talkie wakeLock acquire");
                mF1wakeLock.acquire();
            }
            return new InterceptKeyResult(ACTION_PASS_TO_USER,false);
        }
        //hct fangkou add for aoyou talkie app end
        return null;
    };
    //HCT add for interceptKeyBeforeQueueing end

    //HCT add for interceptKeyBeforeDispatching
    private Function<KeyEvent,InterceptKeyResult> DISPATCHING_FUN_KEYCODE_HOME = event -> {
        //*/ hct.zhangningyu, 20181024, add for fingerprint.
        if (SystemProperties.get("ro.hct_fingerprint").equals("1")
                && SystemProperties.get("ro.hct_fingerprint_front").equals("1")) {
            String topActivity[] = {
                    "com.android.settings.fingerprint.FingerprintEnrollEnrolling"
            };
            String topApp = getTopApp();
            for (int i = 0; i < topActivity.length; i++) {
                if (topActivity[i].startsWith(topApp)) {
                    return new InterceptKeyResult(0,true);
                }
            }
        }
        //*/
        return null;
    };

    private Function<KeyEvent,InterceptKeyResult> DISPATCHING_FUN_KEYCODE_VOLUME = event -> {
        return null;
    };

    private Function<KeyEvent,InterceptKeyResult> DISPATCHING_FUN_KEYCODE_F1 = event -> {
        //*/ hct.fangkou, add for honywell scan start.
        int shortcutsEnable = Settings.Global.getInt(mContext.getContentResolver(), "key_shortcuts_enable", 0);
        Log.d("SCAN_KEY", " KeyEvent.KEYCODE_F1  shortcutsEnable = "+shortcutsEnable);
        if (SystemProperties.get("ro.honywell_scan_support").equals("1") && (readScanerFlag().equals("1")|| readScanerFlag().equals("2"))) {
            boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
            if (shortcutsEnable == 0 && mPowerManager.isInteractive()){
                if (!down && isFNDown) {
                    isFNDown = false;
                }
                if (!isFNDown && !keyguardOn()) {
                    Intent i = new Intent("android.intent.action.SCAN_F1");
                    if (down) {
                        i.putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent.ACTION_DOWN);
                        isFNDown = true;
                    } else {
                        i.putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent.ACTION_UP);
                        isFNDown = false;
                    }
                    //hct liuyi add for dlscan
                    if(isDlScanPackageExist()){
                        if(!isDlScanServiceRunning()){
                            Log.d("KeyEvent.KEYCODE_F1", " startActivity dlscan");
                            Intent intentDlScan = new Intent();
                            intentDlScan.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            intentDlScan.setClassName("com.dawn.java", "com.dawn.java.ui.homePage.HomeActivity");
                            mContext.startActivity(intentDlScan);
                        }
                    }
                    mContext.sendBroadcast(i);
                }
                return new InterceptKeyResult(-1, true);
            }
        }
        //*/ hct.fangkou, add for honywell scan end
        // HCT liuyi for zf custom key start
        if (SystemProperties.get("ro.hct_zf_customer_key").equals("1")) {
            Log.d("ZF_KEY", " KeyEvent.KEYCODE_FN");
            int FNEnable = Settings.Global.getInt(mContext.getContentResolver(), ZFKEY_FN, 1);
            Log.d("ZF_KEY", " FNEnable = " + FNEnable);
            boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
            if (FNEnable == 0 && shortcutsEnable == 1) {
                if (!down && isFNDown) {
                    isFNDown = false;
                }
                if (!isFNDown) {
                    Intent i = new Intent();
                    if(mFNSupportWeiLaTalkie){
                        if (down) {
                            i.setAction(PTT_KEY_ACTION_DOWN);
                        } else {
                            i.setAction(PTT_KEY_ACTION_UP);
                        }
                    }else if(isGeChuangBranch){
                        if (down && event.getRepeatCount() == 0){
                            i.setAction(SQ_PTT_KEY_ACTION_DOWN);
                        }else if(event.getAction() == KeyEvent.ACTION_UP ){
                            i.setAction(SQ_PTT_KEY_ACTION_UP);
                        }
                    }else{
                        i.setAction(FN_KEY_ACTION);
                    }
                    if (down) {
                        i.putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent.ACTION_DOWN);
                        isFNDown = true;
                    } else {
                        i.putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent.ACTION_UP);
                        isFNDown = false;
                    }
                    mContext.sendBroadcast(i);
                }
                return new InterceptKeyResult(-1, true);
            }else if(readScanerFlag().equals("0") && shortcutsEnable == 0 && FNEnable == 0){
                if(mFNSupportWeiLaTalkie){
                    //format zn128m-zf-mt65-s23-128g6g-hdp-a3-bom124-S0-dmr
                    Intent i = new Intent();
                    if (!down && isPTTDown) {
                        isPTTDown = false;
                    }
                    if (!isPTTDown) {
                        if (down) {
                            i.setAction(PTT_KEY_ACTION_DOWN);
                            isPTTDown = true;
                        } else {
                            i.setAction(PTT_KEY_ACTION_UP);
                            isPTTDown = false;
                        }
                        mContext.sendBroadcast(i);
                    }
                }else{
                    //hct fangkou for zhengfu FN sendbroadcast start
                    //default broadcast action
                    Intent i = new Intent();
                    Resources r = mContext.getResources();
                    if (down && event.getRepeatCount() == 0){
                        i.setAction(r.getString(com.android.internal.R.string.zf_fn_broadcast_def_down_str));
                        mContext.sendBroadcast(i);
                    }else if(event.getAction() == KeyEvent.ACTION_UP ){
                        i.setAction(r.getString(com.android.internal.R.string.zf_fn_broadcast_def_up_str));
                        mContext.sendBroadcast(i);
                    }
                    //hct fangkou for zhengfu FN sendbroadcast end
                }
                return new InterceptKeyResult(-1, true);
            } else if (getUnderWaterState()){
                return new InterceptKeyResult(0, true);
            }
        }
        // HCT liuyi for zf custom key end
        // HCT fangkou for zf custom key start
        if (SystemProperties.get("ro.hct_zf_customer_key").equals("1")) {
            boolean up = event.getAction() == KeyEvent.ACTION_UP;
            TelecomManager telecomManager = getTelecommService();
            if(telecomManager != null && up){
                if(telecomManager.isRinging()){
                    telecomManager.acceptRingingCall();
                    return new InterceptKeyResult(-1,true);
                }else if(telecomManager.isInCall()){
                    telecomManager.endCall();
                    return new InterceptKeyResult(-1,true);
                }
            }
        }
        // HCT fangkou for zf custom key end

        //hct fangkou add for zf-railway open TopFlashLight start
        if(SystemProperties.get("ro.hct_zf_railway").equals("1")){
            boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
            if(down && event.getRepeatCount() == 0){
                Intent i = new Intent("hct.intent.action.switch_top_flashlight");
                i.setComponent(new ComponentName("com.hct.TopFlashLight",
                        "com.hct.TopFlashLight.TopFlashLightReceiver"));
                mContext.sendBroadcast(i);
            }
            return new InterceptKeyResult(-1, true);
        }
        //hct fangkou add for zf-railway open TopFlashLight end

        //*/ hct.zhangningyu, 20180724, add for smartkey.
        if(isInpowersavelauncher()){
            Log.i(TAG, "isInpowersavelauncher -- KEYCODE_F1");
            return null;
        }
        String childMode = Settings.Global.getString(mContext.getContentResolver(), "is_chlid_mode");
        if (childMode != null && childMode.equals("1")) {
            return null;
        }

        if(SystemProperties.get("ro.hct_smart_key").equals("1")){
            String longModeDefault = Settings.Global.getString(mContext.getContentResolver(), "smart_key_long_mode_default");
            if ((longModeDefault == null || !longModeDefault.equals("1")) && isSetSmartkeyLongpress) {
                Settings.Global.putString(mContext.getContentResolver(), "smart_key_long_mode_default", "1");
                Settings.Global.putString(mContext.getContentResolver(), "smart_key_long_value", longModeDefaultValue);
                Settings.Global.putString(mContext.getContentResolver(), "smart_key_long", longModeDefaultPosition);
            }
            smartKeyClick(event);
        }
        //*/
        return null;
    };

    private Function<KeyEvent,InterceptKeyResult> DISPATCHING_FUN_KEYCODE_F2 = event -> {
        Log.d("hct_talkie", "KEYCODE_F2");
        int value = Settings.Global.getInt(mContext.getContentResolver(), "key_ptt_poc",1);
        if(value == 1){
            sudoTalkieEvent(event);
        }else{
            aoyouPocSendBroadcast(event);
        }
        return null;
    };

    //hct fangkou add for aoyou aya601 start
    private InterceptKeyResult sudoTalkieEvent(KeyEvent event) {
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        //aoyou Talkie ptt
        if(down && event.getRepeatCount() == 0){
            Intent i = new Intent("android.intent.action.keyevent");
            i.putExtra("KEY_CODE", 289);
            i.putExtra("KEY_ACTION", KeyEvent.ACTION_DOWN);
            mContext.sendBroadcast(i);
        }else if(event.getAction() == KeyEvent.ACTION_UP){
            Intent i = new Intent("android.intent.action.keyevent");
            i.putExtra("KEY_CODE", 289);
            i.putExtra("KEY_ACTION", KeyEvent.ACTION_UP);
            mContext.sendBroadcast(i);
        }
        //hct Talkie ptt
        if (isTalkieService()){
            if(down && event.getRepeatCount() == 0){
                Intent i = new Intent("hct.intent.action.TALKIE_KEYEVENT");
                i.putExtra("key",event.copy());
                mContext.sendBroadcast(i);
            }else if(event.getAction() == KeyEvent.ACTION_UP){
                Intent i = new Intent("hct.intent.action.TALKIE_KEYEVENT");
                i.putExtra("key",event.copy());
                mContext.sendBroadcast(i);
            }
        }
        if (mF1wakeLock != null && mF1wakeLock.isHeld() && event.getAction() == KeyEvent.ACTION_UP) {
            Log.i("smartkey-wakelock", "mF1wakeLock release KEYCODE_F3");
            mF1wakeLock.release();
        }
        return new InterceptKeyResult(-1, true);
    }
    //hct fangkou add for aoyou aya601 end

    private Function<KeyEvent,InterceptKeyResult> DISPATCHING_FUN_KEYCODE_F3 = event -> {
        int position = Settings.Global.getInt(mContext.getContentResolver(), "key_aya601_customization", 1);
        Log.d(TAG_HCT+"KEYCODE_F3","position = "+position);
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        switch(position){
            case 0://SOS
                if(down && event.getRepeatCount() == 0){
                    int emergency= Settings.Secure.getInt(mContext.getContentResolver(),
                            Settings.Secure.EMERGENCY_GESTURE_ENABLED,1/*on*/);
                    Intent emergencyIntent = getEmergencyActionIntent();
                    if(emergencyIntent != null && emergency == 1){
                        try {
                            mContext.startActivity(emergencyIntent);
                        } catch(Exception e) {
                            Log.d(TAG_HCT+"KEYCODE_F3","start sos fail e:"+e);
                        }
                    }
                }
                break;

            case 1://camera
                if(down && event.getRepeatCount() == 0){
                    try {
                        StatusBarManagerInternal service = LocalServices.getService(
                                StatusBarManagerInternal.class);
                        service.onCameraLaunchGestureDetected(
                                android.app.StatusBarManager.CAMERA_LAUNCH_SOURCE_POWER_DOUBLE_TAP);
                    } catch(Exception e) {
                        Log.d(TAG_HCT+"KEYCODE_F3","start camera fail e:"+e);
                    }
                }
                break;

            case 2://Back Torch
                int flashMode = Settings.System.getInt(mContext.getContentResolver(),"quick_flashlight_mode", 0);
                    if (mSystemReady && down && event.getRepeatCount() == 0) {
                        if(!isLowPowerDisableFlashlight()) {
                            Intent i = new Intent();
                            if (flashMode == 0) {
                                i.setAction("hct_action_longpress_home_open_flashlight");
                            } else {
                                i.setAction("hct_action_longpress_home_close_flashlight");
                            }
                            mContext.sendBroadcast(i);
                        } else {
                            mHandler.post(()->{
                                Toast.makeText(mContext,com.android.internal.R.string.hct_flashlight_low_power_toast,
                                        Toast.LENGTH_SHORT).show();
                            });
                        }
                    }
                break;

            case 3://scan
                if(readScanerFlag().equals("2")){
                    Intent i = new Intent("android.intent.action.SCAN_F1");
                    if (down && event.getRepeatCount() == 0){
                        i.putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent.ACTION_DOWN);
                    }else if(event.getAction() == KeyEvent.ACTION_UP ){
                        i.putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent.ACTION_UP);
                    }
                    if(isDlScanPackageExist()){
                        if(!isDlScanServiceRunning()){
                            Log.d("KeyEvent.KEYCODE_F3", " startActivity dlscan");
                            Intent intentDlScan = new Intent();
                            intentDlScan.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            intentDlScan.setClassName("com.dawn.java", "com.dawn.java.ui.homePage.HomeActivity");
                            mContext.startActivity(intentDlScan);
                        }
                    }
                    mContext.sendBroadcast(i);
                }
                break;

            default:
                break;
        }
        aoyouf3SendBroadcast(event);

        return null;
    };

    //hct fangkou add for aoyou aya601 start
    private InterceptKeyResult aoyouf3SendBroadcast(KeyEvent event) {
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        Intent i = new Intent();
        if (down && event.getRepeatCount() == 0){
            i.setAction(mContext.getResources().getString(com.android.internal.R.string.aya601_f3_broadcast_down_str));
        }else if(event.getAction() == KeyEvent.ACTION_UP ){
            i.setAction(mContext.getResources().getString(com.android.internal.R.string.aya601_f3_broadcast_up_str));
        }
        mContext.sendBroadcast(i);
        if (mF1wakeLock != null && mF1wakeLock.isHeld() && event.getAction() == KeyEvent.ACTION_UP) {
            Log.i("smartkey-wakelock", "mF1wakeLock release KEYCODE_F3");
            mF1wakeLock.release();
        }
        return new InterceptKeyResult(-1, true);
    }
    //hct fangkou add for aoyou aya601 end

    private Function<KeyEvent,InterceptKeyResult> DISPATCHING_FUN_KEYCODE_F6 = event -> {
        Log.d("hct_talkie", "KEYCODE_F6");
        int value = Settings.Global.getInt(mContext.getContentResolver(), "key_ptt_poc",1);
        if(value == 1){
            aoyouPocSendBroadcast(event);
        }else{
            sudoTalkieEvent(event);
        }
        return null;
    };

    //hct fangkou add for aoyou aya601 start
    private InterceptKeyResult aoyouPocSendBroadcast(KeyEvent event) {
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        Intent i = new Intent();
        if (down && event.getRepeatCount() == 0){
            i.setAction(mContext.getResources().getString(com.android.internal.R.string.aya601_poc_broadcast_down_str));
        }else if(event.getAction() == KeyEvent.ACTION_UP ){
            i.setAction(mContext.getResources().getString(com.android.internal.R.string.aya601_poc_broadcast_up_str));
        }
        if (mF1wakeLock != null && mF1wakeLock.isHeld() && event.getAction() == KeyEvent.ACTION_UP) {
            Log.i("smartkey-wakelock", "mF1wakeLock release KEYCODE_F3");
            mF1wakeLock.release();
        }
        mContext.sendBroadcast(i);
        return new InterceptKeyResult(-1, true);
    }
    //hct fangkou add for aoyou aya601 end


    private Function<KeyEvent,InterceptKeyResult> DISPATCHING_FUN_KEYCODE_F10 = event -> {
        //Hct fangkou add for F10 double-click start
        if(mContext.getResources().getBoolean(com.android.internal.R.bool.hct_config_support_f10_double_click)){
            f10doubleclickevent(event);
        }
        //Hct fangkou add for F10 double-click end

        // HCT liuyi for zf custom key start
        Log.d("ZF_KEY", " KeyEvent.KEYCODE_F10");
        if (SystemProperties.get("ro.hct_zf_customer_key").equals("1")) {
            int PTTEnable = Settings.Global.getInt(mContext.getContentResolver(), ZFKEY_PTT, 0);
            boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
            Log.d("ZF_KEY", " PTTEnable = " + PTTEnable);
            if (PTTEnable == 0) {
                if (!down && isPTTDown) {
                    isPTTDown = false;
                }
                if (!isPTTDown) {
                    Intent i = new Intent();
                    Resources r = mContext.getResources();
                    if (down) {
                        i.setAction(r.getString(com.android.internal.R.string.zf_ptt_broadcast_def_down_str));
                        i.putExtra("fromPttDown", true);
                        isPTTDown = true;
                    } else {
                        i.setAction(r.getString(com.android.internal.R.string.zf_ptt_broadcast_def_up_str));
                        i.putExtra("fromPttDown", false);
                        isPTTDown = false;
                    }
                    mContext.sendBroadcast(i);
                }
                return new InterceptKeyResult(-1,true);
            }else if(PTTEnable == 1){
                /*HCT fangkou for when Talkie is Running,always deal the KeyEvent start*/
                Log.d("hct_talkie", "KEYCODE_F10");
                if (isTalkieService()) {
                    Log.d("hct_talkie", "talkie is Running");
                    if(down && event.getRepeatCount() == 0){
                        Log.d("hct_talkie", "isTalkieService send KEYCODE_F10_Down");
                        Intent i = new Intent("hct.intent.action.TALKIE_KEYEVENT");
                        i.putExtra("key",event.copy());
                        mContext.sendBroadcast(i);
                    }else if(event.getAction() == KeyEvent.ACTION_UP){
                        Log.d("hct_talkie", "isTalkieService send KEYCODE_F10_UP");
                        Intent i = new Intent("hct.intent.action.TALKIE_KEYEVENT");
                        i.putExtra("key",event.copy());
                        mContext.sendBroadcast(i);
                    }
                    return new InterceptKeyResult(-1,true);
                }
                /*HCT fangkou for when Talkie is Running,always deal the KeyEvent end*/
            }
        }
        // HCT liuyi for zf custom key end
        //hct fangkou add for zf_railway talkie start
        if(SystemProperties.get("ro.hct_zf_railway").equals("1")){
            Log.d("hct_talkie", "KEYCODE_F10");
            boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
            if (isTalkieService()) {
                Log.d("hct_talkie", "talkie is Running");
                if(down && event.getRepeatCount() == 0){
                    Log.d("hct_talkie", "isTalkieService send KEYCODE_F10_Down");
                    Intent i = new Intent("hct.intent.action.TALKIE_KEYEVENT");
                    i.putExtra("key",event.copy());
                    mContext.sendBroadcast(i);
                }else if(event.getAction() == KeyEvent.ACTION_UP){
                    Log.d("hct_talkie", "isTalkieService send KEYCODE_F10_UP");
                    Intent i = new Intent("hct.intent.action.TALKIE_KEYEVENT");
                    i.putExtra("key",event.copy());
                    mContext.sendBroadcast(i);
                }
                return new InterceptKeyResult(-1,true);
            }
        }
        //hct fangkou add for zf_railway talkie end
        //hct fangkou add for aoyou talkie app start
        if(mContext.getResources().getBoolean(com.android.internal.R.bool.hct_config_support_aoyou_talkie)){
            boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
            if(down && event.getRepeatCount() == 0){
                Intent i = new Intent("android.intent.action.keyevent");
                i.putExtra("KEY_CODE", 756);
                mContext.sendBroadcast(i);
            }else if(event.getAction() == KeyEvent.ACTION_UP){
                Intent i = new Intent("android.intent.action.keyevent");
                i.putExtra("KEY_CODE", 757);
                mContext.sendBroadcast(i);
            }
            if (mF1wakeLock != null && mF1wakeLock.isHeld() && event.getAction() == KeyEvent.ACTION_UP) {
                Log.i("aoyou-talkie"+TAG_HCT, "aoyou talkie release KEYCODE_F10");
                mF1wakeLock.release();
            }
            return new InterceptKeyResult(-1, true);
        }
        //hct fangkou add for aoyou talkie app end
        return null;
    };

    private Function<KeyEvent,InterceptKeyResult> DISPATCHING_FUN_KEYCODE_F11 = event -> {
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        int repeatCount = event.getRepeatCount();
        int displayId = event.getDisplayId();
        if (SystemProperties.get("ro.hct_fingerprint").equals("1") && !getUnderWaterState()) {
            //end, wangsenhao, forbid F11 on under water Activity, 2019.12.18
            if (mCurrentUserId != UserHandle.USER_SYSTEM) {
                Log.d("hct_fp", "USER_SYSTEM  mCurrentUserId = " + mCurrentUserId + " USER_SYSTEM = " + UserHandle.USER_SYSTEM);
                return new InterceptKeyResult(-1,true);
            }
            String topActivity[] = {"com.hct.systemmanager.applock.AppLockUnLockActivity",
                    "com.android.settings.fingerprint.FingerprintEnrollFindSensor",
                    "com.android.settings.fingerprint.FingerprintEnrollEnrolling",
                    "com.android.settings.fingerprint.FingerprintEnrollFinish"
            };
            String topApp = getTopApp();
            boolean disableKey = false;
            for(int i = 0; i < topActivity.length; i++){
                if(topActivity[i].startsWith(topApp)){
                    disableKey = true;
                    break;
                }
            }
            Log.d("hct_fp", "KEYCODE_F11 disableKey = " + disableKey);
            if(disableKey){
                return new InterceptKeyResult(-1,true);
            }
            if(down && repeatCount == 0){
                isActionDown = true;
            }
            if(!down){
                if(mKeyBackLongpress){
                    isActionDown = false;
                    mKeyBackLongpress = false;
                    return new InterceptKeyResult(-1,true);
                }
                int backEnable = Settings.Global.getInt(mContext.getContentResolver(), "fingerprint_touch_keyback", 0);
                Log.d("hct_fp", "KEYCODE_F11 key up !!!! backEnable = " + backEnable);
                if(SystemProperties.get("ro.hct_fingerprint_homekey").equals("1")){
                    keyRemappingSendFakeKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_HOME);
                    keyRemappingSendFakeKeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_HOME);
                }else if(backEnable == 1 && isActionDown){
                    keyRemappingSendFakeKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK);
                    keyRemappingSendFakeKeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK);
                    mVibrator.vibrate(50);
                }
                isActionDown = false;
            }
            if ((event.getFlags() & KeyEvent.FLAG_LONG_PRESS) != 0) {
                int recentEnable = Settings.Global.getInt(mContext.getContentResolver(), "fingerprint_touch_recent", 0);
                int answerEnable = Settings.Global.getInt(mContext.getContentResolver(), "fingerprint_touch_answer", 0);
                int homeEnable = Settings.Global.getInt(mContext.getContentResolver(), "fingerprint_touch_home", 0);
                //*/ hct.lining, 20191007, add for fingerprint touch 360 camera. start
                int cameraEnable = Settings.Global.getInt(mContext.getContentResolver(), "fingerprint_touch_camera", 0);
                //*/ hct.lining, 20191007, add for fingerprint touch 360 camera. end
                boolean isVibrate = false;
                Log.d("hct_fp", "KEYCODE_F11 key long press !!!! recentEnable = " + recentEnable + ", homeEnable = " + homeEnable + ", answerEnable = " + answerEnable);
                if(SystemProperties.get("ro.hct_fingerprint_homekey").equals("1")){
                    //isVibrate = true;
                    //handleLongPressOnHome(event.getDeviceId());
                    //mHomeConsumed = false;
                }else if(homeEnable == 1 && isActionDown){
                    if(!keyguardOn()) {
                        isVibrate = true;
                        DisplayHomeButtonHandler handler = mDisplayHomeButtonHandlers.get(displayId);
                        if (handler == null) {
                            handler = new DisplayHomeButtonHandler(displayId);
                        }
                        //hct.fangkou add for fingerprint.
                        // Post to main thread to avoid blocking input pipeline.
                        if(Settings.Global.getInt(mContext.getContentResolver(), "fingerprint_touch_home", 0) == 1){
                            mHandler.post(() -> handleShortPressOnHome(displayId));
                        } else {
                            DisplayHomeButtonHandler finalHandler = handler;
                            mHandler.post(() -> finalHandler.handleLongPressOnHome(event.getDeviceId(),
                                    event.getEventTime()));
                        }
                    }
                }else if(recentEnable == 1 && isActionDown){
                    if(!keyguardOn()) {
                        isVibrate = true;
                        toggleRecentApps();
                    }
                }else if(answerEnable == 1){
                    TelecomManager telecomManager = getTelecommService();
                    if (telecomManager != null) {
                        if (telecomManager.isRinging()) {
                            isVibrate = true;
                            telecomManager.acceptRingingCall();
                            mHandler.removeCallbacks(mFingerPrintCallRunnable);
                            mHandler.postDelayed(mFingerPrintCallRunnable, 500);
                        }
                    }
                    //*/ hct.lining, 20191007, add for fingerprint touch 360 camera. start
                    if (is360Camera && cameraEnable == 1 && isActionDown) {
                        keyRemappingSendFakeKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_CAMERA);
                        keyRemappingSendFakeKeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_CAMERA);
                    }
                }else if(is360Camera && cameraEnable == 1 && isActionDown){
                    keyRemappingSendFakeKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_CAMERA);
                    keyRemappingSendFakeKeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_CAMERA);
                }//*/ hct.lining, 20191007, add for fingerprint touch 360 camera. end
                if(isVibrate) {
                    mVibrator.vibrate(50);
                }
                mKeyBackLongpress = true;
                return new InterceptKeyResult(0,true);
            }
            return new InterceptKeyResult(0,true);
        }else{
            return new InterceptKeyResult(-1,true);
        }
        //return null;
    };

    private Function<KeyEvent,InterceptKeyResult> DISPATCHING_FUN_KEYCODE_CAMERA = event -> {
        // HCT liuyi for zf custom key start
        Log.d("ZF_KEY", " KeyEvent.KEYCODE_CAMERA");
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        if (SystemProperties.get("ro.hct_zf_customer_key").equals("1") && isScreenOn()) {
            if (down) {
                Intent intent = new Intent(ACTION_CALL_SWITCH_SPEAKER);
                intent.setPackage("com.android.server.telecom");
                mContext.sendBroadcast(intent);
            }
            int cameraEnable = Settings.Global.getInt(mContext.getContentResolver(), ZFKEY_AI, 1);
            Log.d("ZF_KEY", " cameraEnable = " + cameraEnable);
            if (cameraEnable == 0) {
                if (!down && isAIDown) {
                    isAIDown = false;
                }
                if (!isAIDown) {
                    Intent i = new Intent();
                    if (down) {
                        i.setAction(AI_KEY_ACTION_DOWN);
                        isAIDown = true;
                    } else {
                        i.setAction(AI_KEY_ACTION_UP);
                        isAIDown = false;
                    }
                    mContext.sendBroadcast(i);
                }
                return new InterceptKeyResult(-1,true);
            }
        }
        // HCT liuyi for zf custom key end
        return null;
    };
    //HCT add for interceptKeyBeforeDispatching end

    public static class InterceptKeyResult{
        private int result = 0;
        private boolean needReturn = false;

        public InterceptKeyResult(int result,boolean needReturn){
            this.result = result;
            this.needReturn = needReturn;
        }

        public int getResult() {
            return result;
        }

        public boolean isNeedReturn() {
            return needReturn;
        }

        @Override
        public String toString() {
            return "InterceptKeyResult{" +
                    "result=" + result +
                    ", needReturn=" + needReturn + "}";
        }
    }

    /*HCT fangkou for when Talkie is Running,always deal the KeyEvent*/
    private boolean isTalkieService(){
        ActivityManager mActivityManager = (ActivityManager) mContext.getSystemService(Context.ACTIVITY_SERVICE);
        List<ActivityManager.RunningServiceInfo> list=mActivityManager.getRunningServices(100);
        for (int i = 0; i < list.size(); i++) {
            if(list.get(i).service.toString().contains("com.android.talkie"))
                return true;
        }
        return false;
    }
    /*HCT fangkou for when Talkie is Running,always deal the KeyEvent end*/

    //HCT lishuo for gestureWake
    private void gestureWakeScreenTurnedOff(){
        long startTime = System.currentTimeMillis();
        try {
            if(gestureWakeServiceClass == null){
                gestureWakeServiceClass = Class.forName("com.android.server.gesturewake.GestureWakeService");
            }
            if(gestureWakeService == null){
                gestureWakeService = LocalServices.getService(gestureWakeServiceClass);
            }
            gestureWakeServiceClass.getMethod("screenTurnedOff").invoke(gestureWakeService);
        } catch (Exception e) {
            Slog.e(TAG, "gestureWakeScreenTurnedOff = " + e.toString());
        } finally {
            long takeTime = System.currentTimeMillis() - startTime;
            Slog.d(TAG, "gestureWakeScreenTurnedOff Take Time = " + takeTime);
        }
    }

    private void gestureWakeScreenTurnedOn(){
        long startTime = System.currentTimeMillis();
        try {
            if(gestureWakeServiceClass == null){
                gestureWakeServiceClass = Class.forName("com.android.server.gesturewake.GestureWakeService");
            }
            if(gestureWakeService == null){
                gestureWakeService = LocalServices.getService(gestureWakeServiceClass);
            }
            gestureWakeServiceClass.getMethod("screenTurningOn").invoke(gestureWakeService);
        } catch (Exception e) {
            Slog.e(TAG, "gestureWakeScreenTurnedOn = " + e.toString());
        } finally {
            long takeTime = System.currentTimeMillis() - startTime;
            Slog.d(TAG, "gestureWakeScreenTurnedOn Take Time = " + takeTime);
        }
    }
    //HCT lishuo for gestureWake end

    //add by fenghuan for 三指截屏
    private BroadcastReceiver mScreenShotReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Log.d("HctNubiaEventsCheck", "onReceive: screenshot");
            if ("android.intent.action.THREE_POINT_SCREEN_SHOT".equals(intent.getAction())) {
                mScreenshotRunnable.setScreenshotType(TAKE_SCREENSHOT_FULLSCREEN);
                mScreenshotRunnable.setScreenshotSource(SCREENSHOT_KEY_CHORD);
                mHandler.postDelayed(mScreenshotRunnable, getScreenshotChordLongPressDelay());
                //add by fenghuan for skipped_setupwizard
            }else if (intent.getAction().equals("com.hct.skipped_setupwizard")){
                Settings.Global.putInt(mContext.getContentResolver(),Settings.Global.DEVICE_PROVISIONED,1);
                Settings.Secure.putInt(mContext.getContentResolver(),Settings.Secure.USER_SETUP_COMPLETE,1);
                Log.i("EmergencyDialer", "99999999999999999999999999999999999");
                ActivityManager activityAanager = (ActivityManager) mContext.getSystemService(Context.ACTIVITY_SERVICE);
                activityAanager.forceStopPackage("com.google.android.setupwizard");
            }
            //end
        }
    };
    //end

    // HCT liuyi for underwater camera start
    private boolean disableQuickStartCamera() {
        String topApp = getTopApp();
        if(cameraArray==null||cameraArray.length<1){
            return false;
        }
        for(int i = 0; i < cameraArray.length; i++){
            if(cameraArray[i].startsWith(topApp)){
                return true;
            }
        }
        return false;
    }

    private void startActivity(boolean ishctcamera){
        Log.i(TAG, "startActivity ishctcamera = " + ishctcamera);
        Intent intent = intent = new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA);
        if(!ishctcamera){
            intent.setPackage("com.android.camera");
            intent.putExtra(KEY_UNDER_WATER,1);
        }else{
            intent.setPackage("com.mediatek.camera");
            intent.putExtra("isUnderWater", true);
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK);
        try {
            mContext.startActivity(intent);
        } catch (Exception e) {
        }
    }

    private boolean isCameraTopApp(){
        if("com.mediatek.camera".equals(getTopAppPackageName())||"com.android.camera".equals(getTopAppPackageName())){
            return true;
        }
        return false;
    }

    private void showUnderWaterNormalDialog(boolean ishctcamera){
        mHandler.post(new Runnable() {
            @Override public void run() {
                AlertDialog.Builder normalDialog =new AlertDialog.Builder(mContext);
                normalDialog.setTitle(com.android.internal.R.string.under_water_camera_dialog_title);
                normalDialog.setMessage(com.android.internal.R.string.under_water_camera_dialog_message);
                normalDialog.setPositiveButton(com.android.internal.R.string.under_water_camera_dialog_positivebutton,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                startActivity(ishctcamera);
                            }
                        });
                normalDialog.setNegativeButton(com.android.internal.R.string.under_water_camera_dialog_negativebutton, null);
                AlertDialog dialog = normalDialog.create();
                dialog.getWindow().setType(WindowManager.LayoutParams.TYPE_SYSTEM_ALERT);
                dialog.show();
            }
        });
    }


    private boolean isUnderWaterMode() {
        int underWaterState = Settings.Global.getInt(mContext.getContentResolver(),
                "under_water_value", 0);
        String cameraPackageName = "com.mediatek.camera";
        if (!SystemProperties.getBoolean("ro.hct_camera_support",false)) {
            underWaterState = Settings.Global.getInt(mContext.getContentResolver(),
                    "feature_interrupt_rencents_key", 0);
            cameraPackageName = "com.android.camera";
        }
        return underWaterState == 1 && getTopAppPackageName().equals(cameraPackageName);
    }
    // HCT liuyi for underwater camera end

    //*/ hct.zhangningyu, 20180724, add for smartkey.
    //lining add mIsOpenSmartkey flag,Control smart Key setting open when calling
    private int mSmartKeyCount = 0;
    private long mSmartKeyFirstClickTime = 0;
    private long mSmartKeySecondClickTime = 0;
    private boolean mIsSmartKeyDoubleClick = false;
    private boolean mIsSmartKeyLongPress = true;
    // hct.lining, Custom long press time.
    private boolean mIsLongPressLessTime = false;
    public static final String SMART_KEY_MODE_ONE = "mode_one";
    public static final String SMART_KEY_MODE_TWO = "mode_two";
    public static final String SMART_KEY_MODE_LONG = "mode_long";
    private void smartKeyClick(KeyEvent event) {
        if(KeyEvent.ACTION_DOWN == event.getAction()) {
            if(event.getEventTime()-event.getDownTime() >= SMART_KEY_TIME && mIsSmartKeyLongPress) {
                //*/ hct.lining, Custom long press time.
                if(isSmartkeyLongPress){
                    if(event.getEventTime()-event.getDownTime() >= smartkeyLongPressTime){
                        mIsSmartKeyLongPress = false;
                        smartKeyOneClickCancle();
                        android.util.Log.e("smartkey","--------->long press");
                        //long press
                        executeSmartKeyMode(SMART_KEY_MODE_LONG);
                    }else {
                        android.util.Log.e("smartkey","--------->long press < 5000");
                        mIsLongPressLessTime = true;
                    }
                }else{
                    mIsSmartKeyLongPress = false;
                    smartKeyOneClickCancle();
                    android.util.Log.e("smartkey","--------->long press");
                    //long press
                    executeSmartKeyMode(SMART_KEY_MODE_LONG);
                }
                //mIsSmartKeyLongPress = false;
                //smartKeyOneClickCancle();
                //android.util.Log.e("smartkey","--------->long press");
                //long press
                //executeSmartKeyMode(SMART_KEY_MODE_LONG);
                //*/
            }
        } else if(KeyEvent.ACTION_UP == event.getAction()) {
            mSmartKeyCount++;
            smartKeyOneClick();
            if(mSmartKeyCount == 1){
                mSmartKeyFirstClickTime = System.currentTimeMillis();
            } else if(mSmartKeyCount == 2) {
                mSmartKeySecondClickTime = System.currentTimeMillis();
                if(mSmartKeySecondClickTime - mSmartKeyFirstClickTime < SMART_KEY_TIME){
                    //double click
                    mIsSmartKeyDoubleClick = true;
                    smartKeyOneClickCancle();
                    android.util.Log.e("smartkey","--------->double click");
                    executeSmartKeyMode(SMART_KEY_MODE_TWO);
                }
                mSmartKeyCount = 0;
                mSmartKeyFirstClickTime = 0;
                mSmartKeySecondClickTime = 0;
            }
            //*/ hct.lining, Custom long press time.
            //if(mIsSmartKeyLongPress == false ){
            if(mIsSmartKeyLongPress == false || mIsLongPressLessTime){
                //*/
                mIsLongPressLessTime = false;
                mIsSmartKeyLongPress = true;
                smartKeyOneClickCancle();
                mSmartKeyCount = 0;
                mSmartKeyFirstClickTime = 0;
                mSmartKeySecondClickTime = 0;
            }

        }
    }

    //Hct fangkou add for F10 double-click start
    private int mF10ClickCount = 0;
    private long mF10FirstClickTime = 0;
    private long mF10SecondClickTime = 0;
    private void f10doubleclickevent(KeyEvent event){
        if(KeyEvent.ACTION_UP == event.getAction()){
            mF10ClickCount++;
            if(mF10ClickCount == 1){
                mF10FirstClickTime = System.currentTimeMillis();
            } else if(mF10ClickCount == 2) {
                mF10SecondClickTime = System.currentTimeMillis();
                if(mF10SecondClickTime - mF10FirstClickTime > 100 &&
                        mF10SecondClickTime - mF10FirstClickTime < SMART_KEY_TIME){
                    Intent intentF10double = new Intent();
                    intentF10double.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    intentF10double.setClassName("com.android.talkie", "com.android.talkie.TalkieActivity");
                    try {
                        mContext.startActivity(intentF10double);
                    } catch (ActivityNotFoundException ex) {
                        ex.printStackTrace();
                        Log.e("F10"+TAG, "start activity error, error = " + ex.toString());
                    }
                    android.util.Log.e("F10"+TAG,"--------->double click");
                }
                mF10ClickCount = 0;
                mF10FirstClickTime = 0;
                mF10SecondClickTime = 0;
            }
        }
    }
    //Hct fangkou add for F10 double-click end


    private void executeSmartKeyMode(String currentmode){
        String mode = null;
        String modeOne = Settings.Global.getString(mContext.getContentResolver(),"smart_key_one_value");
        String modeTwo = Settings.Global.getString(mContext.getContentResolver(),"smart_key_two_value");
        String modeLong = Settings.Global.getString(mContext.getContentResolver(),"smart_key_long_value");
        if(currentmode.equals(SMART_KEY_MODE_ONE)){
            mode = Settings.Global.getString(mContext.getContentResolver(),"smart_key_one_value");
        } else if(currentmode.equals(SMART_KEY_MODE_TWO)) {
            mode = Settings.Global.getString(mContext.getContentResolver(),"smart_key_two_value");
        } else if(currentmode.equals(SMART_KEY_MODE_LONG)) {
            mode = Settings.Global.getString(mContext.getContentResolver(),"smart_key_long_value");
        }
        // hct.lining, Custom long press time.
        String defaultMode = defaultOpenSmartkeyMode;
        if (isOpenSmartkeySettings) {
            if ((modeOne == null || (modeOne != null && modeOne.equals("0")))
                    && (modeTwo == null || (modeTwo != null && modeTwo.equals("0")))
                    && (modeLong == null || (modeLong != null && modeLong.equals("0")))
                    && mIsOpenSmartkey
                    && (currentmode.equals(defaultMode))) {
                Intent intentSmartKeySettings = new Intent();
                intentSmartKeySettings.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                intentSmartKeySettings.setClassName("com.android.settings", "com.android.settings.Settings$ShortcutsSettingsActivity");
                //ntentSmartKeySettings.setClassName("com.android.settings", "com.android.settings.SmartKeySettingsActivity");
                try {
                    mContext.startActivity(intentSmartKeySettings);
                } catch (ActivityNotFoundException ex) {
                    ex.printStackTrace();
                    Log.e("smart_key", "start activity error, error = " + ex.toString());
                }
            }
        }
        if (isOpenSmartkeySelect) {
            if ((modeOne == null || (modeOne != null && modeOne.equals("0")))
                    && (modeTwo == null || (modeTwo != null && modeTwo.equals("0")))
                    && (modeLong == null || (modeLong != null && modeLong.equals("0")))
                    && mIsOpenSmartkey
                    && (currentmode.equals(SMART_KEY_MODE_LONG))) {
                Intent intentSmartKeySettings = new Intent();
                intentSmartKeySettings.setClassName("com.android.settings", "com.android.settings.Settings$ShortcutsSettingsActivity");
                //intentSmartKeySettings.setClassName("com.android.settings", "com.android.settings.SmartKeySettingsActivity");
                intentSmartKeySettings.putExtra("smart_key_mode", SMART_KEY_MODE_LONG);
                intentSmartKeySettings.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                Log.d("smart_key", "start= ");
                try {
                    mContext.startActivity(intentSmartKeySettings);
                } catch (ActivityNotFoundException ex) {
                    ex.printStackTrace();
                    Log.e("smart_key", "start activity error, error = " + ex.toString());
                }
            }
        }
        if (mode != null) {
            if (mode.contains("|")) {
                boolean isSosWakeUpScreen = isHctF1AsWakeUpForSOS;
                if (isSosWakeUpScreen) {
                    if (!isScreenOn()) {
                        if (mF1wakeLock != null && mF1wakeLock.isHeld()) {
                            Log.i("smartkey-wakelock", "mF1wakeLock release ---1.");
                            mF1wakeLock.release();
                        }
                        return;
                    }
                }
                String name[] = mode.split("\\|");
                Intent i = new Intent();
                i.setClassName(name[0],name[1]);
                i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                if(name[0].contains("com.mediatek.camera")
                        && SystemProperties.get("ro.face_lock_techshino","0").equals("1")) {
                    /*
                    GestureLauncherService gestureService = LocalServices.getService(
                            GestureLauncherService.class);
                    gestureService.gestureIntoCamera();
                    */
                /*//start, wangsenhao, smartkey open camera toast, 2019.05.29
                } else if(name[0].contains("com.mediatek.camera") && disableQuickStartCamera()){
                    Toast.makeText(mContext, com.android.internal.R.string.smartkey_open_camera_toast, Toast.LENGTH_SHORT).show();
                //end, wangsenhao, smartkey open camera toast, 2019.05.29*/
                    //liuyi add for break if system camera is top in stack
                } else if (name[0].contains("com.mediatek.camera") && (isCameraTopApp() || disableQuickStartCamera())){

                } else {
                    try {
                        mContext.startActivity(i);
                    } catch(Exception e) {
                    }
                }
            } else {
                int position = Integer.parseInt(mode);
                boolean isSosWakeUpScreen = isHctF1AsWakeUpForSOS;
                if (isSosWakeUpScreen) {
                    if (!isScreenOn() && position != 2 && position != 6) {
                        if (mF1wakeLock != null && mF1wakeLock.isHeld()) {
                            Log.i("smartkey-wakelock", "mF1wakeLock release ---2.");
                            mF1wakeLock.release();
                        }
                        return;
                    }
                }
                switch(position) {
                    case 0:
                        //Do not do anything
                        break;
                    case 1:
                        Intent soundIntent = new Intent();
                        soundIntent.setClassName("com.android.soundrecorder","com.android.soundrecorder.NewSoundRecorder");
                        soundIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        try {
                            mContext.startActivity(soundIntent);
                        } catch(Exception e) {
                        }
                        break;
                    case 2:
                        int flashMode = Settings.System.getInt(mContext.getContentResolver(),
                                "quick_flashlight_mode", 0);
                        if (mSystemReady) {
                            //modify by wangshuoshuo for show toast when prepare to trun on flashlight with low power
                            if(!isLowPowerDisableFlashlight()) {
                                Intent i = new Intent();
                                /*add by fenghuan for TopLight 2020-0527*/
                                /*if(topLightEnable()){
                                    i.setAction("hct.intent.action.switch_top_flashlight");
                                    i.setClassName("com.hct.TopFlashLight","com.hct.TopFlashLight.TopFlashLightReceiver");
                                    //i.putExtra("state", true);
                                    i.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);*/
                                /*add by fenghuan for TopLight 2020-0527 end*/
                                //}else {
                                if (flashMode == 0) {
                                    i.setAction("hct_action_longpress_home_open_flashlight");
                                } else {
                                    i.setAction("hct_action_longpress_home_close_flashlight");
                                }
                                //}
                                mContext.sendBroadcast(i);
                            } else {
                                mHandler.post(()->{
                                    Toast.makeText(mContext, com.android.internal.R.string.hct_flashlight_low_power_toast, Toast.LENGTH_SHORT).show();
                                });
                            }
                            //end by wangshuoshuo
                        }
                        break;
                    case 3:
                        //hct.liuwenbo add modify bug 41239 start
                        startTakeScreenshot();
                        //mHandler.post(mScreenshotRunnable);
                        break;
                    case 4:
                        //Settings.Global.putInt(mContext.getContentResolver(), "under_water_value", 1);
                        /* hct.wangsenhao, underwater camera @{ */
                        boolean isUnderWater = isUnderWaterMode();
                        Log.i("wsh","isUnderWater = " + isUnderWater);
                        if(isUnderWater){
                            Toast.makeText(mContext, com.android.internal.R.string.under_water_toast_using, Toast.LENGTH_SHORT).show();
                        } else if(isCameraTopApp() || disableQuickStartCamera()) {
                            Toast.makeText(mContext, com.android.internal.R.string.under_water_toast, Toast.LENGTH_SHORT).show();
                        } else {
                            Log.i(TAG, "startActivity isHctCameraSupport = " + isHctCameraSupport);
                            /* hct.wangsenhao, under water camera dialog @{ */
                            if(isSupportUnderWaterDialog) {
                                showUnderWaterNormalDialog(isHctCameraSupport);
                            } else {
                                startActivity(isHctCameraSupport);
                            }
                            /* }@ hct.wangsenhao */
                        }
                        /* }@ hct.wangsenhao */
                        break;
                    case 5:
                        Intent zelloIntent = new Intent();
                        if(isAppInstalled("com.loudtalks")) {
                            zelloIntent.setClassName("com.loudtalks","com.loudtalks.client.ui.App");
                            zelloIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            try {
                                mContext.startActivity(zelloIntent);
                            } catch(Exception e) {
                            }
                        } else {
                            mHandler.post(()->{
                                Toast.makeText(mContext, com.android.internal.R.string.smart_key_open_zello_error_toast, Toast.LENGTH_SHORT).show();
                            });
                        }
                        break;
                    case 6:
                        /*if(android.os.SystemProperties.get("ro.hct_sos").equals("1")
                                && android.os.SystemProperties.get("persist.sys.sos_state").equals("1")) {
                            if (!isScreenOn()) {
                                mPowerManager.wakeUp(SystemClock.uptimeMillis(), "android.policy:F1");
                            }
                            Intent intentStartSos = new Intent();
                            intentStartSos.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                            intentStartSos.setClassName("com.hct.soscall", "com.hct.soscall.SosTwoActivity");
                            try {
                                mContext.startActivity(intentStartSos);
                            } catch(Exception e) {
                            }
                        }*/
                        int emergency= Settings.Secure.getInt(mContext.getContentResolver(),
                                Settings.Secure.EMERGENCY_GESTURE_ENABLED,1/*on*/);
                        Log.w("fangkou","emergency = "+emergency);
                        Intent emergencyIntent = getEmergencyActionIntent();
                        /*hct-fangkou add for quick start sos only support smartkey ,
                         * donnot support five click power start sos*/
                        if(sosOnlySupportSmartkey){
                            try {
                                mContext.startActivity(emergencyIntent);
                            } catch(Exception e) {
                            }
                        }else if(emergencyIntent != null && emergency == 1){
                            try {
                                mContext.startActivity(emergencyIntent);
                            } catch(Exception e) {
                            }
                        }
                        break;
                    case 7:
                        Intent gameIntent = new Intent();
                        gameIntent.setClassName("com.hct.gamemode", "com.hct.gamemode.GameActivity");
                        gameIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        try {
                            mContext.startActivity(gameIntent);
                        } catch(Exception e) {
                            e.printStackTrace();
                            Log.e("smart_key", "error = " + e.toString());
                        }
                        break;
                    // HCT liuyi add for thermometer 
                    case 8:
                        if(isThermometerActivity()){
                            Log.i("smart_key","is ThermometerActivity");
                            return;
                        }
                        Intent thermometeIntent = new Intent();
                        thermometeIntent.setClassName("com.hct.thermometer", "com.hct.thermometer.ThermometerActivity");
                        thermometeIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        try {
                            Log.i("smart_key","start ThermometerActivity ");
                            mContext.startActivity(thermometeIntent);
                        } catch(Exception e) {
                            e.printStackTrace();
                            Log.e("smart_key", "error = " + e.toString());
                        }
                        break;
                    default:
                        break;
                }
            }
        }

        if (isHctF1AsWakeUpForSOS) {
            if (mF1wakeLock != null && mF1wakeLock.isHeld()) {
                Log.i("smartkey-wakelock", "mF1wakeLock release ---3.");
                mF1wakeLock.release();
            }
        }
    }

    private boolean isAppInstalled(String uri) {
        PackageManager pm = mContext.getPackageManager();
        boolean installed = false;
        try{
            pm.getPackageInfo(uri, PackageManager.GET_ACTIVITIES);
            installed = true;
        }catch(PackageManager.NameNotFoundException e) {
            installed = false;
        }
        return installed;
    }

    private Runnable mSmartKeyOneClickRunnable = new Runnable(){
        public void run(){
            //one click
            android.util.Log.e("smartkey","--------->one click");
            mSmartKeyCount = 0;
            mSmartKeyFirstClickTime = 0;
            mSmartKeySecondClickTime = 0;
            executeSmartKeyMode(SMART_KEY_MODE_ONE);
        }
    };

    private void smartKeyOneClick(){
        mHandler.postDelayed(mSmartKeyOneClickRunnable,SMART_KEY_TIME);
    }

    private void smartKeyOneClickCancle() {
        mHandler.removeCallbacks(mSmartKeyOneClickRunnable);
    }
    //*/
    //add by wangshuoshuo for show toast when prepare to trun on flashlight with low power
    private int mLowBattery,mBatteryLevel;
    private boolean lowPowerDisableFlashlight = false;

    public synchronized boolean isLowPowerDisableFlashlight() {
        if (lowPowerDisableFlashlight) {
            return mBatteryLevel <= mLowBattery;
        }

        return false;
    }
    private BroadcastReceiver mHctBatteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction())) {
                mBatteryLevel = intent.getIntExtra("level", 0);
            }
        }
    };
    //end
    //add by fenghuan for disable F1 in powersaverlauncher 2019-0626
    private boolean isInpowersavelauncher() {
        int isIceMode = Settings.Global.getInt(mContext.getContentResolver(),"hct_icemode_state",0);
        if (Settings.Global.getInt(mContext.getContentResolver(), "powersave_launcher", 0) == 1 && mPowerManager.isPowerSaveMode()) {
            return true;
        }
        if(isIceMode == 1) {
            return true;
        }
        return false;
    }
    //end

    // HCT liuyi add for thermometer
    private boolean isThermometerActivity(){
        if("com.hct.thermometer".equals(getTopAppPackageName())){
            return true;
        }
        return false;
    }
    /* hct lishuo add begin */
    private long mKeyRemappingSendFakeKeyDownTime;
    void keyRemappingSendFakeKeyEvent(int action, int keyCode) {
        long eventTime = SystemClock.uptimeMillis();
        if (action == KeyEvent.ACTION_DOWN) {
            mKeyRemappingSendFakeKeyDownTime = eventTime;
        }

        KeyEvent keyEvent
                = new KeyEvent(mKeyRemappingSendFakeKeyDownTime, eventTime, action, keyCode, 0);
        InputManager inputManager = (InputManager) mContext.getSystemService(Context.INPUT_SERVICE);
        inputManager.injectInputEvent(keyEvent, InputManager.INJECT_INPUT_EVENT_MODE_ASYNC);
    }

    private boolean getUnderWaterState() {
        int underWaterEnable = Settings.Global.getInt(mContext.getContentResolver(), "under_water_value", 0);
        return underWaterEnable == 1 && "com.mediatek.camera".equals(getTopAppPackageName());
    }

    private String getTopApp() {
        ActivityManager am = (ActivityManager) mContext.getSystemService(Context.ACTIVITY_SERVICE);
        List<ActivityManager.RunningTaskInfo> runningTasks = am.getRunningTasks(1);
        String topActivity = "";
        if (runningTasks != null && !runningTasks.isEmpty()) {
            ActivityManager.RunningTaskInfo taskInfo = runningTasks.get(0);
            topActivity = taskInfo.topActivity.getClassName();
        }
        return topActivity;
    }

    String getTopAppPackageName() {
        ActivityManager am = (ActivityManager) mContext.getSystemService(Context.ACTIVITY_SERVICE);
        List<ActivityManager.RunningTaskInfo> runningTasks = am.getRunningTasks(1);
        String topActivityPackage = "";
        if (runningTasks != null && !runningTasks.isEmpty()) {
            ActivityManager.RunningTaskInfo taskInfo = runningTasks.get(0);
            topActivityPackage = taskInfo.topActivity.getPackageName();
        }
        return topActivityPackage;
    }
    /* hct lishuo add end */

    //hct.fangkou add for SOS start
    private Intent getEmergencyActionIntent() {
        Intent emergencyIntent = new Intent("com.android.systemui.action.LAUNCH_EMERGENCY");
        PackageManager pm = mContext.getPackageManager();
        List<ResolveInfo> emergencyActivities = pm.queryIntentActivities(emergencyIntent,
                PackageManager.MATCH_SYSTEM_ONLY);
        if (emergencyActivities == null || emergencyActivities.isEmpty()) {
            Log.e(TAG, "Couldn't find an app to process the emergency intent.");
            return null;
        }
        ResolveInfo resolveInfo = emergencyActivities.get(0);
        emergencyIntent.setComponent(new ComponentName(resolveInfo.activityInfo.packageName,
                resolveInfo.activityInfo.name));
        emergencyIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return emergencyIntent;
    }
    //hct.fangkou add for SOS end

    //hct-fangkou add for adaptation one soft two hardware start
    private String readScanerFlag() {
        String HCT_SCANER_FLAG = "/sys/devices/platform/hct_device/hct_scaner_flag";
        BufferedReader reader = null;
        String flagVaule = "2";
        try {
            reader = new BufferedReader(new FileReader(HCT_SCANER_FLAG), 10);
            flagVaule = reader.readLine();
            reader.close();
            Log.d(TAG,"flagVaule = "+flagVaule);
            return flagVaule;
        }catch (IOException e){
            e.printStackTrace();
        }finally {
            if(reader != null){
                try {
                    reader.close();
                } catch (IOException e1) {
                    e1.printStackTrace();
                }
            }
        }
        return flagVaule;
    }
    //hct-fangkou add for adaptation one soft two hardware end

    //hct.liuwenbo add modify bug 41239 start
    private void startTakeScreenshot() {
        mScreenshotRunnable.setScreenshotType(TAKE_SCREENSHOT_FULLSCREEN);
        mScreenshotRunnable.setScreenshotSource(SCREENSHOT_KEY_CHORD);
        mHandler.postDelayed(mScreenshotRunnable, getScreenshotChordLongPressDelay());
    }
    //hct.liuwenbo add modify bug 41239 end
    //hct liuyi add for dlscan
    private boolean isDlScanServiceRunning(){
        ActivityManager mActivityManager = (ActivityManager) mContext.getSystemService(Context.ACTIVITY_SERVICE);
        List<ActivityManager.RunningServiceInfo> list=mActivityManager.getRunningServices(100);
        for (int i = 0; i < list.size(); i++) {
            Log.d(TAG,"isScanServiceRunning = "+list.get(i).service.toString());
            if(list.get(i).service.toString().contains("com.dawn.java.ScanService")){
                return true;
            }
        }
        return false;
    }
    private boolean isDlScanPackageExist() {
        List<PackageInfo> installedPackageInfoList = mContext.getPackageManager().getInstalledPackages(PackageManager.MATCH_UNINSTALLED_PACKAGES);
        for (PackageInfo packageInfo: installedPackageInfoList) {
            Log.d(TAG,"isDlScanPackageExist = "+packageInfo.packageName);
            if ("com.dawn.java".equals(packageInfo.packageName)){
                return true;
            }
        }
        return false;
    }
    /*add by fenghuan for 静默安装sdcard路径的apk*/
    private void installApp(String filepath){
        Log.d(TAG,"installApp: filepath == "+filepath);
        //String cmd = "ip route add " + netmask + "/24 dev wlan0 proto kernel scope link src " + ipAddress + " table eth0\n";
        String cmd = "pm install -r " + filepath +"\n";
        try {
            Log.d(TAG, "writeShFile: cmd = "+cmd);
            File file = new File("/data/hctpminstall/"+"hctpminstall.sh");
            if (file.exists()) {
                Log.d(TAG,"writeShFile: == file.exist ");
                file.delete();
            }
            file.createNewFile();
            Log.d(TAG, "writeShFile: file file.createNewFile() == "+file.exists());
            file.setExecutable (true);
            final OutputStreamWriter out = new OutputStreamWriter(new FileOutputStream(file));
            if (new File("/system/bin/sh").exists()) {
                out.write("#!/system/bin/sh\n");
            }
            out.write(cmd);
            if (!cmd.endsWith("\n"))
                out.write("\n");
            out.write("setprop persist.sys.runpminstall 0 \n");//还原状态值
            /*用来确认运行结果的*/
            /*out.write("if [ $? -eq 0 ]; then \n");
            out.write("echo \"succeed\" \n");
            out.write("else \n");
            out.write("echo \"failed\" \n");
            out.write("fi \n");*/
            out.write("exit 0\n");
            out.flush();
            out.close();
            SystemProperties.set("persist.sys.runpminstall", "1");
        } catch (Exception e) {
            e.printStackTrace();
            Log.d(TAG, "writeShFile: error: " + e.getMessage());
        }
    }

    private String installpkgName = "";
    private BroadcastReceiver mHctPmInstallReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Log.d(TAG_HCT, "onReceive: mHctPmInstallReceiver ");
            if ("android.intent.action.SILENT_INSTALL_PACKAGE".equals(intent.getAction())) {
                String filepath = intent.getStringExtra("apkFilePath");
                String topPackage = getTopAppPackageName();
                installpkgName = intent.getStringExtra("packageName");
                Log.d(TAG_HCT, "onReceive: topPackage == "+topPackage);
                if(installpkgName == null){
                    Log.d(TAG_HCT, "onReceive: installpkgName ==null");
                    installpkgName = topPackage;
                }
                Boolean autostart = intent.getBooleanExtra("autostart",false);
                Log.d(TAG_HCT, "onReceive: filepath == "+filepath+"  installpkg == "+installpkgName+" autostart == "+autostart);
                installApp(filepath);
                if(autostart && installpkgName != null) {
                    mHandler.postDelayed(mOpenApkRunnable, 300);
                }
                /*if(installApp(installpkgName,filepath)&&autostart){
                    openApp(installpkgName);
                }*/
            }
        }
    };

    public void openApp(String packageName) {
        Log.i(TAG_HCT, "openApp packageName=" + packageName);
        mHandler.removeCallbacks(mOpenApkRunnable);
        Intent intent = mContext.getPackageManager().getLaunchIntentForPackage(packageName);
        if (intent != null) {
            Log.i(TAG_HCT, "openApp packageName=" + packageName);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            try {
                mContext.startActivity(intent);
            } catch (ActivityNotFoundException e) {
                // TODO: handle exception
                e.printStackTrace();
            }
        }
    }

    private Runnable mOpenApkRunnable = new Runnable(){
        @Override
        public void run() {
            Log.d(TAG_HCT, "run: open app count == ");
            if(SystemProperties.get("persist.sys.runpminstall").equals("0")) {
                openApp(installpkgName);
            }else{
                mHandler.postDelayed(mOpenApkRunnable,300);
            }
        }
    };
    /*add by fenghuan for 静默安装sdcard路径的apk end*/
}
