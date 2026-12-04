package com.ivankruchkov.flipclock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.Calendar;

/** Планирует ежедневный будильник и отложенный сигнал («ещё N минут»). */
final class AlarmScheduler {

    static final String ACTION_ALARM = "com.ivankruchkov.flipclock.ALARM";

    private static final int CODE_DAILY = 0;
    private static final int CODE_SNOOZE = 1;

    private AlarmScheduler() {}

    /** Ставит (или снимает) ежедневный будильник согласно настройкам. */
    static void update(Context ctx) {
        SharedPreferences sp = Prefs.get(ctx);
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = pending(ctx, CODE_DAILY);

        if (!sp.getBoolean(Prefs.ALARM, false)) {
            am.cancel(pi);
            return;
        }

        int min = sp.getInt(Prefs.ALARM_MIN, 7 * 60);
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, min / 60);
        c.set(Calendar.MINUTE, min % 60);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() <= System.currentTimeMillis() + 1000) {
            c.add(Calendar.DAY_OF_YEAR, 1);
        }
        setAt(am, c.getTimeInMillis(), pi);
    }

    static void snooze(Context ctx, int minutes) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        setAt(am, System.currentTimeMillis() + minutes * 60L * 1000L, pending(ctx, CODE_SNOOZE));
    }

    static void cancelSnooze(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pending(ctx, CODE_SNOOZE));
    }

    private static void setAt(AlarmManager am, long when, PendingIntent pi) {
        if (Build.VERSION.SDK_INT >= 19) {
            am.setExact(AlarmManager.RTC_WAKEUP, when, pi);
        } else {
            am.set(AlarmManager.RTC_WAKEUP, when, pi);
        }
    }

    private static PendingIntent pending(Context ctx, int code) {
        Intent i = new Intent(ctx, AlarmReceiver.class);
        i.setAction(ACTION_ALARM);
        return PendingIntent.getBroadcast(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
