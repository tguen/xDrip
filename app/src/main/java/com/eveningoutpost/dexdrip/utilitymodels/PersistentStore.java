package com.eveningoutpost.dexdrip.utilitymodels;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;

import com.eveningoutpost.dexdrip.models.JoH;
import com.eveningoutpost.dexdrip.xdrip;

import java.util.LinkedList;
import java.util.Map;
import java.util.Set;

import lombok.val;

/**
 * Created by jamorham on 23/09/2016.
 * <p>
 * This is for internal data which is never backed up,
 * separate file means it doesn't clutter prefs
 * we can afford to lose it, it is for internal states
 * and is alternative to static variables which get
 * flushed when classes are destroyed by garbage collection
 * <p>
 * It is suitable for cache type variables where losing
 * state will cause problems. Obviously it will be slower than
 * pure in-memory state variables.
 */


public class PersistentStore {

    private static final String DATA_STORE_INTERNAL = "persist_internal_store";
    private static SharedPreferences prefs;
    private static final boolean d = false; // debug flag

    public static String getString(final String name) {
        return prefs.getString(name, "");
    }
    
    public static String getString(final String name, String defaultValue) {
        return prefs.getString(name, defaultValue);
    }
    
    public static boolean removeItem(final String pref) {
        if (prefs != null) {
            prefs.edit().remove(pref).apply();
            return true;
        }
        return false;
    }

    static {
        try {
            prefs = xdrip.getAppContext()
                    .getSharedPreferences(DATA_STORE_INTERNAL, Context.MODE_PRIVATE);
        } catch (NullPointerException e) {
            android.util.Log.e("PersistentStore", "Failed to get context on init!!! nothing will work");
        }
    }

    public static void setString(final String name, String value) {
        prefs.edit().putString(name, value).apply();
    }

    public static byte[] getBytes(String name) {
        return JoH.base64decodeBytes(getString(name));
    }

    public static byte getByte(String name) {
        return (byte)getLong(name);
    }

    public static void setBytes(String name, byte[] value) {
        setString(name, JoH.base64encodeBytes(value));
    }

    public static void setByte(String name, byte value) {
        setLong(name, value);
    }

    public static long getLong(String name) {
        return prefs.getLong(name, 0);
    }

    public static void setLong(String name, long value) {
        prefs.edit().putLong(name, value).apply();
    }

    public static void setDouble(String name, double value) {
        setLong(name, Double.doubleToRawLongBits(value));
    }

    public static double getDouble(String name) {
        return Double.longBitsToDouble(getLong(name));
    }

    public static boolean getBoolean(String name) {
        return prefs.getBoolean(name, false);
    }

    public static boolean getBoolean(String name, boolean value) {
        return prefs.getBoolean(name, value);
    }

    public static void setBoolean(String name, boolean value) {
        prefs.edit().putBoolean(name, value).apply();
    }

    public static long incrementLong(String name) {
        final long val = getLong(name) + 1;
        setLong(name, val);
        return val;
    }

    @SuppressLint("ApplySharedPref")
    public static void commit() {
        prefs.edit().commit();
    }

    public static void cleanupOld(final String prefix) {
        if (prefix == null) return;
        val erase = new LinkedList<String>();
        Set<? extends Map.Entry<String, ?>> set = prefs.getAll().entrySet();
        for (Map.Entry<String, ?> i : set) {
            if (i.getKey().startsWith(prefix)) {
                erase.add(i.getKey());
            }
        }
        for (val i : erase) {
            System.out.println("Erasing: " + i);
            removeItem(i);
        }
    }

}
