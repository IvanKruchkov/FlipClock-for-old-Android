package com.ivankruchkov.flipclock;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;

import java.util.Calendar;

public class MainActivity extends Activity {

    private static final long WEATHER_REFRESH_MS = 30 * 60 * 1000L;
    private static final long WEATHER_RETRY_MS = 5 * 60 * 1000L;

    private FlipClockView clock;
    private SharedPreferences sp;
    private final Handler handler = new Handler();

    private String weatherCity = "";
    private String weatherText = "";
    private long weatherTs = 0;      // elapsedRealtime последнего обновления, 0 = ещё не было
    private boolean weatherBusy = false;

    /** Раз в 30 секунд: ночной режим, погода, строка под датой. */
    private final Runnable periodic = new Runnable() {
        @Override
        public void run() {
            applyNight();
            maybeFetchWeather();
            updateInfoLine();
            handler.postDelayed(this, 30000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_FULLSCREEN);

        sp = Prefs.get(this);
        clock = new FlipClockView(this);

        // Тап — секунды вкл/выкл
        clock.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean show = !clock.isShowSeconds();
                clock.setShowSeconds(show);
                sp.edit().putBoolean(Prefs.SECONDS, show).apply();
            }
        });
        // Долгое нажатие — настройки
        clock.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                return true;
            }
        });

        setContentView(clock);

        if (!sp.getBoolean(Prefs.HINT, false)) {
            Toast.makeText(this, "Долгое нажатие на часы — настройки", Toast.LENGTH_LONG).show();
            sp.edit().putBoolean(Prefs.HINT, true).apply();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        clock.setShowSeconds(sp.getBoolean(Prefs.SECONDS, false));
        clock.setShowDate(sp.getBoolean(Prefs.DATE, true));
        clock.setStretch(sp.getBoolean(Prefs.STRETCH, false));
        clock.setStretchPercent(sp.getInt(Prefs.STRETCH_PCT, 140));
        clock.setHourMode(sp.getInt(Prefs.HOUR_MODE, 0));
        clock.setPalette(sp.getInt(Prefs.PALETTE, 0));
        int size = sp.getInt(Prefs.SIZE, 2);
        clock.setScale(size == 0 ? 0.7f : (size == 1 ? 0.85f : 1f));

        String city = sp.getString(Prefs.CITY, "").trim();
        if (!city.equals(weatherCity)) {
            weatherCity = city;
            weatherText = "";
            weatherTs = 0;
        }

        AlarmScheduler.update(this);
        hideSystemUi();
        clock.start();

        handler.removeCallbacks(periodic);
        handler.post(periodic);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(periodic);
        clock.stop();
        super.onPause();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUi();
        }
    }

    // ------------------------------------------------------------ ночной режим

    private void applyNight() {
        boolean night = false;
        if (sp.getBoolean(Prefs.NIGHT, true)) {
            Calendar c = Calendar.getInstance();
            int now = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
            int start = sp.getInt(Prefs.NIGHT_START, 23 * 60);
            int end = sp.getInt(Prefs.NIGHT_END, 7 * 60);
            if (start <= end) {
                night = now >= start && now < end;
            } else { // интервал через полночь
                night = now >= start || now < end;
            }
        }

        WindowManager.LayoutParams lp = getWindow().getAttributes();
        float target = night ? 0.03f : WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
        if (lp.screenBrightness != target) {
            lp.screenBrightness = target;
            getWindow().setAttributes(lp);
        }
        clock.setDim(night ? 110 : 0);
    }

    // ------------------------------------------------------------ погода и инфо

    private void maybeFetchWeather() {
        if (!sp.getBoolean(Prefs.WEATHER, false) || weatherCity.length() == 0 || weatherBusy) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (weatherTs != 0 && now - weatherTs < WEATHER_REFRESH_MS) {
            return;
        }
        weatherBusy = true;
        final String city = weatherCity;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String result = WeatherClient.fetch(sp, city);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        weatherBusy = false;
                        if (!city.equals(weatherCity)) return; // город уже сменили
                        long t = SystemClock.elapsedRealtime();
                        if (result == null || result.startsWith("!")) {
                            String reason = result == null ? "" : result.substring(1);
                            weatherText = "Погода: нет связи"
                                    + (reason.length() > 0 ? " (" + reason + ")" : "");
                            weatherTs = t - (WEATHER_REFRESH_MS - WEATHER_RETRY_MS);
                        } else {
                            weatherText = result;
                            weatherTs = t;
                        }
                        updateInfoLine();
                    }
                });
            }
        }).start();
    }

    private void updateInfoLine() {
        StringBuilder sb = new StringBuilder();
        if (sp.getBoolean(Prefs.ALARM, false)) {
            sb.append("Будильник ").append(Prefs.fmt(sp.getInt(Prefs.ALARM_MIN, 7 * 60)));
        }
        if (sp.getBoolean(Prefs.WEATHER, false) && weatherText.length() > 0) {
            if (sb.length() > 0) sb.append("     •     ");
            sb.append(weatherText);
        }
        clock.setInfoLine(sb.toString());
    }

    // ------------------------------------------------------------ системный UI

    private void hideSystemUi() {
        if (Build.VERSION.SDK_INT >= 14 && clock != null) {
            int flags = View.SYSTEM_UI_FLAG_LOW_PROFILE
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;
            if (Build.VERSION.SDK_INT >= 16) {
                flags |= View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
            }
            if (Build.VERSION.SDK_INT >= 19) {
                flags |= View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
            }
            clock.setSystemUiVisibility(flags);
        }
    }
}
