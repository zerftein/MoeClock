package io.github.zerftein.moeclock;

/**
 * Frame timing for the six digit slots, with no Android dependencies so it can
 * be unit-tested on a plain JVM.
 *
 * <p>This mirrors the GNOME extension: every slot plays the frames of its GIF
 * with the delays stored in the file, restarts from frame 0 whenever the digit
 * value changes, and keeps looping otherwise.
 */
final class AnimationTimeline {

    static final int SLOTS = 6;

    private final String[] values = new String[SLOTS];
    private final int[] frames = new int[SLOTS];
    private final long[] dueAt = new long[SLOTS];

    /**
     * Advances the timeline to {@code nowElapsed}.
     *
     * @param target  digit to show in each slot ("0".."9")
     * @param delays  delays[digit][frame] in milliseconds
     * @return true if any slot changed value or frame
     */
    boolean update(long nowElapsed, String[] target, long[][] delays) {
        boolean dirty = false;
        for (int slot = 0; slot < SLOTS; slot++) {
            String value = target[slot];
            int digit = value.charAt(0) - '0';
            if (digit < 0 || digit > 9) {
                continue;
            }
            long[] table = delays[digit];
            if (table == null || table.length == 0) {
                continue;
            }

            if (!value.equals(values[slot])) {
                values[slot] = value;
                frames[slot] = 0;
                dueAt[slot] = nowElapsed + Math.max(20L, table[0]);
                dirty = true;
                continue;
            }

            int guard = 0;
            while (nowElapsed >= dueAt[slot] && guard++ < 64) {
                int next = (frames[slot] + 1) % table.length;
                frames[slot] = next;
                dueAt[slot] += Math.max(20L, table[next]);
                dirty = true;
            }
        }
        return dirty;
    }

    String value(int slot) {
        return values[slot];
    }

    int frame(int slot) {
        return frames[slot];
    }

    /** Earliest moment at which {@link #update} would change something. */
    long nextDueElapsed() {
        long next = Long.MAX_VALUE;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (values[slot] != null) {
                next = Math.min(next, dueAt[slot]);
            }
        }
        return next;
    }
}
