package io.github.zerftein.moeclock;

import java.util.Calendar;
import java.util.Locale;

/** Current time split into clock digits. */
final class ClockSnapshot {

    final String h1;
    final String h2;
    final String m1;
    final String m2;
    final String s1;
    final String s2;
    final boolean showSeconds;

    private ClockSnapshot(String h1, String h2, String m1, String m2, String s1, String s2,
            boolean showSeconds) {
        this.h1 = h1;
        this.h2 = h2;
        this.m1 = m1;
        this.m2 = m2;
        this.s1 = s1;
        this.s2 = s2;
        this.showSeconds = showSeconds;
    }

    static ClockSnapshot now(boolean showSeconds) {
        Calendar c = Calendar.getInstance();
        String h = String.format(Locale.US, "%02d", c.get(Calendar.HOUR_OF_DAY));
        String m = String.format(Locale.US, "%02d", c.get(Calendar.MINUTE));
        String s = String.format(Locale.US, "%02d", c.get(Calendar.SECOND));
        return new ClockSnapshot(
                h.substring(0, 1), h.substring(1),
                m.substring(0, 1), m.substring(1),
                s.substring(0, 1), s.substring(1),
                showSeconds);
    }
}
