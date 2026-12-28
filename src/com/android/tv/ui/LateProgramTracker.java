package com.android.tv.ui;

/**
 * Tells when to show the channel banner again because the programme information arrived only after
 * the channel was tuned.
 */
final class LateProgramTracker {
    /** How long after tuning the arriving programme still brings the banner back. */
    static final long WINDOW_MS = 60_000;

    private boolean mWaiting;
    private long mChannelId;
    private long mTunedMs;

    /** Starts over for {@code channelId}; waits only if its programme is not known yet. */
    void onTuned(long channelId, boolean hasProgram, long nowMs) {
        mWaiting = !hasProgram;
        mChannelId = channelId;
        mTunedMs = nowMs;
    }

    /** Returns {@code true} if the banner should be shown now, at most once per tuning. */
    boolean onProgramUpdated(long channelId, boolean hasProgram, long nowMs) {
        if (!mWaiting || channelId != mChannelId || !hasProgram) {
            return false;
        }
        mWaiting = false;
        return nowMs - mTunedMs <= WINDOW_MS;
    }
}
