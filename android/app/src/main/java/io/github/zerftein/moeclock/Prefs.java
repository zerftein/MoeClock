package io.github.zerftein.moeclock;

import android.content.Context;
import android.content.SharedPreferences;

/** Per-widget settings, mirroring the GNOME extension options. */
final class Prefs {

    private final SharedPreferences sp;
    private final int appWidgetId;

    Prefs(Context context, int appWidgetId) {
        this.sp = context.getSharedPreferences("moeclock_" + appWidgetId, Context.MODE_PRIVATE);
        this.appWidgetId = appWidgetId;
    }

    boolean showSeconds() {
        return sp.getBoolean("show_seconds", false);
    }

    void setShowSeconds(boolean value) {
        sp.edit().putBoolean("show_seconds", value).apply();
    }

    boolean blinkColon() {
        return sp.getBoolean("blink_colon", true);
    }

    void setBlinkColon(boolean value) {
        sp.edit().putBoolean("blink_colon", value).apply();
    }

    boolean showBackdrop() {
        return sp.getBoolean("show_backdrop", true);
    }

    void setShowBackdrop(boolean value) {
        sp.edit().putBoolean("show_backdrop", value).apply();
    }

    int id() {
        return appWidgetId;
    }
}
