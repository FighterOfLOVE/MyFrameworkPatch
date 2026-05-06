package com.android.settings;

import java.io.IOException;
import java.io.InputStream;
import android.content.Context;
import android.content.Intent;
import android.os.Process;
import android.util.Log;
import android.content.pm.IPackageInstallerCallback;
import android.content.pm.PackageManager;
import java.io.File;
import android.net.Uri;
import android.os.RemoteException;
import android.os.AsyncTask;
import java.io.FileInputStream;
import java.io.OutputStream;
import android.app.PendingIntent;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageInstaller.SessionInfo;
import android.content.pm.PackageParser;
import android.content.pm.ApplicationInfo;
import android.app.ActivityThread;

public class Installer {
	private Context mContext;
	private static Installer mInstaller = null;

	private static String TAG = "fytest";

	private int mSessionId = -1;
	private static final int GENERATE_NEW_ID = Integer.MIN_VALUE;

	private int mInstallId = Integer.MIN_VALUE;
	private static Uri mPackageURI;
	private static final String BROADCAST_ACTION = "com.android.packageinstaller.ACTION_INSTALL_COMMIT";
	private static final String EXTRA_ID = "EventResultPersister.EXTRA_ID";

	private int mCounter;
	private final Object mLock = new Object();

	private boolean mOpenWhenInstalled;

	public ApplicationInfo mAppInfo;

	private Installer() {
	}

	public static Installer getInstance() {

		if (mInstaller == null) {
			mInstaller = new Installer();
		}
		return mInstaller;
	}

	/*****************************
	 * install start
	 **************************************/
	private boolean createSeesionId() {
		boolean result = true;

		PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(
				PackageInstaller.SessionParams.MODE_FULL_INSTALL);
		params.setOriginatingUid(Process.myUid());
        params.setInstallAsInstantApp(false);
        params.setInstallReason(PackageManager.INSTALL_REASON_USER);
		File file = new File(mPackageURI.getPath());
		try {
			PackageParser.PackageLite pkg = PackageParser.parsePackageLite(file, 0);
			params.setAppPackageName(pkg.packageName);
			params.setInstallLocation(pkg.installLocation);
			params.setSize(file.length());
			// params.setSize( PackageHelper.calculateInstalledSize(pkg, false,
			// params.abiOverride));
		} catch (PackageParser.PackageParserException e) {
			Log.e(TAG, "Cannot parse package " + file + ". Assuming defaults.");
			Log.e(TAG, "Cannot calculate installed size " + file + ". Try only apk size.");
			params.setSize(file.length());
		}

		synchronized (mLock) {
			mCounter = GENERATE_NEW_ID + 1;
			if (mCounter == Integer.MAX_VALUE) {
				try {
					throw new Exception();
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
			mCounter++;
			mInstallId = mCounter - 1;
		}

		try {
			mSessionId = mContext.getPackageManager().getPackageInstaller().createSession(params); // get
																									// PackageInstaller
		} catch (IOException e) {
			result = false;
		}
		return result;

	}

	class InstallingAsyncTask extends AsyncTask<Void, Void, PackageInstaller.Session> {
		volatile boolean isDone;

		@Override
		protected PackageInstaller.Session doInBackground(Void... params) {
			PackageInstaller.Session session;
			try {
				session = mContext.getPackageManager().getPackageInstaller().openSession(mSessionId);
			} catch (IOException e) {
				return null;
			}
			session.setStagingProgress(0);
			try {
				File file = new File(mPackageURI.getPath());

				try (InputStream in = new FileInputStream(file)) {
					long sizeBytes = file.length();
					try (OutputStream out = session.openWrite("PackageInstaller", 0, sizeBytes)) {
						byte[] buffer = new byte[1024 * 1024];
						while (true) {
							int numRead = in.read(buffer);
							if (numRead == -1) {
								session.fsync(out);
								break;
							}
							out.write(buffer, 0, numRead);
							if (sizeBytes > 0) {
								float fraction = ((float) numRead / (float) sizeBytes);
								session.addProgress(fraction);
							}
						}
					}
				}

				return session;
			} catch (IOException | SecurityException e) {
				Log.e(TAG, "Could not write package", e);
				session.close();
				return null;
			} finally {
			}
		}

		@Override
		protected void onPostExecute(PackageInstaller.Session session) {
			if (session != null) {
				Intent broadcastIntent = new Intent(BROADCAST_ACTION);
				broadcastIntent.setFlags(Intent.FLAG_RECEIVER_FOREGROUND);
				broadcastIntent.setPackage(mContext.getPackageManager().getPermissionControllerPackageName());
				// broadcastIntent.putExtra(EventResultPersister.EXTRA_ID, mInstallId);
				broadcastIntent.putExtra(EXTRA_ID, mInstallId);
				PendingIntent pendingIntent = PendingIntent.getBroadcast(mContext, mInstallId, broadcastIntent,
						PendingIntent.FLAG_IMMUTABLE);
				session.commit(pendingIntent.getIntentSender());
			}
		}

	}

	public void silentInstall(Context context, String fileName, boolean openWhenInstalled) {
		mContext = context;
		mOpenWhenInstalled = openWhenInstalled;
		File file = new File(fileName);
		android.util.Log.e("SilentInstallService","silentInstall...start...");
		if (!file.exists())
			return;
		final IPackageInstallerCallback sessionCallbackDelegate = new IPackageInstallerCallback.Stub() {
			String pkgName = null;
			@Override
			public void onSessionCreated(int sessionId) {
				SessionInfo ss = null;
				try {
					ss = ActivityThread.getPackageManager().getPackageInstaller().getSessionInfo(sessionId);
				} catch (RemoteException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
				if(ss != null)
					pkgName = ss.appPackageName;
			}

			@Override
			public void onSessionBadgingChanged(int sessionId) {
			}

			@Override
			public void onSessionActiveChanged(int sessionId, boolean active) {
			}

			@Override
			public void onSessionProgressChanged(int sessionId, float progress) {
			}

			@Override
			public void onSessionFinished(int sessionId, boolean success) {
				Log.d(TAG, "onSessionFinished=" + success + ",,pkgName=" + pkgName);
				
				try {
					if (success && mOpenWhenInstalled) { 
						Intent intent = mContext.getPackageManager().getLaunchIntentForPackage(pkgName);
						mContext.startActivity(intent);
					} 
					ActivityThread.getPackageManager().getPackageInstaller().unregisterCallback(this);
				} catch (RemoteException e) {
					Log.d(TAG, "registerCallback filed");
				}

			}
		};
		try {
			ActivityThread.getPackageManager().getPackageInstaller().registerCallback(sessionCallbackDelegate,
					android.os.Process.myUserHandle().getIdentifier()); // get IPackageInstaller
		} catch (RemoteException e) {
			Log.d(TAG, "registerCallback filed");
		}
		mPackageURI = Uri.fromFile(file);
		if (!createSeesionId()) {
			return;
		}
		Log.d(TAG, "silentInstall start");
		new InstallingAsyncTask().execute();
	}
}
