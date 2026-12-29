package com.android.tv.data.imdb;

/** The IMDb rating of a film or of a whole series. */
public final class ImdbRating {
    /** The rating with a comma, for example {@code 7,2}. */
    public final String score;
    /** The year of the film or of the start of the series; may be empty. */
    public final String year;

    public ImdbRating(String score, String year) {
        this.score = score;
        this.year = year;
    }
}
