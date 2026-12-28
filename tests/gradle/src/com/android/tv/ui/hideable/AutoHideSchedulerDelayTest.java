package com.android.tv.ui.hideable;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Tests for the delay chosen by {@link AutoHideScheduler}. */
public class AutoHideSchedulerDelayTest {
    private static final long GUIDE_MS = 60_000;
    private static final long BANNER_MS = 5_000;

    @Test
    public void notForced_usesOwnDelay() {
        assertEquals(BANNER_MS, AutoHideScheduler.getDelayMs(BANNER_MS, false, true, 10));
        assertEquals(GUIDE_MS, AutoHideScheduler.getDelayMs(GUIDE_MS, false, false, 10));
    }

    @Test
    public void forced_customDurationAppliesToBanner() {
        assertEquals(10_000, AutoHideScheduler.getDelayMs(BANNER_MS, true, true, 10));
    }

    @Test
    public void forced_otherElementsKeepOwnDelay() {
        assertEquals(GUIDE_MS, AutoHideScheduler.getDelayMs(GUIDE_MS, true, false, 5));
    }

    @Test
    public void forced_neverAppliesOnlyToBanner() {
        assertEquals(
                AutoHideScheduler.NEVER, AutoHideScheduler.getDelayMs(BANNER_MS, true, true, 0));
        assertEquals(GUIDE_MS, AutoHideScheduler.getDelayMs(GUIDE_MS, true, false, 0));
    }
}
