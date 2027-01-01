package com.android.tv.data.internet;

import androidx.annotation.Nullable;

/** A programme from the internet. It does not know its channel. */
final class EpgEntry {
    final long startMillis;
    final long endMillis;
    final String title;
    @Nullable final String episodeTitle;
    @Nullable final String description;
    /** Genres in the format of TvContract. */
    @Nullable final String genres;

    EpgEntry(
            long startMillis,
            long endMillis,
            String title,
            @Nullable String episodeTitle,
            @Nullable String description,
            @Nullable String genres) {
        this.startMillis = startMillis;
        this.endMillis = endMillis;
        this.title = title;
        this.episodeTitle = episodeTitle;
        this.description = description;
        this.genres = genres;
    }

    EpgEntry endingAt(long millis) {
        return new EpgEntry(startMillis, millis, title, episodeTitle, description, genres);
    }
}
