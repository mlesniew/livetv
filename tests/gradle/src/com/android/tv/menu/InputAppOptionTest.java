package com.android.tv.menu;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import com.android.tv.data.api.Channel;
import com.android.tv.util.TvInputManagerHelper;
import org.junit.Before;
import org.junit.Test;

/** Tests for {@link InputAppOption}. */
public class InputAppOptionTest {
    private final Context mContext = mock(Context.class);
    private final PackageManager mPackageManager = mock(PackageManager.class);
    private final TvInputManagerHelper mInputManager = mock(TvInputManagerHelper.class);
    private final Channel mChannel = mock(Channel.class);
    private final ApplicationInfo mAppInfo = new ApplicationInfo();

    @Before
    public void setUp() {
        when(mContext.getPackageManager()).thenReturn(mPackageManager);
        when(mChannel.getInputId()).thenReturn("input");
        when(mChannel.getAppLinkType(mContext)).thenReturn(Channel.APP_LINK_TYPE_APP);
        when(mInputManager.getTvInputAppInfo("input")).thenReturn(mAppInfo);
    }

    @Test
    public void isAvailable_needsChannelLinkAndApp() {
        assertTrue(InputAppOption.isAvailable(mContext, mInputManager, mChannel));
        assertFalse(InputAppOption.isAvailable(mContext, mInputManager, null));
        when(mInputManager.getTvInputAppInfo("input")).thenReturn(null);
        assertFalse(InputAppOption.isAvailable(mContext, mInputManager, mChannel));
        when(mInputManager.getTvInputAppInfo("input")).thenReturn(mAppInfo);
        when(mChannel.getAppLinkType(mContext)).thenReturn(Channel.APP_LINK_TYPE_NONE);
        assertFalse(InputAppOption.isAvailable(mContext, mInputManager, mChannel));
    }

    @Test
    public void getDescription_isAppNameOrLinkText() {
        when(mPackageManager.getApplicationLabel(mAppInfo)).thenReturn("Tuner");
        assertEquals("Tuner", InputAppOption.getDescription(mContext, mInputManager, mChannel));
        verify(mInputManager).setTvInputApplicationLabel("input", "Tuner");

        when(mChannel.getAppLinkType(mContext)).thenReturn(Channel.APP_LINK_TYPE_CHANNEL);
        when(mChannel.getAppLinkText()).thenReturn("Link");
        assertEquals("Link", InputAppOption.getDescription(mContext, mInputManager, mChannel));
    }

    @Test
    public void getIntent_noChannel_isNull() {
        assertNull(InputAppOption.getIntent(mContext, null));
    }
}
