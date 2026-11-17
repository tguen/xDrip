package com.eveningoutpost.dexdrip.importedlibraries.dexcom.records;

import com.eveningoutpost.dexdrip.importedlibraries.dexcom.Dex_Constants;

import java.util.Date;

// This code and this particular library are from the NightScout android uploader
// Check them out here: https://github.com/nightscout/android-uploader
// Some of this code may have been modified for use in this project

public class EGVRecord extends GenericTimestampRecord {

    private int bGValue;
    private int noise;
    private Dex_Constants.TREND_ARROW_VALUES trend;

    public EGVRecord(byte[] packet) {
        // system_time (UInt), display_time (UInt), glucose (UShort), trend_arrow (Byte), crc (UShort))
        super(packet);
    }

    public EGVRecord(int bGValue, Dex_Constants.TREND_ARROW_VALUES trend, Date displayTime, Date systemTime){
        super(displayTime, systemTime);
    }

    public String noiseValue() { return String.valueOf(noise); }
    public int getBGValue() {
        return bGValue;
    }

    public Dex_Constants.TREND_ARROW_VALUES getTrend() {
        return trend;
    }

}
