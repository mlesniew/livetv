package com.android.tv.guide;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.android.tv.data.imdb.ImdbRating;
import org.junit.Test;

/** Tests for {@link RatingText}. */
public class RatingTextTest {
    private static final ImdbRating RATING = new ImdbRating("7,2", "2013");

    @Test
    public void tileTitle_ratingIsFirst() {
        assertEquals("★ 7,2 Kamerdyner", RatingText.tileTitle("Kamerdyner", RATING));
    }

    @Test
    public void tileTitle_noRating_titleAlone() {
        assertEquals("Kamerdyner", RatingText.tileTitle("Kamerdyner", null));
    }

    @Test
    public void detail_withYear() {
        assertEquals("IMDb 7,2 (2013)", RatingText.detail(RATING));
    }

    @Test
    public void detail_withoutYear() {
        assertEquals("IMDb 7,2", RatingText.detail(new ImdbRating("7,2", "")));
    }

    @Test
    public void detail_noRating_null() {
        assertNull(RatingText.detail(null));
    }
}
