package com.android.tv.data;

import static org.junit.Assert.assertEquals;

import java.util.concurrent.TimeUnit;
import org.junit.Test;

/** Tests for {@link ProgramRatings}. */
public class ProgramRatingsTest {
    private static final long NOW = TimeUnit.HOURS.toMillis(5);

    @Test
    public void delay_firstMatch_now() {
        assertEquals(0, ProgramRatings.delayUntilNextMatch(NOW, ProgramRatings.NEVER));
        assertEquals(0, ProgramRatings.delayUntilNextMatch(0, ProgramRatings.NEVER));
    }

    @Test
    public void delay_soonAfterTheLast_waitsForTheRest() {
        assertEquals(
                TimeUnit.MINUTES.toMillis(7),
                ProgramRatings.delayUntilNextMatch(NOW, NOW - TimeUnit.MINUTES.toMillis(3)));
    }

    @Test
    public void delay_longAfterTheLast_now() {
        assertEquals(
                0, ProgramRatings.delayUntilNextMatch(NOW, NOW - TimeUnit.MINUTES.toMillis(10)));
        assertEquals(0, ProgramRatings.delayUntilNextMatch(NOW, NOW - TimeUnit.HOURS.toMillis(2)));
    }
}
