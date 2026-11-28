package com.eveningoutpost.dexdrip.calibrations;

import com.eveningoutpost.dexdrip.models.BgReading;
import com.eveningoutpost.dexdrip.models.JoH;
import com.eveningoutpost.dexdrip.models.UserError;
import com.eveningoutpost.dexdrip.utilitymodels.Constants;
import com.google.gson.annotations.Expose;

/**
 * Created by jamorham on 04/10/2016.
 * <p>
 * The idea here is for a standard class format which you can
 * extend to implement your own pluggable calibration algorithms
 * <p>
 * See FixedSlopeExample or Datricsae for examples on doing this
 */

public abstract class CalibrationAbstract {

    private static final double HIGHEST_SANE_INTERCEPT = 39; // max value that intercept can be with positive slope

    /* Overridable methods */

    // boolean responses typically indicate if anything received and processed the call
    // null return values mean unsupported or invalid

    // get the calibration data (caching is handled internally)

    public synchronized CalibrationData getCalibrationData() {
        return getCalibrationData(JoH.tsl() + Constants.HOUR_IN_MS);
    }

    public synchronized CalibrationData getCalibrationData(long until) {
        // default no implementation
        return null;
    }


    // the name of the alg - should be v.similar to its class name

    public String getAlgorithmName() {
        // default no implementation
        return null;
    }


    // slower method but for ease of use when calculating a single value

    public double getGlucoseFromSensorValue(double raw) {
        final CalibrationData data = getCalibrationData();
        return getGlucoseFromSensorValue(raw, data);
    }


    // faster method when CalibrationData is passed - could be overridden for non-linear algs

    public double getGlucoseFromSensorValue(double raw, CalibrationData data) {
        if (data == null) return -1;
        if (!isCalibrationSane(data)) return -1;
        return raw * data.slope + data.intercept;
    }

    // faster method when CalibrationData is passed - could be overridden for non-linear algs

    public double getGlucoseFromBgReading(BgReading bgReading, CalibrationData data) {
        if (data == null) return -1;
        if (bgReading == null) return -1;
        if (!isCalibrationSane(data)) {
            recordSanityFailure(data);
            return -1;
        }
        // algorithm can override to decide whether or not to be using age_adjusted_raw
        return bgReading.age_adjusted_raw_value * data.slope + data.intercept;
    }

    public BgReading getBgReadingFromBgReading(BgReading bgReading, CalibrationData data) {
        if (data == null) return null;
        if (bgReading == null) return null;
        // do we need deep clone?
        final BgReading new_bg = (BgReading) JoH.cloneObject(bgReading);
        if (new_bg == null) return null;
        // algorithm can override to decide whether or not to be using age_adjusted_raw
        new_bg.calculated_value = getGlucoseFromBgReading(bgReading, data);
        new_bg.filtered_calculated_value = getGlucoseFromFilteredBgReading(bgReading, data);
        return new_bg;
    }

    public double getGlucoseFromFilteredBgReading(BgReading bgReading, CalibrationData data) {
        if (data == null) return -1;
        if (bgReading == null) return -1;
        if (!isCalibrationSane(data)) {
            recordSanityFailure(data);
            return -1;
        }
        // algorithm can override to decide whether or not to be using age_adjusted_raw
        return bgReading.ageAdjustedFiltered_fast() * data.slope + data.intercept;
    }

    // Check that intercept is less than the highest allowed value.
    // This does not cater for negative slopes but they are not used by any algorithm at this point.
    public boolean isCalibrationSane(final CalibrationData data) {
        return data != null && !(data.intercept > HIGHEST_SANE_INTERCEPT);
    }

    private void recordSanityFailure(final CalibrationData pcalibration) {
        if (JoH.pratelimit("best-sanity-failure", 600)) {
            UserError.Log.wtf(getAlgorithmName(), "Unable to produce data due to plugin failing sanity check: " + pcalibration.toS());
        }
    }

    // TODO there currently is no way to opt out of this sanity check and for performance reasons
    // TODO we have to be careful about how one is implemented if it is needed.
    public static double getHighestSaneIntercept() {
        return HIGHEST_SANE_INTERCEPT;
    }

    /* Data Exchange Class */

    // for returning data to xDrip

    public class CalibrationData {
        @Expose
        public double slope;
        @Expose
        public double intercept;
        @Expose
        public long created;

        public CalibrationData(double slope, double intercept) {
            this.slope = slope;
            this.intercept = intercept;
            this.created = JoH.tsl();
        }

        public String toS() {
            return JoH.defaultGsonInstance().toJson(this);
        }
    }
}
