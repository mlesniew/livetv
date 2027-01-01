package com.android.tv.data;

import android.content.Context;
import android.database.Cursor;
import android.media.tv.TvContract.Programs;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;
import androidx.annotation.MainThread;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.annotation.WorkerThread;
import com.android.tv.data.api.Program;
import com.android.tv.data.imdb.ImdbMatcher;
import com.android.tv.data.imdb.ImdbRating;
import com.android.tv.data.internet.InternetEpg;
import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Keeps the IMDb ratings of the programmes in the guide.
 *
 * <p>They come from a data file that is built into the APK (see README.md). A background thread
 * matches it with the guide; without the file there are no ratings.
 */
@MainThread
public final class ProgramRatings {
    private static final String TAG = "ProgramRatings";
    private static final String DATA_FILE = "imdb.tsv";
    private static final long MIN_INTERVAL_MILLIS = TimeUnit.MINUTES.toMillis(10);

    @VisibleForTesting static final long NEVER = -1;

    // The guide's own programmes have no descriptions, so the provider is read here again.
    private static final String[] PROJECTION = {
        Programs.COLUMN_TITLE,
        Programs.COLUMN_CANONICAL_GENRE,
        Programs.COLUMN_START_TIME_UTC_MILLIS,
        Programs.COLUMN_END_TIME_UTC_MILLIS,
        Programs.COLUMN_SHORT_DESCRIPTION,
        Programs.COLUMN_LONG_DESCRIPTION,
    };

    private static ProgramRatings sInstance;

    private final Context mContext;
    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private final List<Runnable> mListeners = new ArrayList<>();
    private Map<String, ImdbRating> mRatings = Collections.emptyMap();
    @Nullable private Handler mWorker;
    private boolean mPending;
    private long mLastMatchMillis = NEVER;
    private volatile boolean mHasNoData;

    /** The titles of the last match; used only on the worker thread. */
    private Set<String> mMatchedTitles = Collections.emptySet();

    private ProgramRatings(Context context) {
        mContext = context.getApplicationContext();
    }

    /** Returns the only instance. */
    public static ProgramRatings getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new ProgramRatings(context);
        }
        return sInstance;
    }

    /** Returns the rating of {@code program}, or null when there is none or it is not known yet. */
    @Nullable
    public ImdbRating get(@Nullable Program program) {
        if (program == null || mRatings.isEmpty()) {
            return null;
        }
        return ImdbMatcher.find(
                mRatings,
                program.getTitle(),
                program.getCanonicalGenres(),
                program.getDurationMillis());
    }

    /** Adds a listener that is called on the main thread after a new result. */
    public void addListener(Runnable listener) {
        mListeners.add(listener);
    }

    /** Removes a listener. */
    public void removeListener(Runnable listener) {
        mListeners.remove(listener);
    }

    /** Asks for a new match whenever {@code manager} has new programmes. */
    public void refreshOnUpdatesOf(ProgramDataManager manager) {
        manager.addCallback(
                new ProgramDataManager.Callback() {
                    @Override
                    public void onProgramUpdated() {
                        refresh();
                    }

                    @Override
                    public void onChannelUpdated() {}
                });
    }

    /** Asks for a new match. It runs in the background, at most once in 10 minutes. */
    public void refresh() {
        if (mPending || mHasNoData) {
            return;
        }
        mPending = true;
        mMainHandler.postDelayed(
                this::startMatch,
                delayUntilNextMatch(SystemClock.elapsedRealtime(), mLastMatchMillis));
    }

    /** Returns how long a match must wait when the last one started at {@code lastMillis}. */
    @VisibleForTesting
    static long delayUntilNextMatch(long nowMillis, long lastMillis) {
        return lastMillis == NEVER ? 0 : Math.max(0, lastMillis + MIN_INTERVAL_MILLIS - nowMillis);
    }

    private void startMatch() {
        mPending = false;
        mLastMatchMillis = SystemClock.elapsedRealtime();
        if (mWorker == null) {
            HandlerThread thread = new HandlerThread(TAG, Process.THREAD_PRIORITY_LOWEST);
            thread.start();
            mWorker = new Handler(thread.getLooper());
        }
        mWorker.post(this::match);
    }

    @WorkerThread
    private void match() {
        long start = SystemClock.elapsedRealtime();
        // Open the file first: an APK without it needs no query.
        try (BufferedReader data =
                new BufferedReader(
                        new InputStreamReader(
                                mContext.getAssets().open(DATA_FILE), StandardCharsets.UTF_8))) {
            ImdbMatcher matcher = new ImdbMatcher();
            Set<String> titles = new HashSet<>();
            readProgrammes(matcher, titles);
            if (titles.equals(mMatchedTitles)) {
                return;
            }
            Map<String, ImdbRating> ratings = matcher.match(data);
            mMatchedTitles = titles;
            Log.i(
                    TAG,
                    "Rated " + ratings.size() + " of " + titles.size() + " titles in "
                            + (SystemClock.elapsedRealtime() - start) + " ms");
            mMainHandler.post(() -> onMatched(ratings));
        } catch (FileNotFoundException e) {
            Log.i(TAG, "No IMDb data in this APK");
            mHasNoData = true;
        } catch (IOException | RuntimeException e) {
            // The old result stays, and the next refresh tries again.
            Log.w(TAG, "Cannot match IMDb ratings", e);
        }
    }

    @WorkerThread
    private void readProgrammes(ImdbMatcher matcher, Set<String> titles) {
        InternetEpg internetEpg = InternetEpg.getInstance(mContext);
        if (internetEpg.isEnabled()) {
            for (List<Program> programs : internetEpg.getPrograms(0).values()) {
                for (Program program : programs) {
                    titles.add(program.getTitle());
                    matcher.add(
                            program.getTitle(),
                            program.getCanonicalGenres(),
                            program.getDurationMillis(),
                            join(program.getDescription(), null));
                }
            }
            return;
        }
        try (Cursor cursor =
                mContext.getContentResolver()
                        .query(Programs.CONTENT_URI, PROJECTION, null, null, null)) {
            if (cursor == null) {
                throw new IllegalStateException("No programmes from the provider");
            }
            while (cursor.moveToNext()) {
                String title = cursor.getString(0);
                if (title == null) {
                    continue;
                }
                String description = cursor.getString(4);
                String longDescription = cursor.getString(5);
                EpgText epgText = new EpgText(title, description, longDescription);
                // The same title as in ProgramImpl, because get() looks for it.
                title = epgText.fix(title);
                titles.add(title);
                String genres = cursor.getString(1);
                matcher.add(
                        title,
                        genres == null ? null : Programs.Genres.decode(genres),
                        cursor.getLong(3) - cursor.getLong(2),
                        join(epgText.fix(description), epgText.fix(longDescription)));
            }
        }
    }

    private static String join(@Nullable String first, @Nullable String second) {
        return (first == null ? "" : first) + "\n" + (second == null ? "" : second);
    }

    private void onMatched(Map<String, ImdbRating> ratings) {
        mRatings = ratings;
        for (Runnable listener : new ArrayList<>(mListeners)) {
            listener.run();
        }
    }
}
