package com.android.tv.data.imdb;

import static com.android.tv.data.imdb.TitleText.normalize;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Tests for {@link TitleText}. */
public class TitleTextTest {
    @Test
    public void normalize_dropsCaseDiacriticsAndPunctuation() {
        assertEquals("zolc and spolka 2", normalize(" Żółć & Spółka: 2"));
    }

    @Test
    public void normalize_onlyPunctuation_empty() {
        assertEquals("", normalize(" - ?! "));
    }
}
