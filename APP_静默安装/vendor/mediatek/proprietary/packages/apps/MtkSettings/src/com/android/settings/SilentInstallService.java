package com.android.settings;

import android.app.IntentService;
import android.content.Intent;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;

public class SilentInstallService extends IntentService {
    /**
     * Creates an IntentService.  Invoked by your subclass's constructor.
     *
     * @param name Used to name the worker thread, important only for debugging.
     */

	public SilentInstallService() {
        super("SilentInstallService");
    }

    public SilentInstallService(String name) {
        super(name);
    }

    @Override
    protected void onHandleIntent(Intent intent) {
		Context context = getApplicationContext();
        SharedPreferences sharedPreferences = context.getSharedPreferences("first_install", 0);
        if(!sharedPreferences.getBoolean("isfirst",true)){
            return;
        }
        Installer insObj = Installer.getInstance();
        File dir = new File("/system/install/apk/");
        if(dir.exists()){
            File[] files = dir.listFiles();
            for(File file:files){
				if(file.isFile() && file.getName().endsWith(".apk.1")){
					android.util.Log.i("SilentInstallService","=======>"+file.getAbsolutePath());
					try {
						insObj.silentInstall(this, file.getAbsolutePath(),false);
						Thread.sleep(5000);
					} catch (Exception e) {
						android.util.Log.e("SilentInstallService","SilentInstall exception is"+file.getAbsolutePath(),e);
					}
				}
            }
			sharedPreferences.edit().putBoolean("isfirst",false).apply();
        }else{
            android.util.Log.e("SilentInstallService","not find silentInstallApps files");
        }
    }
}
