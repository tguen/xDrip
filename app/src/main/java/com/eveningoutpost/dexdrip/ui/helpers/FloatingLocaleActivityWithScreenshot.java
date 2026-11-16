package com.eveningoutpost.dexdrip.ui.helpers;

import android.content.Context;

import com.eveningoutpost.dexdrip.utils.ActivityWithMenu;
import com.eveningoutpost.dexdrip.xdrip;

import java.util.Locale;


/**
 * JamOrHam
 */
public abstract class FloatingLocaleActivityWithScreenshot extends ActivityWithMenu {

    public static final String FORCE_ACTIVITY_LANGUAGE = "FORCE_ACTIVITY_LANGUAGE";
    public static final String SCREENSHOT_AND_EXIT = "SCREENSHOT_AND_EXIT";

    public static volatile String localeString = null;
    private Locale locale;


    private Context specialContext;

    private Context oldContext;

    @Override
    protected void attachBaseContext(Context newBase) {
        if (localeString != null) {
            locale = new Locale(localeString);
            specialContext = LocaleHelper.setLocale(newBase, locale);
            super.attachBaseContext(specialContext);
        } else {
            super.attachBaseContext(newBase);
        }
    }

    @Override
    protected void onResume() {
        if (localeString != null) {
            oldContext = xdrip.getAppContext();
            xdrip.setContextAlways(specialContext);
        }
        super.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (localeString != null) {
            xdrip.setContextAlways(oldContext);
        }
    }

    @Override
    protected void onDestroy() {
        localeString = null;
        super.onDestroy();
    }

}
