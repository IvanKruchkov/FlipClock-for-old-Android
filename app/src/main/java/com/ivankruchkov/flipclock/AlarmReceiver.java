package com.ivankruchkov.flipclock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Срабатывает в момент будильника: ставит следующий на завтра и открывает экран звонка. */
public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        // Следующий ежедневный будильник (время уже прошло, поэтому перенесётся на завтра)
        AlarmScheduler.update(context);

        Intent i = new Intent(context, AlarmActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        context.startActivity(i);
    }
}
