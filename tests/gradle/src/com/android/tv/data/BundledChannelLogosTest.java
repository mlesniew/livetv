package com.android.tv.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.content.res.Resources;
import org.junit.Test;

/** Tests for {@link BundledChannelLogos}. */
public class BundledChannelLogosTest {
    @Test
    public void toResourceName_keepsLettersAndDigits() {
        assertEquals("logo_tvp1", BundledChannelLogos.toResourceName("TVP1"));
        assertEquals("logo_kanal2hd", BundledChannelLogos.toResourceName(" Kanał  2 HD"));
        assertEquals("logo_zolc", BundledChannelLogos.toResourceName("Żółć"));
    }

    @Test
    public void toResourceName_spellsOutSymbols() {
        assertEquals("logo_xplus", BundledChannelLogos.toResourceName("X+"));
        assertEquals("logo_aandb", BundledChannelLogos.toResourceName("A&B"));
    }

    @Test
    public void toResourceName_nothingUsable_isNull() {
        assertNull(BundledChannelLogos.toResourceName(null));
        assertNull(BundledChannelLogos.toResourceName(" "));
        assertNull(BundledChannelLogos.toResourceName("Россия"));
    }

    @Test
    public void findUri_onlyWhenDrawableExists() {
        Context context = mock(Context.class);
        Resources resources = mock(Resources.class);
        when(context.getPackageName()).thenReturn("pkg");
        when(context.getResources()).thenReturn(resources);
        when(resources.getIdentifier("logo_tvp1", "drawable", "pkg")).thenReturn(7);

        assertEquals(
                "android.resource://pkg/drawable/logo_tvp1",
                BundledChannelLogos.findUri(context, "TVP1"));
        assertNull(BundledChannelLogos.findUri(context, "TVP2"));
        assertNull(BundledChannelLogos.findUri(context, null));
    }
}
