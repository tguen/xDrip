package com.eveningoutpost.dexdrip;

import android.annotation.SuppressLint;
import android.app.Application;
import android.content.Context;
import android.preference.PreferenceManager;
import android.util.Log;

import com.eveningoutpost.dexdrip.alert.Poller;
import com.eveningoutpost.dexdrip.calibrations.PluggableCalibration;
import com.eveningoutpost.dexdrip.models.AlertType;
import com.eveningoutpost.dexdrip.models.JoH;
import com.eveningoutpost.dexdrip.services.MissedReadingService;
import com.eveningoutpost.dexdrip.services.broadcastservice.BroadcastEntry;
import com.eveningoutpost.dexdrip.utilitymodels.BgGraphBuilder;
import com.eveningoutpost.dexdrip.utilitymodels.CollectionServiceStarter;
import com.eveningoutpost.dexdrip.utilitymodels.ColorCache;
import com.eveningoutpost.dexdrip.utilitymodels.IdempotentMigrations;
import com.eveningoutpost.dexdrip.utilitymodels.NotificationChannels;
import com.eveningoutpost.dexdrip.utilitymodels.PlusAsyncExecutor;
import com.eveningoutpost.dexdrip.utils.jobs.DailyJob;
import com.eveningoutpost.dexdrip.utils.jobs.XDripJobCreator;
import com.evernote.android.job.JobManager;

import net.danlew.android.joda.JodaTimeAndroid;

import androidx.annotation.StringRes;


/**
 * Created by Emma Black on 3/21/15.
 */

public class xdrip extends Application {

    private static final String TAG = "xdrip.java";
    @SuppressLint("StaticFieldLeak")
    private static volatile Context context;
    public static PlusAsyncExecutor executor;

    public static void setContext(final Context context) {
        if (context == null) return;
        if (xdrip.context == null) {
            xdrip.context = context.getApplicationContext();
        }
    }

    public static void setContextAlways(final Context context) {
        if (context == null) return;
        Log.d(TAG, "Set context: " + context.getResources().getConfiguration().getLocales().get(0).getLanguage()
                + " was: " + xdrip.context.getResources().getConfiguration().getLocales().get(0).getLanguage());
        xdrip.context = context;
    }


    @Override
    public void onCreate() {
        xdrip.context = getApplicationContext();
        super.onCreate();
        JodaTimeAndroid.init(this);
        executor = new PlusAsyncExecutor();

        PreferenceManager.setDefaultValues(this, R.xml.pref_general, true);
        PreferenceManager.setDefaultValues(this, R.xml.pref_data_sync, true);
        PreferenceManager.setDefaultValues(this, R.xml.pref_advanced_settings, true);
        PreferenceManager.setDefaultValues(this, R.xml.pref_notifications, true);
        PreferenceManager.setDefaultValues(this, R.xml.pref_data_source, true);
        PreferenceManager.setDefaultValues(this, R.xml.xdrip_plus_defaults, true);
        PreferenceManager.setDefaultValues(this, R.xml.xdrip_plus_prefs, true);
        ColorCache.setDefaultsLoaded();

        JoH.ratelimit("policy-never", 3600); // don't on first load
        new IdempotentMigrations(getApplicationContext()).performAll();

        JobManager.create(this).addJobCreator(new XDripJobCreator());
        DailyJob.schedule();

            MissedReadingService.delayedLaunch();
            AlertType.fromSettings(getApplicationContext());
            CollectionServiceStarter.restartCollectionServiceBackground();
            BroadcastEntry.initialStartIfEnabled();
        PluggableCalibration.invalidateCache();
        Poller.init();
        BgGraphBuilder.setLogging();
        NotificationChannels.setupAllChannels(); // Create all notification channels that do not need to be created dynamically
    }


    public static Context getAppContext() {
        return xdrip.context;
    }

    public static String gs(@StringRes final int id) {
        return getAppContext().getString(id);
    }

    public static String gs(@StringRes final int id, String... args) {
        return getAppContext().getString(id, (Object[]) args);
    }

}
