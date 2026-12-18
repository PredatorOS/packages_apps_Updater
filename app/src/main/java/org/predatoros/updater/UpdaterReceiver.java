/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */
package org.predatoros.updater;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.PowerManager;

import androidx.preference.PreferenceManager;

import org.predatoros.updater.controller.UpdaterService;
import org.predatoros.updater.deviceinfo.DeviceInfoUtils;
import org.predatoros.updater.misc.Constants;
import org.predatoros.updater.misc.Utils;
import org.predatoros.updater.updatescheck.UpdatesCheckWorker;

public class UpdaterReceiver extends BroadcastReceiver {

    public static final String ACTION_INSTALL_REBOOT =
            "org.predatoros.updater.action.INSTALL_REBOOT";
    public static final String ACTION_BACKGROUND_CHECK =
            "org.predatoros.updater.action.BACKGROUND_CHECK";

    private static boolean isUpdateSuccessful(Context context) {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);

        long buildTimestamp = DeviceInfoUtils.getBuildDateTimestamp();
        long lastBuildTimestamp = preferences.getLong(Constants.PREF_INSTALL_OLD_TIMESTAMP, -1);
        // We can't easily detect failed re-installations.
        boolean isReinstall = preferences.getBoolean(Constants.PREF_INSTALL_AGAIN, false);

        return isReinstall || buildTimestamp != lastBuildTimestamp;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ACTION_INSTALL_REBOOT.equals(intent.getAction())) {
            PowerManager pm = context.getSystemService(PowerManager.class);
            pm.reboot(null);
        } else if (ACTION_BACKGROUND_CHECK.equals(intent.getAction())) {
            PendingResult pendingResult = goAsync();
            UpdatesCheckWorker.runDirectBackgroundCheck(context, pendingResult::finish);
        } else if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            Utils.removeUncryptFiles(Utils.getDownloadPath(context));

            SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(context);
            String downloadId = pref.getString(Constants.PREF_NEEDS_REBOOT_ID, null);
            pref.edit().remove(Constants.PREF_NEEDS_REBOOT_ID).apply();

            if (downloadId != null && isUpdateSuccessful(context)) {
                Intent cleanupIntent = new Intent(context, UpdaterService.class);
                cleanupIntent.setAction(UpdaterService.ACTION_POST_REBOOT_CLEANUP);
                cleanupIntent.putExtra(UpdaterService.EXTRA_DOWNLOAD_ID, downloadId);
                context.startService(cleanupIntent);
            }

            if (!pref.getBoolean(Constants.PREF_INSTALL_NOTIFIED, false)
                    && !isUpdateSuccessful(context)) {
                pref.edit().putBoolean(Constants.PREF_INSTALL_NOTIFIED, true).apply();
                long installTimestamp = pref.getLong(Constants.PREF_INSTALL_NEW_TIMESTAMP, 0);
                ((UpdaterApplication) context.getApplicationContext()).getNotificationHelper()
                        .showUpdateFailedNotification(installTimestamp);
            }

            PendingResult pendingResult = goAsync();
            UpdatesCheckWorker.scheduleOnBoot(context, pendingResult::finish);
        }
    }
}
