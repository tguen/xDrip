package com.eveningoutpost.dexdrip.utils;

import com.activeandroid.Configuration;
import com.eveningoutpost.dexdrip.xdrip;

import java.io.File;

/**
 * Save the SQL database to file.
 */
public class DatabaseUtil {

    public static long getDataBaseSizeInBytes() {
        try {
            final String databaseName = new Configuration.Builder(xdrip.getAppContext()).create().getDatabaseName();
            final File currentDB = xdrip.getAppContext().getDatabasePath(databaseName);
            return currentDB.length();
        } catch (Exception e) {
            return -1;
        }
    }

}
