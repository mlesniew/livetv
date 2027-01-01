package com.android.tv.data.internet;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;
import android.util.AtomicFile;
import android.util.Log;
import androidx.annotation.AnyThread;
import androidx.annotation.MainThread;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.annotation.WorkerThread;
import com.android.tv.TvSingletons;
import com.android.tv.data.ChannelDataManager;
import com.android.tv.data.ProgramDataManager;
import com.android.tv.data.ProgramImpl;
import com.android.tv.data.api.Channel;
import com.android.tv.data.api.Program;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.zip.GZIPInputStream;

/**
 * The programmes from the internet. When they are enabled, the guide uses them instead of the
 * programmes from the tuner; the two are never mixed.
 */
public final class InternetEpg {
    private static final String TAG = "InternetEpg";
    private static final String SOURCE = "https://epg.ovh/pl.gz";
    private static final String FILE_NAME = "internet_epg.bin";
    private static final String PREFS_NAME = "internet_epg";
    private static final String PREF_ENABLED = "enabled";
    private static final String PREF_LAST_CHECK = "last_check";
    private static final int TIMEOUT_MILLIS = (int) TimeUnit.SECONDS.toMillis(30);
    private static final long ATTEMPT_INTERVAL_MILLIS = TimeUnit.HOURS.toMillis(1);
    private static final long CHECK_INTERVAL_MILLIS = TimeUnit.DAYS.toMillis(1);

    /** The guide also shows programmes that ended a moment ago. */
    private static final long KEPT_PAST_MILLIS = TimeUnit.HOURS.toMillis(2);

    private static InternetEpg sInstance;

    private final ChannelDataManager mChannelDataManager;
    private final SharedPreferences mPrefs;
    private final AtomicFile mFile;
    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private final Runnable mCheckHourly = this::checkHourly;
    private ProgramDataManager mProgramDataManager;
    @Nullable private Handler mWorker;
    private volatile boolean mEnabled;
    @Nullable private volatile InternetEpgFile mData;

    // Used only on the main thread.
    private boolean mFileRead;
    private boolean mChecking;
    private Set<String> mAttemptedNames = Collections.emptySet();
    private long mLastAttemptMillis;

    private InternetEpg(Context context) {
        mChannelDataManager = TvSingletons.getSingletons(context).getChannelDataManager();
        mPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        mFile = new AtomicFile(new File(context.getFilesDir(), FILE_NAME));
        mEnabled = mPrefs.getBoolean(PREF_ENABLED, false);
    }

