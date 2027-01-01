package com.android.tv.data.internet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

/** Tests for {@link ChannelName}. */
public class ChannelNameTest {
    @Test
    public void ShouldIgnoreSpellingDifferences() {
        assertEquals(ChannelName.normalize("TVP1"), ChannelName.normalize("TVP 1 HD"));
        assertEquals(ChannelName.normalize("TVP3 Krakow"), ChannelName.normalize("TVP 3 Kraków"));
        assertEquals("lodz+", ChannelName.normalize("TV Łódź+"));
    }

    @Test
    public void ShouldKeepDifferentChannelsApart() {
        assertNotEquals(ChannelName.normalize("TVP1"), ChannelName.normalize("TVP2"));
        assertNotEquals(ChannelName.normalize("Polsat"), ChannelName.normalize("Polsat HbbTV"));
    }
}
