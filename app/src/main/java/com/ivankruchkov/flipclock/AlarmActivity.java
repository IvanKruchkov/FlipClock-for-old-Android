package com.ivankruchkov.flipclock;

import android.app.Activity;
import android.graphics.Color;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;

/** Экран звонка будильника: сигнал, вибрация, кнопки «Стоп» и «Ещё 10 минут». */
public class AlarmActivity extends Activity {

    private static final int SNOOZE_MIN = 10;
    private static final long AUTO_STOP_MS = 5 * 60 * 1000L;

    private MediaPlayer player;
    private Vibrator vibrator;
    private final Handler handler = new Handler();
    private final Runnable autoStop = new Runnable() {
        @Override
        public void run() {
            finish();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.BLACK);
        int pad = dp(24);
        root.setPadding(pad, pad, pad, pad);

        Calendar c = Calendar.getInstance();
        TextView time = new TextView(this);
        time.setText(Prefs.fmt(c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)));
        time.setTextColor(Color.WHITE);
        time.setTextSize(88);
        time.setGravity(Gravity.CENTER);
        root.addView(time);

        TextView title = new TextView(this);
        title.setText("Будильник");
        title.setTextColor(0xFF909090);
        title.setTextSize(24);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        Button snooze = new Button(this);
        snooze.setText("Ещё " + SNOOZE_MIN + " минут");
        snooze.setTextSize(24);
        snooze.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AlarmScheduler.snooze(AlarmActivity.this, SNOOZE_MIN);
                finish();
            }
        });
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(dp(320), dp(72));
        lp1.topMargin = dp(32);
        root.addView(snooze, lp1);

        Button stop = new Button(this);
        stop.setText("Стоп");
        stop.setTextSize(24);
        stop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AlarmScheduler.cancelSnooze(AlarmActivity.this);
                finish();
            }
        });
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(dp(320), dp(72));
        lp2.topMargin = dp(16);
        root.addView(stop, lp2);

        setContentView(root);

        startSound();
        startVibration();
        handler.postDelayed(autoStop, AUTO_STOP_MS);
    }

    private void startSound() {
        try {
            Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (uri == null) {
                uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            }
            if (uri == null) return;
            player = new MediaPlayer();
            player.setDataSource(this, uri);
            player.setAudioStreamType(AudioManager.STREAM_ALARM);
            player.setLooping(true);
            player.prepare();
            player.start();
        } catch (Exception e) {
            releasePlayer();
        }
    }

    private void startVibration() {
        try {
            vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(new long[]{0, 800, 800}, 0);
            }
        } catch (Exception ignored) {
        }
    }

    private void releasePlayer() {
        if (player != null) {
            try {
                player.stop();
            } catch (Exception ignored) {
            }
            player.release();
            player = null;
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(autoStop);
        releasePlayer();
        if (vibrator != null) {
            vibrator.cancel();
        }
        super.onDestroy();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
