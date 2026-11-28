package com.eveningoutpost.dexdrip.utilitymodels;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioAttributes;

import com.eveningoutpost.dexdrip.R;
import com.eveningoutpost.dexdrip.xdrip;

import java.util.HashMap;
import java.util.Set;

/**
 * Created by jwoglom on 10/15/2017.
 * <p>
 * Contains setup for creation of notification channels, and constants for
 * channelId values used when creating notifications.
 * <p>
 * modified for dynamic channels by jamorham
 */

public class NotificationChannels {
    public static final String TAG = NotificationChannels.class.getSimpleName();
    private static HashMap<String, String> map;

    public static final String BG_ALERT_CHANNEL = "bgAlertChannel";
    public static final String ONGOING_CHANNEL = "ongoingChannel";
    public static final String GENERAL_CHANNEL = "generalChannel"; // This should be used for all existing notifications that have null for their channel.
    public static final String OTHER_ALERTS_CHANNEL = "otherAlertsChannel"; // This is the channel for all Other alerts.

    // get a localized string for each channel / group name
    public static String getString(String id) {
        if (map == null) initialize_name_map();
        if (!map.containsKey(id)) return id;
        return map.get(id);
    }

    // create string lookup map singleton
    private static synchronized void initialize_name_map() {
        if (map != null) return;
        map = new HashMap<>();
        map.put(BG_ALERT_CHANNEL, xdrip.getAppContext().getString(R.string.glucose_level_notifications));
        map.put(ONGOING_CHANNEL, xdrip.getAppContext().getString(R.string.ongoing_notification));
        map.put(GENERAL_CHANNEL, xdrip.getAppContext().getString(R.string.general_notifications));
        map.put(OTHER_ALERTS_CHANNEL, xdrip.getAppContext().getString(R.string.other_alert_notifications));
    }


    private static NotificationManager getNotifManager() {
        return (NotificationManager) xdrip.getAppContext().getSystemService(Context.NOTIFICATION_SERVICE);
    }

    public static NotificationChannel getChan(Notification.Builder wip) {
        /*
        This method should only be used for the ongoing notification.
        No alert should use this method.
         */
        final String id = ONGOING_CHANNEL;
        final int importance = NotificationManager.IMPORTANCE_LOW;

        // Simplify: Create the channel directly using the static ID
        final NotificationChannel channel = new NotificationChannel(
                id,
                getBaseDisplayName(id),
                importance);

        // Ongoing service should always be silent and not vibrate
        channel.setSound(null, null);
        channel.enableVibration(false);
        channel.setShowBadge(false);

        getNotifManager().createNotificationChannel(channel); // This is where we dynamically create the ongoing notification channel.
        return channel;
    }

    private static String getBaseDisplayName(String channelId) {
        return getString(channelId);
    }

    private static void setupChannel(String id, String name, int importance, int lightColor, boolean useVibration, long[] vibratePattern, boolean showBadge) {
        AudioAttributes attr = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_UNKNOWN).build();
        NotificationChannel chan = new NotificationChannel(id, name, importance);
        chan.setSound(null, attr);
        chan.setShowBadge(showBadge);
        if (lightColor != 0) {
            chan.enableLights(true);
            chan.setLightColor(lightColor);
        }
        chan.enableVibration(useVibration);
        if (useVibration && vibratePattern != null) {
            chan.setVibrationPattern(vibratePattern);
        }
        getNotifManager().createNotificationChannel(chan);
    }


    /**
     * Creates required notification channels and cleans up legacy ones.
     */
    public static void setupAllChannels() {
        // Create the required notification channels that do not need to be created dynamically
        // The ongoing channel is the only channel that we create dynamically. Otherwise, the ongoing notification will be grouped with the other notifications (alerts)!
        setupChannel(BG_ALERT_CHANNEL, getString(BG_ALERT_CHANNEL), NotificationManager.IMPORTANCE_HIGH, 0xffff0000, false, null, true);
        setupChannel(OTHER_ALERTS_CHANNEL, getString(OTHER_ALERTS_CHANNEL), NotificationManager.IMPORTANCE_HIGH, 0xffffbf00, false, null, true);
        setupChannel(GENERAL_CHANNEL, getString(GENERAL_CHANNEL), NotificationManager.IMPORTANCE_DEFAULT, 0xff00ff00, false, null, true);

        // Delete legacy or zombie channels that are no longer part of our map
        cleanupOldChannels();
    }

    private static void cleanupOldChannels() {
        if (map == null) initialize_name_map();

        final NotificationManager manager = getNotifManager();
        if (manager == null) return;

        final Set<String> activeIds = map.keySet();

        for (NotificationChannel channel : manager.getNotificationChannels()) {
            if (!activeIds.contains(channel.getId())) {
                manager.deleteNotificationChannel(channel.getId());
            }
        }
    }

}
