package app.yearleft;

import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;

import java.util.Locale;

/** Draws the countdown. Black background, so most AMOLED pixels stay off. */
final class Painter {
    static final int ACCENT = 0xFFFF8A3D;
    private static final int GREY = 0xFF9A9A9A;
    private static final int TRACK = 0xFF262626;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface thin = Typeface.create("sans-serif-thin", Typeface.NORMAL);
    private final Typeface light = Typeface.create("sans-serif-light", Typeface.NORMAL);
    private final Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    static int statusBarHeight(Resources resources) {
        int id = resources.getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? resources.getDimensionPixelSize(id) : 0;
    }

    /**
     * For a full screen: the block sits below the lock screen clock in portrait and still fits in
     * landscape, and today's minutes go at the top left, just under the status bar.
     */
    void draw(Canvas canvas, int width, int height, int statusBar, Countdown left) {
        float unit = Math.min(width, height * 0.48f);
        draw(canvas, width / 2f, height * 0.60f, unit, left);
        drawToday(canvas, width * 0.055f, statusBar + 0.065f * unit, unit, left);
    }

    void drawToday(Canvas canvas, float x, float baseline, float unit, Countdown left) {
        paint.setTextAlign(Paint.Align.LEFT);
        text(canvas, String.format(Locale.US, "%,d min left today", left.todayMinutes),
                x, baseline, 0.045f * unit, light, Color.WHITE);
    }

    /** Draws the block centred on (x, middle). It is about 0.9 units tall and 0.8 units wide. */
    void draw(Canvas canvas, float x, float middle, float unit, Countdown left) {
        canvas.drawColor(Color.BLACK);
        paint.setTextAlign(Paint.Align.CENTER);

        paint.setLetterSpacing(0.35f);
        text(canvas, String.valueOf(left.year), x, middle - 0.38f * unit, 0.085f * unit, medium, ACCENT);
        paint.setLetterSpacing(0f);

        text(canvas, String.valueOf(left.days), x, middle - 0.03f * unit, 0.34f * unit, thin, Color.WHITE);
        text(canvas, left.days == 1 ? "day left" : "days left", x, middle + 0.07f * unit,
                0.055f * unit, light, GREY);

        text(canvas, left.hours + " h  " + left.minutes + " min", x, middle + 0.19f * unit,
                0.095f * unit, light, Color.WHITE);

        float barLeft = x - 0.31f * unit;
        float barRight = x + 0.31f * unit;
        float barTop = middle + 0.255f * unit;
        float barHeight = 0.01f * unit;
        paint.setColor(TRACK);
        canvas.drawRoundRect(barLeft, barTop, barRight, barTop + barHeight, barHeight, barHeight, paint);
        paint.setColor(ACCENT);
        float filled = Math.max(barHeight, (barRight - barLeft) * left.gone);
        canvas.drawRoundRect(barLeft, barTop, barLeft + filled, barTop + barHeight, barHeight, barHeight, paint);

        text(canvas, String.format(Locale.US, "%.1f%% of %d gone", Math.floor(left.gone * 1000) / 10, left.year),
                x, middle + 0.33f * unit, 0.038f * unit, light, GREY);

        text(canvas, String.format(Locale.US, "%,d hours  ·  %,d minutes", left.totalHours, left.totalMinutes),
                x, middle + 0.42f * unit, 0.042f * unit, light, GREY);
    }

    private void text(Canvas canvas, String value, float x, float baseline, float size, Typeface face, int color) {
        paint.setTextSize(size);
        paint.setTypeface(face);
        paint.setColor(color);
        canvas.drawText(value, x, baseline, paint);
    }
}
