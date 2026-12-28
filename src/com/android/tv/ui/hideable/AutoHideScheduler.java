/*
 * Copyright (C) 2018 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.android.tv.ui.hideable;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Looper;
import android.os.Message;
import androidx.annotation.NonNull;
import androidx.annotation.UiThread;
import androidx.annotation.VisibleForTesting;
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.AccessibilityManager.AccessibilityStateChangeListener;
import com.android.tv.common.WeakHandler;
import com.android.tv.common.util.ScreenReader;

/**
 * Schedules a view element to be hidden after a delay.
 *
 * <p>When a screen reader is on elements are not automatically hidden.
 *
 * <p>Users of this class must pass it to {@link
 * AccessibilityManager#addAccessibilityStateChangeListener(AccessibilityStateChangeListener)} and
 * {@link
 * AccessibilityManager#removeAccessibilityStateChangeListener(AccessibilityStateChangeListener)}
 * during the appropriate live cycle event, or handle calling {@link
 * #onAccessibilityStateChanged(boolean)}.
 */
@UiThread
public final class AutoHideScheduler implements AccessibilityStateChangeListener {
    private static final String PREF_NAME = "tv_reorder_prefs";
    private static final String PREF_FORCE_AUTO_HIDE = "force_auto_hide";
    private static final String PREF_BANNER_DURATION_SEC = "banner_duration_sec";
    private static final int DEFAULT_BANNER_DURATION_SEC = 5;

    /** The delay of an element that must not be hidden automatically. */
    @VisibleForTesting static final long NEVER = -1;

    private static final int MSG_HIDE = 1;

    private final HideHandler mHandler;
    private final Runnable mRunnable;
    private final Context mContext;
    private final boolean mIsChannelBanner;
    private final AccessibilityManager mAccessibilityManager;

    public AutoHideScheduler(Context context, Runnable runnable) {
        this(context, runnable, false);
    }

    /**
     * @param isChannelBanner {@code true} if the element is the channel banner, the only one the
     *     duration chosen in the banner settings applies to.
     */
    public AutoHideScheduler(Context context, Runnable runnable, boolean isChannelBanner) {
        this(
                runnable,
                context.getSystemService(AccessibilityManager.class),
                Looper.getMainLooper(),
                context,
                isChannelBanner);
    }

    @VisibleForTesting
    AutoHideScheduler(Runnable runnable, AccessibilityManager accessibilityManager, Looper looper,
            Context context, boolean isChannelBanner) {
        // Keep a reference here because HideHandler only has a weak reference to it.
        mRunnable = runnable;
        mContext = context;
        mIsChannelBanner = isChannelBanner;
        mAccessibilityManager = accessibilityManager;
        mHandler = new HideHandler(looper, mRunnable, accessibilityManager);
        boolean forceAutoHide = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getBoolean(PREF_FORCE_AUTO_HIDE, false);
        mHandler.setForceAutoHide(forceAutoHide);
    }

    public void cancel() {
        mHandler.removeMessages(MSG_HIDE);
    }

    public void schedule(long delayMs) {
        cancel();
        SharedPreferences prefs = mContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        boolean forceAutoHide = prefs.getBoolean(PREF_FORCE_AUTO_HIDE, false);
        mHandler.setForceAutoHide(forceAutoHide);
        if (forceAutoHide || !ScreenReader.isActive(mAccessibilityManager)) {
            int bannerDurationSec =
                    prefs.getInt(PREF_BANNER_DURATION_SEC, DEFAULT_BANNER_DURATION_SEC);
            long actualDelay =
                    getDelayMs(delayMs, forceAutoHide, mIsChannelBanner, bannerDurationSec);
            if (actualDelay == NEVER) {
                return;
            }
            mHandler.sendEmptyMessageDelayed(MSG_HIDE, actualDelay);
        }
    }

    /** Returns when to hide the element, or {@link #NEVER}. */
    @VisibleForTesting
    static long getDelayMs(
            long delayMs, boolean forceAutoHide, boolean isChannelBanner, int bannerDurationSec) {
        if (!forceAutoHide || !isChannelBanner) {
            return delayMs;
        }
        return bannerDurationSec > 0 ? bannerDurationSec * 1000L : NEVER;
    }

    @Override
    public void onAccessibilityStateChanged(boolean enabled) {
        // Nothing to update: the screen reader state is read when hiding is scheduled and when it
        // is due.
    }

    public boolean isScheduled() {
        return mHandler.hasMessages(MSG_HIDE);
    }

    private static class HideHandler extends WeakHandler<Runnable> {

        private final AccessibilityManager mAccessibilityManager;
        private boolean mForceAutoHide;

        HideHandler(
                Looper looper, Runnable hideRunner, AccessibilityManager accessibilityManager) {
            super(looper, hideRunner);
            mAccessibilityManager = accessibilityManager;
        }

        @Override
        protected void handleMessage(Message msg, @NonNull Runnable runnable) {
            switch (msg.what) {
                case MSG_HIDE:
                    if (mForceAutoHide || !ScreenReader.isActive(mAccessibilityManager)) {
                        runnable.run();
                    }
                    break;
                default:
                    // do nothing
            }
        }

        public void setForceAutoHide(boolean force) {
            this.mForceAutoHide = force;
        }
    }
}
