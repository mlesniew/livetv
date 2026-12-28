package com.android.tv.ui;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Tests for {@link LateProgramTracker}. */
public class LateProgramTrackerTest {
    private static final long CHANNEL = 1;
    private static final long OTHER_CHANNEL = 2;
    private static final long TUNED_MS = 5_000;

    private final LateProgramTracker mTracker = new LateProgramTracker();

    @Test
    public void lateProgram_showsOnce() {
        mTracker.onTuned(CHANNEL, false, TUNED_MS);
        assertTrue(mTracker.onProgramUpdated(CHANNEL, true, TUNED_MS + 10));
        assertFalse(mTracker.onProgramUpdated(CHANNEL, true, TUNED_MS + 20));
    }

    @Test
    public void programKnownWhenTuned_doesNotShow() {
        mTracker.onTuned(CHANNEL, true, TUNED_MS);
        assertFalse(mTracker.onProgramUpdated(CHANNEL, true, TUNED_MS + 10));
    }

    @Test
    public void notTuned_doesNotShow() {
        assertFalse(mTracker.onProgramUpdated(CHANNEL, true, TUNED_MS));
    }

    @Test
    public void updateWithoutProgram_keepsWaiting() {
        mTracker.onTuned(CHANNEL, false, TUNED_MS);
        assertFalse(mTracker.onProgramUpdated(CHANNEL, false, TUNED_MS + 10));
        assertTrue(mTracker.onProgramUpdated(CHANNEL, true, TUNED_MS + 20));
    }

    @Test
    public void lastMomentOfWindow_shows() {
        mTracker.onTuned(CHANNEL, false, TUNED_MS);
        assertTrue(mTracker.onProgramUpdated(CHANNEL, true, TUNED_MS + 60_000));
    }

    @Test
    public void afterWindow_doesNotShow() {
        mTracker.onTuned(CHANNEL, false, TUNED_MS);
        assertFalse(mTracker.onProgramUpdated(CHANNEL, true, TUNED_MS + 60_001));
    }

    @Test
    public void otherChannel_doesNotShow() {
        mTracker.onTuned(CHANNEL, false, TUNED_MS);
        assertFalse(mTracker.onProgramUpdated(OTHER_CHANNEL, true, TUNED_MS + 10));
    }

    @Test
    public void retune_resets() {
        mTracker.onTuned(CHANNEL, false, TUNED_MS);
        mTracker.onTuned(OTHER_CHANNEL, true, TUNED_MS + 10);
        assertFalse(mTracker.onProgramUpdated(CHANNEL, true, TUNED_MS + 20));
        assertFalse(mTracker.onProgramUpdated(OTHER_CHANNEL, true, TUNED_MS + 20));

        mTracker.onTuned(CHANNEL, false, TUNED_MS + 50_000);
        assertTrue(mTracker.onProgramUpdated(CHANNEL, true, TUNED_MS + 100_000));
    }
}
