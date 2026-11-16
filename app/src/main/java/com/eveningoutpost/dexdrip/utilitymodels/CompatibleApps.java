package com.eveningoutpost.dexdrip.utilitymodels;

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import com.eveningoutpost.dexdrip.BuildConfig;
import com.eveningoutpost.dexdrip.R;
import com.eveningoutpost.dexdrip.models.JoH;
import com.eveningoutpost.dexdrip.xdrip;

import androidx.core.app.NotificationCompat;

import static com.eveningoutpost.dexdrip.xdrip.gs;


/**
 * Created by jamorham on 01/11/2017.
 *
 * Prompt helpfully about other compatible apps within the device ecosystem.
 *
 */

public class CompatibleApps {
    public final static String TAG = CompatibleApps.class.getSimpleName();


    public static void showNotification(String title, String content, PendingIntent yesIntent, PendingIntent noIntent, PendingIntent contentIntent, int notificationId) {

        final NotificationCompat.Builder mBuilder = new NotificationCompat.Builder(xdrip.getAppContext(), (String)null)
                .setSmallIcon(R.drawable.ic_action_communication_invert_colors_on)
                .setContentTitle(title)
                .setContentText(content)
                .setContentIntent(contentIntent)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .addAction(R.drawable.tick_icon_small, gs(R.string.yes), yesIntent)
                .addAction(android.R.drawable.ic_delete, gs(R.string.no), noIntent);

        final NotificationManager mNotifyMgr = (NotificationManager) xdrip.getAppContext().getSystemService(Context.NOTIFICATION_SERVICE);

        if (mNotifyMgr != null) {
            mNotifyMgr.notify(notificationId, XdripNotificationCompat.build(mBuilder));
        } else {
            JoH.static_toast_long("Cannot notify!");
        }
    }

    public static PendingIntent createActionIntent(int parent_id, int id, Feature action) {
        return PendingIntent.getBroadcast(xdrip.getAppContext(), id,
                new Intent(xdrip.getAppContext(), CompatibleApps.class)
                        .putExtra("action", action)
                        .putExtra("id", parent_id)
                        .putExtra("auth", BuildConfig.buildUUID),
                PendingIntent.FLAG_UPDATE_CURRENT);
    }

    public static PendingIntent createChoiceIntent(int parent_id, int id, Feature action, String title, String msg) {
        return PendingIntent.getBroadcast(xdrip.getAppContext(), id,
                new Intent(xdrip.getAppContext(), CompatibleApps.class)
                        .putExtra("action", Feature.CHOICE)
                        .putExtra("choice", action)
                        .putExtra("id", parent_id)
                        .putExtra("title", title)
                        .putExtra("msg", msg)
                        .putExtra("auth", BuildConfig.buildUUID),
                PendingIntent.FLAG_UPDATE_CURRENT);
    }


    public enum Feature {
        UNKNOWN,
        CHOICE,
        CANCEL,
        HARD_RESET_TRANSMITTER,
    }

}
