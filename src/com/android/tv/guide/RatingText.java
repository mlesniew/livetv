package com.android.tv.guide;

import androidx.annotation.Nullable;
import com.android.tv.data.imdb.ImdbRating;

/** Writes IMDb ratings for the program guide. */
final class RatingText {
    private RatingText() {}

    /** Returns the title for a tile. The rating is first, because a narrow tile cuts the end. */
    static String tileTitle(String title, @Nullable ImdbRating rating) {
        return rating == null ? title : "★ " + rating.score + " " + title;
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
