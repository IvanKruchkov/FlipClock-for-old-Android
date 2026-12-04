package com.ivankruchkov.flipclock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.SystemClock;
import android.text.format.DateFormat;
import android.util.AttributeSet;
import android.view.View;

import java.util.Calendar;

/**
 * Часы с анимацией «переворачивающихся карточек» (flip clock).
 * Рисуется целиком на Canvas, без зависимостей — работает с Android 4.1+.
 */
public class FlipClockView extends View {

    private static final long FLIP_MS = 650;
    private static final float CARD_ASPECT = 1.35f;

    /** Цветовые темы: верх карточки, низ карточки, цифра, акцент (дата, точки). */
    public static final int[][] PALETTES = {
            {0xFF2D2D2D, 0xFF242424, 0xFFEDEDED, 0xFF808080}, // классика
            {0xFF1F3A5F, 0xFF182E4C, 0xFFE6F2FF, 0xFF6C8DB5}, // синий
            {0xFF1E3B26, 0xFF172E1E, 0xFFE3F5E6, 0xFF6FA57C}, // зелёный
            {0xFF4A1A1A, 0xFF3A1414, 0xFFFFE0DC, 0xFFB06A66}, // красный
            {0xFF3D2E0A, 0xFF2F2408, 0xFFFFD27A, 0xFFB08A3A}, // янтарный
            {0xFFE8E8E8, 0xFFD8D8D8, 0xFF222222, 0xFF8A8A8A}  // светлый
    };

    // 6 цифр: ЧЧ ММ СС
    private final int[] cur = new int[6];
    private final int[] prev = new int[6];
    private final long[] flipStart = new long[6]; // 0 = анимации нет

    private boolean showSeconds;
    private float stretchFactor = 1.4f;

    private boolean stretch = false;
    private boolean showDate = true;
    private int hourMode = 0; // 0 системный, 1 = 12ч, 2 = 24ч
    private boolean is24h = true;
    private boolean running;
    private boolean fresh = true;
    private String dateLine = "";
    private String infoLine = "";

    private int palette = 0;
    private int cardTopColor, cardBottomColor;
    private float scale = 1f;
    private int dimAlpha = 0;

    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint datePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint infoPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Rect bounds = new Rect();

    // Геометрия (пересчитывается в layoutCards)
    private float cardW, cardH, innerGap, groupGap, startX, topY, radius, baselineOffset;
    private float dateSize;
    private float digitScaleY = 1f;

