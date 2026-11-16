package com.eveningoutpost.dexdrip.utils;

import com.eveningoutpost.dexdrip.services.Ob1G5CollectionService;
import com.eveningoutpost.dexdrip.utilitymodels.Pref;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

import lombok.Getter;

import static com.eveningoutpost.dexdrip.g5model.Ob1G5StateMachine.shortTxId;
import static com.eveningoutpost.dexdrip.utilitymodels.Constants.MINUTE_IN_MS;


/**
 * Created by andy on 01/06/16.
 */
public enum DexCollectionType {
    None(""),
    Disabled("Disabled"),
    DexcomG5("DexcomG5"),
    DexcomG6("DexcomG6"), // currently pseudo,
    ;

    @Getter
    String internalName;
    private static final Map<String, DexCollectionType> mapToInternalName;
    private static final HashSet<DexCollectionType> usesBluetooth = new HashSet<>();
    private static final HashSet<DexCollectionType> usesFiltered = new HashSet<>();
    private static final HashSet<DexCollectionType> isNull = new HashSet<>();
    private static final HashSet<DexCollectionType> usesDexcomRaw = new HashSet<>();
    private static final HashSet<DexCollectionType> isDexcom = new HashSet<>();

    public static final String DEX_COLLECTION_METHOD = "dex_collection_method";

    public static boolean does_have_filtered = false; // TODO this could get messy with GC


    static {
        mapToInternalName = new HashMap<>();

        for (DexCollectionType dct : values()) {
            mapToInternalName.put(dct.internalName, dct);
        }

        Collections.addAll(isNull, Disabled); // Collectors that cannot start/stop sensor or submit calibration
        Collections.addAll(usesBluetooth, DexcomG5);
        Collections.addAll(usesFiltered, DexcomG5); // Bluetooth and Wifi+Bluetooth need dynamic mode
        Collections.addAll(usesDexcomRaw, DexcomG5);
        Collections.addAll(isDexcom, DexcomG5, DexcomG6);
    }


    DexCollectionType(String name) {
        this.internalName = name;
    }


    public static DexCollectionType getType(String dexCollectionType) {

        if (mapToInternalName.containsKey(dexCollectionType))
            return mapToInternalName.get(dexCollectionType);
        else
            return None;
    }

    public static DexCollectionType getDexCollectionType() {
        return getType(Pref.getString(DEX_COLLECTION_METHOD, ""));
    }

    public static void setDexCollectionType(DexCollectionType t) {
        Pref.setString(DEX_COLLECTION_METHOD, t.internalName);
    }

    public static boolean isG7() {
        return DexCollectionType.getBestCollectorHardwareName().equals("G7");
    }

    public static boolean isDexcom(DexCollectionType t) {
        return t != null && (t.equals(DexcomG5) || t.equals(DexcomG6));
    }

    public static boolean hasBluetooth() {
        return usesBluetooth.contains(getDexCollectionType());
    }

    public static boolean hasDexcomRaw() {
        return hasDexcomRaw(getDexCollectionType());
    }

    public static boolean usesClassicTransmitterBattery() {
        return false;
    }

    public static boolean hasDexcomRaw(DexCollectionType type) {
        return usesDexcomRaw.contains(type);
    }

    public static boolean isFlakey() {
        return getDexCollectionType() == DexCollectionType.DexcomG5;
    }

    public static boolean hasFiltered() {
        return does_have_filtered || usesFiltered.contains(getDexCollectionType());
    }

    public static Class<?> getCollectorServiceClass() {
        return getCollectorServiceClass(getDexCollectionType());
    }

    public static Class<?> getCollectorServiceClass(final DexCollectionType type) {
        switch (type) {
            case DexcomG5:
                    return Ob1G5CollectionService.class;
            default:
                return null;
        }
    }

    // using reflection to access static methods, could cache if needed maybe

    public static Boolean getServiceRunningState() {
        final Boolean result = getPhoneServiceRunningState();
        // if phone running don't bother checking wear
        if ((result != null) && result) return true;
        return getWatchServiceRunningState();
    }

    public static Boolean getPhoneServiceRunningState() {
        try {
            // TODO handle wear collection
            final Method method = getCollectorServiceClass().getMethod("isRunning");
            return (Boolean) method.invoke(null);
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean getLocalServiceCollectingState() {
        try {
            final Method method = getCollectorServiceClass().getMethod("isCollecting");
            return (boolean) method.invoke(null);
        } catch (Exception e) {
            return false; // default to not blocking a restart
        }
    }


    public static Boolean getWatchServiceRunningState() {
        return false;
    }

    public static String getBestCollectorHardwareName() {
        final DexCollectionType dct = getDexCollectionType();
        switch (dct) {
            case DexcomG5:
            case DexcomG6:
                if (Ob1G5CollectionService.usingNativeMode()) {
                    return Ob1G5CollectionService.usingG6() ? (shortTxId() ? "G7" : "G6 Native") : "G5 Native";
                }
                return dct.name();
            default:
                return dct.name();
        }
    }

    public static String getBestBridgeBatteryPercentString() {
            return "";
    }

    public boolean isActive() {
        return isNull.contains(this);
    }

    public long getSamplePeriod() {
        return getCollectorSamplePeriod(this);
    }

    public static long getCollectorSamplePeriod(final DexCollectionType type) {
        return 5*MINUTE_IN_MS;
    }

    public static long getCurrentSamplePeriod() {
        return getDexCollectionType().getSamplePeriod();
    }

    public static long getCurrentDeduplicationPeriod() {
        final long period = getDexCollectionType().getSamplePeriod();
        return period - (period / 6); // TODO this needs more validation
    }

}
