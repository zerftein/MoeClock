package io.github.zerftein.moeclock;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Verifies the frame timing that drives the widget animation. Runs on the
 * build machine with no device attached.
 */
public class AnimationTimelineTest {

    private static final long[][] DELAYS = {
        { 500L, 200L, 100L, 100L, 200L, 500L, 200L, 100L, 100L, 200L }, // 0
        { 500L, 200L, 100L, 200L, 100L, 200L, 100L, 200L, 100L },       // 1
        { 500L, 200L, 100L, 200L, 100L, 100L, 100L, 100L, 200L },       // 2
        { 500L, 100L, 200L, 500L, 100L, 200L, 500L, 100L, 200L, 500L, 100L, 200L }, // 3
        { 100L, 100L, 100L, 100L, 100L, 100L, 100L, 100L, 100L, 100L }, // 4
        { 500L, 200L, 200L, 100L, 500L, 200L, 500L, 100L },             // 5
        { 100L, 100L, 200L, 100L, 100L, 100L, 100L, 200L, 100L },       // 6
        { 1000L, 200L, 200L, 1000L, 200L, 1000L, 200L, 1000L, 200L },   // 7
        { 2000L, 100L, 200L, 200L, 100L, 500L },                        // 8
        { 2000L, 100L, 1000L, 100L, 2000L, 200L, 1000L, 100L },         // 9
    };

    @Test
    public void framesFollowGifDelaysExactly() {
        AnimationTimeline timeline = new AnimationTimeline();
        String[] target = six("0");

        long[] expectedTimes = { 0, 500, 700, 800, 900, 1100, 1600, 1800, 1900, 2000, 2200 };
        int[] expectedFrames = { 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 0 };

        long t = 0;
        timeline.update(t, target, DELAYS);
        assertEquals(expectedFrames[0], timeline.frame(0));

        for (int i = 1; i < expectedTimes.length; i++) {
            long next = timeline.nextDueElapsed();
            assertEquals("wake " + i, expectedTimes[i], next);
            t = next;
            timeline.update(t, target, DELAYS);
            assertEquals("frame at " + expectedTimes[i], expectedFrames[i], timeline.frame(0));
        }
    }

    @Test
    public void changingDigitRestartsAtFrameZero() {
        AnimationTimeline timeline = new AnimationTimeline();

        timeline.update(0, six("0"), DELAYS);
        timeline.update(700, six("0"), DELAYS);
        assertEquals(2, timeline.frame(0));

        boolean dirty = timeline.update(700, six("3"), DELAYS);
        assertTrue(dirty);
        assertEquals("3", timeline.value(0));
        assertEquals(0, timeline.frame(0));
        assertEquals(700 + DELAYS[3][0], timeline.nextDueElapsed());
    }

    @Test
    public void frameIndicesStayInRange() {
        AnimationTimeline timeline = new AnimationTimeline();
        String[] target = six("0");

        long t = 0;
        timeline.update(t, target, DELAYS);
        int steps = 0;

        while (t < 60_000L && steps < 5000) {
            long next = timeline.nextDueElapsed();
            if (next == Long.MAX_VALUE) {
                break;
            }
            if (next <= t) {
                next = t + 1;
            }
            t = next;
            for (int slot = 0; slot < AnimationTimeline.SLOTS; slot++) {
                target[slot] = String.valueOf((int) ((t / 1000L + slot) % 10L));
            }
            timeline.update(t, target, DELAYS);
            steps++;

            for (int slot = 0; slot < AnimationTimeline.SLOTS; slot++) {
                String value = timeline.value(slot);
                int digit = value.charAt(0) - '0';
                int frame = timeline.frame(slot);
                assertTrue(digit >= 0 && digit <= 9);
                assertTrue("frame in range at slot " + slot,
                        frame >= 0 && frame < DELAYS[digit].length);
            }
        }

        assertTrue("ran enough steps", steps > 100);
    }

    private static String[] six(String digit) {
        String[] a = new String[AnimationTimeline.SLOTS];
        for (int i = 0; i < a.length; i++) {
            a[i] = digit;
        }
        return a;
    }
}
