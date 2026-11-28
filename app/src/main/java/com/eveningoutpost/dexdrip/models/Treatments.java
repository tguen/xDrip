package com.eveningoutpost.dexdrip.models;

/**
 * Created by jamorham on 31/12/15.
 */

import android.provider.BaseColumns;

import androidx.annotation.Nullable;

import com.activeandroid.Model;
import com.activeandroid.annotation.Column;
import com.activeandroid.annotation.Table;
import com.activeandroid.query.Delete;
import com.activeandroid.query.Select;
import com.activeandroid.util.SQLiteUtils;
import com.eveningoutpost.dexdrip.g5model.DexSessionKeeper;
import com.eveningoutpost.dexdrip.models.UserError.Log;
import com.eveningoutpost.dexdrip.utilitymodels.Constants;
import com.google.gson.annotations.Expose;

import java.util.Date;
import java.util.List;
import java.util.UUID;

import lombok.val;

import static com.eveningoutpost.dexdrip.utilitymodels.Constants.MINUTE_IN_MS;

// TODO Switchable Carb models
// TODO Linear array timeline optimization

@Table(name = "Treatments", id = BaseColumns._ID)
public class Treatments extends Model {
    private static final String TAG = "jamorham " + Treatments.class.getSimpleName();

    public static final String SENSOR_START_EVENT_TYPE = "Sensor Start";
    public static final String SENSOR_STOP_EVENT_TYPE = "Sensor Stop";
    private static final String DEFAULT_EVENT_TYPE = "<none>";

    public final static String XDRIP_TAG = "xdrip";

    private static boolean patched = false;

    @Expose
    @Column(name = "timestamp", index = true)
    public long timestamp;
    @Expose
    @Column(name = "eventType")
    public String eventType;
    @Expose
    @Column(name = "enteredBy")
    public String enteredBy;
    @Expose
    @Column(name = "notes")
    public String notes;
    @Expose
    @Column(name = "uuid", unique = true, onUniqueConflicts = Column.ConflictAction.IGNORE)
    public String uuid;
    @Expose
    @Column(name = "carbs")
    public double carbs;
    @Expose
    @Column(name = "insulin")
    public double insulin;
    @Expose
    @Column(name = "insulinJSON")
    public String insulinJSON;
    @Expose
    @Column(name = "created_at")
    public String created_at;


    public Treatments()
    {
        eventType = DEFAULT_EVENT_TYPE;
        carbs = 0;
        insulin = 0;
        //setInsulinInjections(null);
    }

    // Note
    public static synchronized Treatments create_note(String note, long timestamp) {
        return create_note(note, timestamp, -1, null);
    }

    public static synchronized Treatments create_note(String note, long timestamp, double position, String suggested_uuid) {
        // TODO sanity check values
        Log.d(TAG, "Creating treatment note: " + note);

        if (timestamp == 0) {
            timestamp = new Date().getTime();
        }

        if ((note == null || (note.length() == 0))) {
            Log.i(TAG, "Empty treatment note - not saving");
            return null;
        }

        boolean is_new = false;
        // find treatment

        Treatments treatment = byTimestamp(timestamp, MINUTE_IN_MS * 5);
        // if unknown create
        if (treatment == null) {
            treatment = new Treatments();
            Log.d(TAG, "Creating new treatment entry for note");
            is_new = true;

            treatment.notes = note;
            treatment.timestamp = timestamp;
            treatment.created_at = DateUtil.toISOString(timestamp);
            treatment.uuid = suggested_uuid != null ? suggested_uuid : UUID.randomUUID().toString();

        } else {
            if (treatment.notes == null) treatment.notes = "";
            Log.d(TAG, "Found existing treatment for note: " + treatment.uuid + ((suggested_uuid != null) ? " vs suggested: " + suggested_uuid : "") + " distance:" + Long.toString(timestamp - treatment.timestamp) + " " + treatment.notes);
            if (treatment.notes.contains(note)) {
                Log.d(TAG, "Suggested note update already present - skipping");
                return null;
            }
            // append existing note or treatment
            if (treatment.notes.length() > 0) treatment.notes += " \u2192 ";
            treatment.notes += note;
            Log.d(TAG, "Final notes: " + treatment.notes);
        }
        //    if ((treatment.enteredBy == null) || (!treatment.enteredBy.contains(NightscoutUploader.VIA_NIGHTSCOUT_TAG))) {
        // tag it as from xdrip if it isn't being synced from nightscout right now to allow local updates to nightscout sourced notes
        if (suggested_uuid == null) {
            if (position > 0) {
                treatment.enteredBy = XDRIP_TAG + " pos:" + JoH.qs(position, 2);
            } else {
                treatment.enteredBy = XDRIP_TAG;
            }
        }

        treatment.save();

        pushTreatmentSync(treatment, is_new, suggested_uuid);
//        if (is_new) UndoRedo.addUndoTreatment(treatment.uuid);

        return treatment;
    }