    private final Handler handler = new Handler();
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            update();
            scheduleNext();
        }
    };

    public FlipClockView(Context context) {
        super(context);
        init();
    }

    public FlipClockView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));

        shadePaint.setColor(Color.BLACK);
        linePaint.setColor(Color.BLACK);

        datePaint.setTextAlign(Paint.Align.CENTER);
        datePaint.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        infoPaint.setTextAlign(Paint.Align.CENTER);
        infoPaint.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));

        setPalette(0);
    }

    // ---------------------------------------------------------------- API

    public void setShowSeconds(boolean show) {
        showSeconds = show;
        layoutCards();
        invalidate();
    }

    public boolean isShowSeconds() {
        return showSeconds;
    }

    /** Растянуть цифры по вертикали (карточки не меняются). */
    public void setStretch(boolean on) {
        stretch = on;
        layoutCards();
        invalidate();
    }

    /** Степень вытягивания в процентах: 100 = без изменений, 200 = вдвое выше. */
    public void setStretchPercent(int pct) {
        if (pct < 100) pct = 100;
        if (pct > 200) pct = 200;
        stretchFactor = pct / 100f;
        layoutCards();
        invalidate();
    }

    public void setShowDate(boolean show) {
        showDate = show;
        invalidate();
    }

    /** 0 — как в системе, 1 — 12 часов, 2 — 24 часа. Применяется при start(). */
    public void setHourMode(int mode) {
        hourMode = mode;
    }

    public void setPalette(int idx) {
        if (idx < 0 || idx >= PALETTES.length) idx = 0;
        palette = idx;
        int[] p = PALETTES[idx];
        cardTopColor = p[0];
        cardBottomColor = p[1];
        textPaint.setColor(p[2]);
        datePaint.setColor(p[3]);
        infoPaint.setColor(p[3]);
        dotPaint.setColor(p[3]);
        invalidate();
    }

    public void setScale(float s) {
        scale = s;
        layoutCards();
        invalidate();
    }

    /** Затемнение поверх всего экрана, 0..255. */
    public void setDim(int alpha) {
        if (alpha < 0) alpha = 0;
        if (alpha > 255) alpha = 255;
        if (alpha != dimAlpha) {
            dimAlpha = alpha;
            invalidate();
        }
    }

    /** Вторая строка под датой (будильник, погода). */
    public void setInfoLine(String s) {
        if (s == null) s = "";
        if (!s.equals(infoLine)) {
            infoLine = s;
            invalidate();
        }
    }

    public void start() {
        if (hourMode == 1) {
            is24h = false;
        } else if (hourMode == 2) {
            is24h = true;
        } else {
            is24h = DateFormat.is24HourFormat(getContext());
        }
        running = true;
        fresh = true; // без анимации при первом показе
        handler.removeCallbacks(ticker);
        update();
        scheduleNext();
    }

    public void stop() {
        running = false;
        handler.removeCallbacks(ticker);
    }

    // ------------------------------------------------------------- время

    private void scheduleNext() {
        long delay = 1000 - (System.currentTimeMillis() % 1000) + 2;
        handler.postDelayed(ticker, delay);
    }

    private void update() {
        Calendar c = Calendar.getInstance();
        int hour = is24h ? c.get(Calendar.HOUR_OF_DAY) : c.get(Calendar.HOUR);
        if (!is24h && hour == 0) hour = 12;
        int min = c.get(Calendar.MINUTE);
        int sec = c.get(Calendar.SECOND);

        int[] n = {hour / 10, hour % 10, min / 10, min % 10, sec / 10, sec % 10};
        long now = SystemClock.uptimeMillis();
        for (int i = 0; i < 6; i++) {
            if (fresh) {
                cur[i] = n[i];
                prev[i] = n[i];
                flipStart[i] = 0;
            } else if (cur[i] != n[i]) {
                prev[i] = cur[i];
                cur[i] = n[i];
                flipStart[i] = now;
            }
        }
        fresh = false;

        String d = DateFormat.format("EEEE, d MMMM", c).toString();
        if (d.length() > 0) {
            d = Character.toUpperCase(d.charAt(0)) + d.substring(1);
        }
        if (!is24h) {
            d += "  " + (c.get(Calendar.AM_PM) == Calendar.AM ? "AM" : "PM");
        }
        dateLine = d;

        invalidate();
    }

    // ----------------------------------------------------------- геометрия

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        layoutCards();
    }

    private void layoutCards() {
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) return;

        int groups = showSeconds ? 3 : 2;
        float units = groups * (2f + 0.07f) + (groups - 1) * 0.45f;

        float base = Math.min(w * 0.94f / units, h * 0.58f / CARD_ASPECT);
        cardW = base * scale;
        float baseH = cardW * CARD_ASPECT; // высота карточки без растяжения
        innerGap = cardW * 0.07f;
        groupGap = cardW * 0.45f;
        radius = cardW * 0.08f;

        float total = cardW * units;
        startX = (w - total) / 2f;

        float density = getResources().getDisplayMetrics().density;
        dateSize = Math.max(baseH * 0.11f, 16f * density);

        // Растяжение: карточка (вместе с цифрой) становится выше при той же ширине,
        // но не выше доступного места на экране (с учётом даты и погоды).
        float wanted = stretch ? baseH * stretchFactor : baseH;
        float avail = h * 0.96f - dateSize * 3.6f;
        cardH = Math.min(wanted, Math.max(baseH, avail * scale));
        digitScaleY = cardH / baseH;

        float block = cardH + dateSize * 3.6f;
        topY = (h - block) / 2f;

        // Размер шрифта считаем по обычной высоте; по вертикали цифра растягивается
        // отдельно (digitScaleY), чтобы цифры не становились шире.
        textPaint.setTextSize(baseH * 0.80f);
        textPaint.getTextBounds("8", 0, 1, bounds);
        baselineOffset = bounds.height() / 2f;

        datePaint.setTextSize(dateSize);
        infoPaint.setTextSize(dateSize * 0.85f);
    }

    // ------------------------------------------------------------ рисование

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawColor(Color.BLACK);
        if (cardW <= 0) return;

        long now = SystemClock.uptimeMillis();
        boolean animating = false;
        int count = showSeconds ? 6 : 4;

        for (int i = 0; i < count; i++) {
            int g = i / 2;
            int pos = i % 2;
            float x = startX + g * (2 * cardW + innerGap + groupGap) + pos * (cardW + innerGap);
            if (drawCard(canvas, x, topY, i, now)) animating = true;
        }

        // Двоеточия между группами
        float cy = topY + cardH / 2f;
        float dotR = cardH * 0.03f;
        for (int g = 0; g < count / 2 - 1; g++) {
            float cx = startX + g * (2 * cardW + innerGap + groupGap)
                    + 2 * cardW + innerGap + groupGap / 2f;
            canvas.drawCircle(cx, cy - cardH * 0.11f, dotR, dotPaint);
            canvas.drawCircle(cx, cy + cardH * 0.11f, dotR, dotPaint);
        }

        // Дата и информационная строка
        float midX = getWidth() / 2f;
        float y1 = topY + cardH + dateSize * 1.6f;
        if (showDate) {
            canvas.drawText(dateLine, midX, y1, datePaint);
        }
        if (infoLine.length() > 0) {
            float y2 = showDate ? y1 + dateSize * 1.35f : y1;
            canvas.drawText(infoLine, midX, y2, infoPaint);
        }

        // Ночное затемнение
        if (dimAlpha > 0) {
            canvas.drawColor(Color.argb(dimAlpha, 0, 0, 0));
        }

        if (animating) {
            postInvalidateOnAnimation();
        }
    }

    /** Рисует одну карточку. Возвращает true, пока идёт анимация. */
    private boolean drawCard(Canvas canvas, float x, float y, int i, long now) {
        float p = 1f;
        boolean animating = false;
        if (flipStart[i] != 0) {
            p = (now - flipStart[i]) / (float) FLIP_MS;
            if (p >= 1f) {
                p = 1f;
                flipStart[i] = 0;
            } else {
                if (p < 0f) p = 0f;
                animating = true;
            }
        }

        int nd = cur[i];
        int od = prev[i];

        if (!animating) {
            drawHalf(canvas, x, y, true, nd, 1f, 0);
            drawHalf(canvas, x, y, false, nd, 1f, 0);
        } else {
            // Подложка: сверху уже новая цифра, снизу ещё старая
            drawHalf(canvas, x, y, true, nd, 1f, 0);
            drawHalf(canvas, x, y, false, od, 1f, 0);

            if (p < 0.5f) {
                // Верхняя половинка старой цифры падает вниз
                float a = p * 2f;
                float s = (float) Math.cos(a * Math.PI / 2);
                drawHalf(canvas, x, y, true, od, s, (int) (a * 170));
            } else {
                // Нижняя половинка новой цифры раскрывается
                float a = (p - 0.5f) * 2f;
                float s = (float) Math.sin(a * Math.PI / 2);
                drawHalf(canvas, x, y, false, nd, s, (int) ((1f - a) * 170));
            }
        }

        // Шов посередине и «петли» по бокам
        float cy = y + cardH / 2f;
        linePaint.setStrokeWidth(Math.max(2f, cardH * 0.012f));
        canvas.drawLine(x, cy, x + cardW, cy, linePaint);
        float hinge = cardH * 0.022f;
        canvas.drawCircle(x, cy, hinge, linePaint);
        canvas.drawCircle(x + cardW, cy, hinge, linePaint);

        return animating;
    }

    /**
     * Рисует верхнюю или нижнюю половинку карточки с цифрой.
     * scaleY — сжатие по вертикали относительно центрального шва (эффект поворота),
     * shade — затемнение 0..255.
     */
    private void drawHalf(Canvas canvas, float x, float y, boolean top,
                          int digit, float scaleY, int shade) {
        if (scaleY < 0.01f) return;

        float cy = y + cardH / 2f;

        canvas.save();
        if (scaleY != 1f) {
            canvas.scale(1f, scaleY, x, cy);
        }
        if (top) {
            canvas.clipRect(x, y, x + cardW, cy);
        } else {
            canvas.clipRect(x, cy, x + cardW, y + cardH);
        }

        rect.set(x, y, x + cardW, y + cardH);
        cardPaint.setColor(top ? cardTopColor : cardBottomColor);
        canvas.drawRoundRect(rect, radius, radius, cardPaint);

        if (digitScaleY != 1f) {
            // Вытягиваем цифру по вертикали вместе с карточкой
            canvas.save();
            canvas.scale(1f, digitScaleY, x + cardW / 2f, cy);
            canvas.drawText(String.valueOf(digit), x + cardW / 2f, cy + baselineOffset, textPaint);
            canvas.restore();
        } else {
            canvas.drawText(String.valueOf(digit), x + cardW / 2f, cy + baselineOffset, textPaint);
        }

        if (shade > 0) {
            shadePaint.setAlpha(Math.min(255, shade));
            canvas.drawRoundRect(rect, radius, radius, shadePaint);
        }
        canvas.restore();
    }
}
