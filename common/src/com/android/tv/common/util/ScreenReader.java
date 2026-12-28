package com.android.tv.common.util;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.view.accessibility.AccessibilityManager;
import androidx.annotation.Nullable;
import java.util.List;

/**
 * Tells whether the user has a screen reader on.
 *
 * <p>{@link AccessibilityManager#isEnabled()} is also true for services that only capture keys, and
 * those must not change how the interface behaves.
 *
 * <p>Ask every time instead of keeping the answer: the system does not notify about a second
 * service being turned on.
 */
public final class ScreenReader {

    /** Returns {@code true} if a service with spoken feedback or touch exploration is on. */
    public static boolean isActive(@Nullable AccessibilityManager manager) {
        if (manager == null || !manager.isEnabled()) {
            return false;
        }
        if (manager.isTouchExplorationEnabled()) {
            return true;
        }
        List<AccessibilityServiceInfo> services =
                manager.getEnabledAccessibilityServiceList(
                        AccessibilityServiceInfo.FEEDBACK_SPOKEN);
        return services != null && !services.isEmpty();
    }

    private ScreenReader() {}
}
