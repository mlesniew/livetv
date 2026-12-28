package com.android.tv.common.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.view.accessibility.AccessibilityManager;
import java.util.Collections;
import org.junit.Test;

/** Tests for {@link ScreenReader}. */
public class ScreenReaderTest {
    private final AccessibilityManager mManager = mock(AccessibilityManager.class);

    @Test
    public void noManager_isNotActive() {
        assertFalse(ScreenReader.isActive(null));
    }

    @Test
    public void accessibilityOff_isNotActive() {
        when(mManager.isEnabled()).thenReturn(false);
        when(mManager.isTouchExplorationEnabled()).thenReturn(true);
        assertFalse(ScreenReader.isActive(mManager));
    }

    @Test
    public void onlyKeyCapturingService_isNotActive() {
        when(mManager.isEnabled()).thenReturn(true);
        setSpokenServices(Collections.emptyList());
        assertFalse(ScreenReader.isActive(mManager));
    }

    @Test
    public void nullServiceList_isNotActive() {
        when(mManager.isEnabled()).thenReturn(true);
        setSpokenServices(null);
        assertFalse(ScreenReader.isActive(mManager));
    }

    @Test
    public void spokenService_isActive() {
        when(mManager.isEnabled()).thenReturn(true);
        setSpokenServices(Collections.singletonList(mock(AccessibilityServiceInfo.class)));
        assertTrue(ScreenReader.isActive(mManager));
    }

    @Test
    public void touchExploration_isActive() {
        when(mManager.isEnabled()).thenReturn(true);
        when(mManager.isTouchExplorationEnabled()).thenReturn(true);
        assertTrue(ScreenReader.isActive(mManager));
    }

    @Test
    public void spokenServiceAddedLater_isNoticedOnNextCheck() {
        when(mManager.isEnabled()).thenReturn(true);
        setSpokenServices(Collections.emptyList());
        assertFalse(ScreenReader.isActive(mManager));
        setSpokenServices(Collections.singletonList(mock(AccessibilityServiceInfo.class)));
        assertTrue(ScreenReader.isActive(mManager));
    }

    private void setSpokenServices(java.util.List<AccessibilityServiceInfo> services) {
        when(mManager.getEnabledAccessibilityServiceList(
                        AccessibilityServiceInfo.FEEDBACK_SPOKEN))
                .thenReturn(services);
    }
}