    /** Returns the only instance. */
    @AnyThread
    public static synchronized InternetEpg getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new InternetEpg(context.getApplicationContext());
        }
        return sInstance;
    }

    /** Returns whether the guide must use these programmes. */
    @AnyThread
    public boolean isEnabled() {
        return mEnabled;
    }

    /** Chooses between these programmes and those from the tuner. */
    @MainThread
    public void setEnabled(boolean enabled) {
        if (mEnabled == enabled) {
            return;
        }
        mEnabled = enabled;
        mPrefs.edit().putBoolean(PREF_ENABLED, enabled).apply();
        if (enabled) {
            mAttemptedNames = Collections.emptySet();
            readFile();
        } else {
            mMainHandler.removeCallbacks(mCheckHourly);
            mData = null;
        }
        mProgramDataManager.reloadFromNewSource();
    }

    /** Keeps the programmes up to date and tells {@code programDataManager} about new ones. */
    @MainThread
    public void start(ProgramDataManager programDataManager) {
        mProgramDataManager = programDataManager;
        mChannelDataManager.addListener(
                new ChannelDataManager.Listener() {
                    @Override
                    public void onLoadFinished() {
                        onChannelsChanged();
                    }

                    @Override
                    public void onChannelListUpdated() {
                        onChannelsChanged();
                    }

                    @Override
                    public void onChannelBrowsableChanged() {}
                });
        if (mEnabled) {
            readFile();
        }
    }

    /** Returns the programme of the channel at the given time, or null when it is not known. */
    @AnyThread
    @Nullable
    public Program getProgramAt(long channelId, long timeMillis) {
        Channel channel = mChannelDataManager.getChannel(channelId);
        for (EpgEntry entry : getEntries(channel)) {
            if (entry.startMillis <= timeMillis && timeMillis < entry.endMillis) {
                return toProgram(channelId, entry);
            }
        }
        return null;
    }

    /** Returns the programmes that end after the given time, by channel ID. */
    @AnyThread
    public Map<Long, ArrayList<Program>> getPrograms(long endsAfterMillis) {
        Map<Long, ArrayList<Program>> result = new HashMap<>();
        for (Channel channel : mChannelDataManager.getChannelList()) {
            ArrayList<Program> programs = new ArrayList<>();
            for (EpgEntry entry : getEntries(channel)) {
                if (entry.endMillis > endsAfterMillis) {
                    programs.add(toProgram(channel.getId(), entry));
                }
            }
            if (!programs.isEmpty()) {
                result.put(channel.getId(), programs);
            }
        }
        return result;
    }

    private List<EpgEntry> getEntries(@Nullable Channel channel) {
        InternetEpgFile data = mData;
        if (data == null || channel == null || channel.getDisplayName() == null) {
            return Collections.emptyList();
        }
        List<EpgEntry> entries =
                data.entries.get(ChannelName.normalize(channel.getDisplayName()));
        return entries == null ? Collections.emptyList() : entries;
    }

    private static Program toProgram(long channelId, EpgEntry entry) {
        // Negative, so that it is never the ID of a programme in TvProvider.
        long id =
                -((TimeUnit.MILLISECONDS.toMinutes(entry.startMillis) << 20)
                        | (channelId & 0xFFFFF));
        return new ProgramImpl.Builder()
                .setId(id)
                .setChannelId(channelId)
                .setTitle(entry.title)
                .setEpisodeTitle(entry.episodeTitle)
                .setDescription(entry.description)
                .setCanonicalGenres(entry.genres)
                .setStartTimeUtcMillis(entry.startMillis)
                .setEndTimeUtcMillis(entry.endMillis)
                // The DVR looks for programmes in TvProvider and would delete such a recording.
                .setRecordingProhibited(true)
                .build();
    }

    @MainThread
    private void onChannelsChanged() {
        if (mEnabled) {
            mProgramDataManager.reloadFromNewSource();
            check();
        }
    }

    @MainThread
    private void readFile() {
        mFileRead = false;
        runOnWorker(
                () -> {
                    InternetEpgFile data = null;
                    try (InputStream stream = mFile.openRead()) {
                        data = InternetEpgFile.read(stream);
                    } catch (FileNotFoundException e) {
                        Log.i(TAG, "Nothing downloaded yet");
                    } catch (IOException | RuntimeException e) {
                        Log.w(TAG, "Cannot read the downloaded programmes", e);
                    }
                    InternetEpgFile result = data;
                    mMainHandler.post(() -> onFileRead(result));
                });
    }

    @MainThread
    private void onFileRead(@Nullable InternetEpgFile data) {
        if (!mEnabled) {
            return;
        }
        mFileRead = true;
        mData = data;
        mProgramDataManager.reloadFromNewSource();
        checkHourly();
    }

    @MainThread
    private void checkHourly() {
        mMainHandler.removeCallbacks(mCheckHourly);
        mMainHandler.postDelayed(mCheckHourly, ATTEMPT_INTERVAL_MILLIS);
        check();
    }

    /** Downloads the programmes when it is time or when there are new channels. */
    @MainThread
    private void check() {
        if (!mFileRead || mChecking || !mChannelDataManager.isDbLoadFinished()) {
            return;
        }
        Set<String> names = getChannelNames();
        InternetEpgFile data = mData;
        boolean hasAllChannels = data != null && data.names.containsAll(names);
        if (names.isEmpty()
                || (hasAllChannels
                        && !isDue(
                                System.currentTimeMillis(), mPrefs.getLong(PREF_LAST_CHECK, 0)))) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (names.equals(mAttemptedNames)
                && now - mLastAttemptMillis < ATTEMPT_INTERVAL_MILLIS) {
            return;
        }
        mAttemptedNames = names;
        mLastAttemptMillis = now;
        mChecking = true;
        runOnWorker(() -> download(names, hasAllChannels ? data : null));
    }

    private Set<String> getChannelNames() {
        Set<String> names = new HashSet<>();
        for (Channel channel : mChannelDataManager.getChannelList()) {
            if (channel.getDisplayName() != null) {
                names.add(ChannelName.normalize(channel.getDisplayName()));
            }
        }
        names.remove("");
        return names;
    }

    /** Returns whether the source must be checked; a check in the future means a wrong clock. */
    @VisibleForTesting
    static boolean isDue(long nowMillis, long lastCheckMillis) {
        return lastCheckMillis > nowMillis
                || nowMillis - lastCheckMillis >= CHECK_INTERVAL_MILLIS;
    }

    /** Downloads the programmes, unless the source is the same as that of {@code current}. */
    @WorkerThread
    private void download(Set<String> names, @Nullable InternetEpgFile current) {
        long start = SystemClock.elapsedRealtime();
        InternetEpgFile result = null;
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(SOURCE).openConnection();
            connection.setConnectTimeout(TIMEOUT_MILLIS);
            connection.setReadTimeout(TIMEOUT_MILLIS);
            if (current != null && current.etag != null) {
                connection.setRequestProperty("If-None-Match", current.etag);
            }
            int code = connection.getResponseCode();
            if (code == HttpURLConnection.HTTP_NOT_MODIFIED && current != null) {
                result = current;
            } else if (code == HttpURLConnection.HTTP_OK) {
                Map<String, List<EpgEntry>> entries;
                try (InputStream stream =
                        new BufferedInputStream(
                                new GZIPInputStream(connection.getInputStream(), 1 << 16))) {
                    entries =
                            XmltvReader.read(
                                    stream, names, System.currentTimeMillis() - KEPT_PAST_MILLIS);
                }
                if (entries.isEmpty()) {
                    throw new IOException("No programmes for any channel");
                }
                result = new InternetEpgFile(connection.getHeaderField("ETag"), names, entries);
                writeFile(result);
            } else {
                throw new IOException("HTTP " + code);
            }
            Log.i(
                    TAG,
                    (result == current ? "No change" : "Programmes for " + result.entries.size())
                            + " of " + names.size() + " channels in "
                            + (SystemClock.elapsedRealtime() - start) + " ms");
        } catch (IOException | RuntimeException e) {
            // The old programmes stay, and the next attempt is in an hour.
            Log.w(TAG, "Cannot download programmes", e);
            result = null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
        InternetEpgFile data = result;
        mMainHandler.post(() -> onDownloaded(data));
    }

    @WorkerThread
    private void writeFile(InternetEpgFile data) throws IOException {
        FileOutputStream stream = mFile.startWrite();
        try {
            data.write(stream);
            mFile.finishWrite(stream);
        } catch (IOException e) {
            mFile.failWrite(stream);
            throw e;
        }
    }

    @MainThread
    private void onDownloaded(@Nullable InternetEpgFile data) {
        mChecking = false;
        if (data == null) {
            return;
        }
        mPrefs.edit().putLong(PREF_LAST_CHECK, System.currentTimeMillis()).apply();
        if (mEnabled && mData != data) {
            mData = data;
            mProgramDataManager.reloadFromNewSource();
        }
    }

    @MainThread
    private void runOnWorker(Runnable task) {
        if (mWorker == null) {
            HandlerThread thread = new HandlerThread(TAG, Process.THREAD_PRIORITY_BACKGROUND);
            thread.start();
            mWorker = new Handler(thread.getLooper());
        }
        mWorker.post(task);
    }
}