    /**
     * Returns a newly created treatment entry in the database for Sensor Start,
     * and pushes the new treatment to followers.
     * @param timestamp is optional, defaults to right now
     * @param notes is optional
     */
    public static synchronized Treatments sensorStart(@Nullable Long timestamp, @Nullable String notes) {
        if (timestamp == null || timestamp == 0) {
            timestamp = new Date().getTime();
        }

        final Treatments treatment = new Treatments();
        treatment.enteredBy = XDRIP_TAG;
        treatment.eventType = SENSOR_START_EVENT_TYPE;
        treatment.created_at = DateUtil.toISOString(timestamp);
        treatment.timestamp = timestamp;
        treatment.uuid = UUID.randomUUID().toString();
        if (notes != null && notes.length() > 0) {
            treatment.notes = notes;
        }
        treatment.save();
        pushTreatmentSync(treatment);
        return treatment;
    }

    /**
     * Returns a newly created treatment entry in the database for Sensor Stop,
     * and pushes the new treatment to followers.
     * @param timestamp is optional, defaults to right now
     * @param notes is optional
     */
    public static synchronized Treatments sensorStop(@Nullable Long timestamp, @Nullable String notes) {
        if (timestamp == null || timestamp == 0) {
            timestamp = new Date().getTime();
        }

        final Treatments treatment = new Treatments();
        treatment.enteredBy = XDRIP_TAG;
        treatment.eventType = SENSOR_STOP_EVENT_TYPE;
        treatment.created_at = DateUtil.toISOString(timestamp);
        treatment.timestamp = timestamp;
        treatment.uuid = UUID.randomUUID().toString();
        if (notes != null && notes.length() > 0) {
            treatment.notes = notes;
        }
        treatment.save();
        pushTreatmentSync(treatment);
        return treatment;
    }

    public static void sensorStartIfNeeded() {

        // Create treatment entry in the database if the sensor was started by another
        // device (e.g. receiver) and not xDrip. If the sensor was started by
        // xDrip, then there will be a Sensor Start treatment already in the db.
        val lastSensorStart = Treatments.lastEventTypeFromXdrip(Treatments.SENSOR_START_EVENT_TYPE);

        // If there isn't an existing sensor start in the xDrip db, or the most recently tracked
        // sensor start was more than 15 minutes ago, then we assume the sensor was actually
        // started from a non-xDrip device and so we track it.
        if (lastSensorStart == null || JoH.msSince(lastSensorStart.timestamp) >= 15 * Constants.MINUTE_IN_MS) {
            UserError.Log.i(TAG, "Creating treatment for Sensor Start initiated by another device");
            Treatments.sensorStart(null, "Started by transmitter");
        } else {
            UserError.Log.i(TAG, "Not creating treatment for Sensor Start because one was created too recently: " + JoH.msSince(lastSensorStart.timestamp) + "ms ago");
        }
    }

    public static void sensorUpdateStartTimeIfNeeded() {
        val lastSensorStart = Treatments.lastEventTypeFromXdrip(Treatments.SENSOR_START_EVENT_TYPE);
        long localStartedAt = lastSensorStart.timestamp; // When the xDrip local session started
        long dexStartedAt = DexSessionKeeper.getStart(); // When the current session on the transmitter started
        if (dexStartedAt > 0 && !(dexStartedAt - localStartedAt < MINUTE_IN_MS * 5)) { // If the start time of the local session is more than 5 minutes older than the one on the transmitter
            Treatments.sensorStart(dexStartedAt, "Start time updated");
        }
    }

    private static void pushTreatmentSync(Treatments treatment) {
        pushTreatmentSync(treatment, true, null); // new entry by default
    }

