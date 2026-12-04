package com.ivankruchkov.flipclock;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;

/** Ключи и значения по умолчанию для всех настроек. */
final class Prefs {

    static final String NAME = "flipclock";

    static final String SECONDS = "show_seconds";   // boolean, false
    static final String DATE = "show_date";         // boolean, true
    static final String HOUR_MODE = "hour_mode";    // int: 0 системный, 1 = 12ч, 2 = 24ч
    static final String PALETTE = "palette";        // int, 0
    static final String SIZE = "size";              // int: 0 малый, 1 средний, 2 большой (2)
    static final String NIGHT = "night";            // boolean, true
    static final String NIGHT_START = "night_start";// минуты от полуночи, 23:00
    static final String NIGHT_END = "night_end";    // минуты от полуночи, 07:00
    static final String ALARM = "alarm";            // boolean, false
    static final String ALARM_MIN = "alarm_min";    // минуты от полуночи, 07:00
    static final String WEATHER = "weather";        // boolean, false
    static final String CITY = "city";              // String, ""
    static final String HINT = "hint_shown";        // boolean
    static final String STRETCH = "stretch";        // boolean, false: цифры вытянуты по вертикали
    static final String STRETCH_PCT = "stretch_pct";// int 100..200, 140: степень вытягивания, %

    private Prefs() {}

    static SharedPreferences get(Context c) {
        return c.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    static String fmt(int minutes) {
        return String.format(Locale.US, "%02d:%02d", minutes / 60, minutes % 60);
    }
}
