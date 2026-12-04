package com.ivankruchkov.flipclock;

import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.TimePicker;

/** Экран настроек. Всё сохраняется при выходе с экрана (кнопка «Назад»). */
public class SettingsActivity extends Activity {

    private static final String[] PALETTE_NAMES = {
            "Классика (серый)", "Синий", "Зелёный", "Красный (для ночи)", "Янтарный", "Светлый"
    };

    private SharedPreferences sp;

    private CheckBox cbSeconds, cbDate, cbStretch, cbNight, cbAlarm, cbWeather;
    private SeekBar sbStretch;
    private TextView stretchLabel;
    private Spinner spHour, spPalette, spSize;
    private Button btNightStart, btNightEnd, btAlarm;
    private EditText etCity;

    private int nightStart, nightEnd, alarmMin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("Настройки часов");

        sp = Prefs.get(this);
        nightStart = sp.getInt(Prefs.NIGHT_START, 23 * 60);
        nightEnd = sp.getInt(Prefs.NIGHT_END, 7 * 60);
        alarmMin = sp.getInt(Prefs.ALARM_MIN, 7 * 60);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);

        // --- Вид
        root.addView(header("Вид"));
        cbSeconds = check("Показывать секунды", sp.getBoolean(Prefs.SECONDS, false));
        root.addView(cbSeconds);
        cbDate = check("Показывать дату", sp.getBoolean(Prefs.DATE, true));
        root.addView(cbDate);
        cbStretch = check("Растянуть часы по вертикали", sp.getBoolean(Prefs.STRETCH, false));
        root.addView(cbStretch);

        stretchLabel = label("");
        root.addView(stretchLabel);
        sbStretch = new SeekBar(this);
        sbStretch.setMax(100); // 0..100 → 100%..200%
        sbStretch.setProgress(sp.getInt(Prefs.STRETCH_PCT, 140) - 100);
        updateStretchLabel();
        sbStretch.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                updateStretchLabel();
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
            }
        });
        root.addView(sbStretch);

        root.addView(label("Формат времени"));
        spHour = spinner(new String[]{"Как в системе", "12 часов", "24 часа"},
                sp.getInt(Prefs.HOUR_MODE, 0));
        root.addView(spHour);

        root.addView(label("Цвет карточек"));
        spPalette = spinner(PALETTE_NAMES, sp.getInt(Prefs.PALETTE, 0));
        root.addView(spPalette);

        root.addView(label("Размер часов"));
        spSize = spinner(new String[]{"Маленький", "Средний", "Большой"}, sp.getInt(Prefs.SIZE, 2));
        root.addView(spSize);

        // --- Ночной режим
        root.addView(header("Ночной режим"));
        cbNight = check("Затемнять экран ночью", sp.getBoolean(Prefs.NIGHT, true));
        root.addView(cbNight);

        LinearLayout nightRow = new LinearLayout(this);
        nightRow.setOrientation(LinearLayout.HORIZONTAL);
        btNightStart = new Button(this);
        btNightStart.setText("С " + Prefs.fmt(nightStart));
        btNightStart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickTime(nightStart, new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker view, int h, int m) {
                        nightStart = h * 60 + m;
                        btNightStart.setText("С " + Prefs.fmt(nightStart));
                    }
                });
            }
        });
        btNightEnd = new Button(this);
        btNightEnd.setText("До " + Prefs.fmt(nightEnd));
        btNightEnd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickTime(nightEnd, new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker view, int h, int m) {
                        nightEnd = h * 60 + m;
                        btNightEnd.setText("До " + Prefs.fmt(nightEnd));
                    }
                });
            }
        });
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        nightRow.addView(btNightStart, half);
        nightRow.addView(btNightEnd, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(nightRow);

        // --- Будильник
        root.addView(header("Будильник"));
        cbAlarm = check("Включить будильник (каждый день)", sp.getBoolean(Prefs.ALARM, false));
        root.addView(cbAlarm);
        btAlarm = new Button(this);
        btAlarm.setText("Время: " + Prefs.fmt(alarmMin));
        btAlarm.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickTime(alarmMin, new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker view, int h, int m) {
                        alarmMin = h * 60 + m;
                        btAlarm.setText("Время: " + Prefs.fmt(alarmMin));
                    }
                });
            }
        });
        root.addView(btAlarm);

        // --- Погода
        root.addView(header("Погода"));
        cbWeather = check("Показывать погоду (нужен интернет)", sp.getBoolean(Prefs.WEATHER, false));
        root.addView(cbWeather);
        root.addView(label("Город"));
        etCity = new EditText(this);
        etCity.setSingleLine(true);
        etCity.setInputType(InputType.TYPE_CLASS_TEXT);
        etCity.setHint("Например: Иркутск");
        etCity.setText(sp.getString(Prefs.CITY, ""));
        root.addView(etCity);

        TextView hint = new TextView(this);
        hint.setText("\nТап по часам — секунды вкл/выкл.\nДолгое нажатие — это окно настроек.");
        hint.setTextColor(0xFF909090);
        root.addView(hint);

        setContentView(scroll);
    }

    @Override
    protected void onPause() {
        sp.edit()
                .putBoolean(Prefs.SECONDS, cbSeconds.isChecked())
                .putBoolean(Prefs.DATE, cbDate.isChecked())
                .putBoolean(Prefs.STRETCH, cbStretch.isChecked())
                .putInt(Prefs.STRETCH_PCT, 100 + sbStretch.getProgress())
                .putInt(Prefs.HOUR_MODE, spHour.getSelectedItemPosition())
                .putInt(Prefs.PALETTE, spPalette.getSelectedItemPosition())
                .putInt(Prefs.SIZE, spSize.getSelectedItemPosition())
                .putBoolean(Prefs.NIGHT, cbNight.isChecked())
                .putInt(Prefs.NIGHT_START, nightStart)
                .putInt(Prefs.NIGHT_END, nightEnd)
                .putBoolean(Prefs.ALARM, cbAlarm.isChecked())
                .putInt(Prefs.ALARM_MIN, alarmMin)
                .putBoolean(Prefs.WEATHER, cbWeather.isChecked())
                .putString(Prefs.CITY, etCity.getText().toString().trim())
                .apply();
        AlarmScheduler.update(this);
        super.onPause();
    }

    // ------------------------------------------------------------ helpers

    private void pickTime(int minutes, TimePickerDialog.OnTimeSetListener listener) {
        new TimePickerDialog(this, listener, minutes / 60, minutes % 60, true).show();
    }

    private TextView header(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(20);
        t.setTextColor(0xFF33B5E5);
        t.setPadding(0, dp(24), 0, dp(4));
        return t;
    }

    private TextView label(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(16);
        t.setPadding(0, dp(8), 0, 0);
        return t;
    }

    private CheckBox check(String text, boolean value) {
        CheckBox cb = new CheckBox(this);
        cb.setText(text);
        cb.setChecked(value);
        return cb;
    }

    private Spinner spinner(String[] items, int selected) {
        Spinner s = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_item, items);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(adapter);
        if (selected >= 0 && selected < items.length) {
            s.setSelection(selected);
        }
        return s;
    }

    private void updateStretchLabel() {
        stretchLabel.setText("Степень растяжения: " + (100 + sbStretch.getProgress()) + "%");
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