    private static void pushTreatmentSync(final Treatments treatment, boolean is_new, String suggested_uuid) {
    }

    // This shouldn't be needed but it seems it is
    private static void fixUpTable() {
        if (patched) return;
        String[] patchup = {
                "CREATE TABLE Treatments (_id INTEGER PRIMARY KEY AUTOINCREMENT);",
                "ALTER TABLE Treatments ADD COLUMN timestamp INTEGER;",
                "ALTER TABLE Treatments ADD COLUMN uuid TEXT;",
                "ALTER TABLE Treatments ADD COLUMN eventType TEXT;",
                "ALTER TABLE Treatments ADD COLUMN enteredBy TEXT;",
                "ALTER TABLE Treatments ADD COLUMN notes TEXT;",
                "ALTER TABLE Treatments ADD COLUMN created_at TEXT;",
                "ALTER TABLE Treatments ADD COLUMN insulin REAL;",
                "ALTER TABLE Treatments ADD COLUMN insulinJSON TEXT;",
                "ALTER TABLE Treatments ADD COLUMN carbs REAL;",
                "CREATE INDEX index_Treatments_timestamp on Treatments(timestamp);",
                "CREATE UNIQUE INDEX index_Treatments_uuid on Treatments(uuid);"};

        for (String patch : patchup) {
            try {
                SQLiteUtils.execSql(patch);
                //Log.e(TAG, "Processed patch should not have succeeded!!: " + patch);
            } catch (Exception e) {
                // Log.d(TAG, "Patch: " + patch + " generated exception as it should: " + e.toString());
            }
        }
        patched = true;
    }

    public static Treatments last() {
        fixUpTable();
        return new Select()
                .from(Treatments.class)
                .orderBy("_ID desc")
                .executeSingle();
    }

    public static Treatments lastEventTypeFromXdrip(final String eventType) {
        fixUpTable();
        return new Select()
                .from(Treatments.class)
                .where("enteredBy LIKE '" + XDRIP_TAG + "%' and eventType = ?", eventType)
                .orderBy("_ID DESC")
                .executeSingle();       // TODO does the where clause order affect optimization ref database indexes?
    }

    public static List<Treatments> latest(int num) {
        try {
            return new Select()
                    .from(Treatments.class)
                    .orderBy("timestamp desc")
                    .limit(num)
                    .execute();
        } catch (android.database.sqlite.SQLiteException e) {
            fixUpTable();
            return null;
        }
    }

    public static Treatments byTimestamp(long timestamp, long plus_minus_millis) {
        if (plus_minus_millis > Integer.MAX_VALUE) {
            throw new RuntimeException("Treatment by TimeStamp out of range value: " + plus_minus_millis);
        }
        return byTimestamp(timestamp, (int) plus_minus_millis);
    }

    public static Treatments byTimestamp(long timestamp, int plus_minus_millis) {
        return new Select()
                .from(Treatments.class)
                .where("timestamp <= ? and timestamp >= ?", (timestamp + plus_minus_millis), (timestamp - plus_minus_millis)) // window
                .orderBy("abs(timestamp-" + Long.toString(timestamp) + ") asc")
                .executeSingle();
    }

    public static void cleanup(final int retention_days) {
        fixUpTable();
        new Delete()
                .from(Treatments.class)
                .where("timestamp < ?", JoH.tsl() - (retention_days * Constants.DAY_IN_MS))
                .execute();
    }

    public static List<Treatments> latestForGraph(final int number, final long startTime, final long endTime) {
        fixUpTable();
        return new Select()
                .from(Treatments.class)
                .where("timestamp >= ? and timestamp <= ?", startTime, endTime)
                .orderBy("timestamp asc")
                .limit(number)
                .execute();
    }

    public String getBestShortText() {
        if (!eventType.equals(DEFAULT_EVENT_TYPE)) {
            return eventType;
        } else {
                return noteHasContent() ? notes : "Treatment";
        }
    }

    public boolean noteOnly() {
        return noteHasContent();
    }

    public boolean hasContent() {
        return noteHasContent() || !isEventTypeDefault();
    }

    public boolean noteHasContent() {
        return notes != null && notes.length() > 0;
    }

    public boolean isEventTypeDefault() {
        return eventType == null || eventType.equalsIgnoreCase(DEFAULT_EVENT_TYPE);
    }
}
