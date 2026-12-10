package io.github.zerftein.moeclock;

import android.widget.RemoteViews;

import java.util.Map;

/**
 * Pushes a {@link ClockFrame} into the widget's RemoteViews. Each ImageView
 * gets the bitmap of the frame its digit is currently on, and the colon gets
 * a dimmed alpha on odd seconds when the widget has blinking enabled.
 */
final class WidgetRenderer {

    private static final float COLON_BRIGHT = 1.0f;
    private static final float COLON_DIM = 0.35f; // ~90/255 like the GNOME actor

    private WidgetRenderer() {
    }

    static void render(RemoteViews views, ClockFrame frame,
            Map<String, DigitAssets.Digit> assets, Prefs prefs) {
        putDigit(views, R.id.digit_h1, frame.values[ClockFrame.H1], frame.frames[ClockFrame.H1], assets);
        putDigit(views, R.id.digit_h2, frame.values[ClockFrame.H2], frame.frames[ClockFrame.H2], assets);
        putDigit(views, R.id.digit_m1, frame.values[ClockFrame.M1], frame.frames[ClockFrame.M1], assets);
        putDigit(views, R.id.digit_m2, frame.values[ClockFrame.M2], frame.frames[ClockFrame.M2], assets);

        if (prefs.showSeconds()) {
            putDigit(views, R.id.digit_s1, frame.values[ClockFrame.S1], frame.frames[ClockFrame.S1], assets);
            putDigit(views, R.id.digit_s2, frame.values[ClockFrame.S2], frame.frames[ClockFrame.S2], assets);
        }

        float alpha = (prefs.blinkColon() && frame.colonDim) ? COLON_DIM : COLON_BRIGHT;
        views.setFloat(R.id.colon1, "setAlpha", alpha);
        views.setFloat(R.id.colon2, "setAlpha", alpha);
    }

    private static void putDigit(RemoteViews views, int viewId, String digit, int frameIndex,
            Map<String, DigitAssets.Digit> assets) {
        DigitAssets.Digit d = assets.get(digit);
        if (d == null || d.frames.length == 0) {
            return;
        }
        int index = frameIndex % d.frames.length;
        if (index < 0) {
            index += d.frames.length;
        }
        views.setImageViewBitmap(viewId, d.frames[index]);
    }
}
