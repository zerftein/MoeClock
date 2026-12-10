package io.github.zerftein.moeclock;

/**
 * One composed moment of the clock: the digit shown in each of the six
 * slots and the frame index that each of those digits is currently on.
 *
 * Slot order: hour tens, hour ones, minute tens, minute ones,
 * second tens, second ones.
 */
final class ClockFrame {

    static final int SLOTS = 6;
    static final int H1 = 0;
    static final int H2 = 1;
    static final int M1 = 2;
    static final int M2 = 3;
    static final int S1 = 4;
    static final int S2 = 5;

    final String[] values = new String[SLOTS];
    final int[] frames = new int[SLOTS];

    /** Base colon state: true when the current second is odd. */
    boolean colonDim;
}
