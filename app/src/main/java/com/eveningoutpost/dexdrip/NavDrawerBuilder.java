package com.eveningoutpost.dexdrip;

import android.content.Context;
import android.content.Intent;

import com.eveningoutpost.dexdrip.models.Calibration;
import com.eveningoutpost.dexdrip.models.Sensor;
import com.eveningoutpost.dexdrip.stats.StatsActivity;
import com.eveningoutpost.dexdrip.tables.BgReadingTable;
import com.eveningoutpost.dexdrip.utilitymodels.Experience;
import com.eveningoutpost.dexdrip.utils.DexCollectionType;
import com.eveningoutpost.dexdrip.utils.Preferences;

import java.util.ArrayList;
import java.util.List;


/**
 * Created by Emma Black on 11/5/14.
 */
public class NavDrawerBuilder {
    private List<Calibration> last_two_calibrations = Calibration.latestValid(2);
    private boolean is_active_sensor = Sensor.isActive();
    public final List<Intent> nav_drawer_intents = new ArrayList<>();
    public final List<String> nav_drawer_options = new ArrayList<>();


    public NavDrawerBuilder(final Context context) {
        add(context, R.string.home_screen, Home.class);
        add(context, R.string.bg_data_table, BgReadingTable.class);

        if ((is_active_sensor) && (last_two_calibrations != null) && (last_two_calibrations.size() > 0)) {
            add(context, R.string.calibration_graph, CalibrationGraph.class);
        }
//        add(context, R.string.calibration_data_table, CalibrationDataTable.class);

        final DexCollectionType collector = DexCollectionType.getDexCollectionType();
        if (!collector.isActive() && is_active_sensor) {
            add(context, R.string.add_calibration, AddCalibration.class);
        }
        if (Experience.gotData()) {
            add(context, R.string.snooze_alert, SnoozeActivity.class);
            add(context, R.string.statistics, StatsActivity.class);
            add(context, R.string.history, BGHistory.class);
        }
        add(context, R.string.system_status, MegaStatus.class);
        add(context, R.string.level_alerts, AlertList.class);
        add(context, R.string.event_logs, EventLogActivity.class);
        add(context, R.string.settings, Preferences.class);
    }

    private void add(Context c, int stringRes, Class<?> cls) {
        this.nav_drawer_options.add(c.getString(stringRes));
        this.nav_drawer_intents.add(new Intent(c, cls));
    }
}
