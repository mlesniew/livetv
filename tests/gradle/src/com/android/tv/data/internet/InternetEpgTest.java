package com.android.tv.data.internet;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.TimeUnit;
import org.junit.Test;

/** Tests for {@link InternetEpg}. */
public class InternetEpgTest {
    private static final long NOW = TimeUnit.DAYS.toMillis(100);

    @Test
    public void ShouldCheckTheSourceOnceADay() {
        assertFalse(InternetEpg.isDue(NOW, NOW - TimeUnit.HOURS.toMillis(23)));
        assertTrue(InternetEpg.isDue(NOW, NOW - TimeUnit.HOURS.toMillis(24)));
    }

    @Test
    public void ShouldCheckTheSourceIfTheLastCheckIsInTheFuture() {
        assertTrue(InternetEpg.isDue(NOW, NOW + 1));
    }
}
