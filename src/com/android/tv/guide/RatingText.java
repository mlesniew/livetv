package com.android.tv.guide;

import androidx.annotation.Nullable;
import com.android.tv.data.imdb.ImdbRating;

/** Writes IMDb ratings for the program guide. */
final class RatingText {
    private RatingText() {}

    /** Returns the rating for a tile, or null when there is none. */
    @Nullable
    static String tile(@Nullable ImdbRating rating) {
        return rating == null ? null : "★ " + rating.score;
    }

    /** Returns the rating for the details, or null when there is none. */
    @Nullable
    static String detail(@Nullable ImdbRating rating) {
        if (rating == null) {
            return null;
        }
        String text = "IMDb " + rating.score;
        return rating.year.isEmpty() ? text : text + " (" + rating.year + ")";
    }
}
