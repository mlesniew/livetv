package com.android.tv.data.imdb;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Normalizes titles and names. The script that makes the IMDb data file does exactly the same. */
final class TitleText {
    private static final Pattern MARKS = Pattern.compile("\\p{Mn}+");
    private static final Pattern OTHER = Pattern.compile("[^a-z0-9]+");

    private TitleText() {}

    /** Returns {@code text} as lower case ASCII words separated by single spaces. */
    static String normalize(String text) {
        String s = text.toLowerCase(Locale.ROOT).replace('ł', 'l').replace("&", " and ");
        s = MARKS.matcher(Normalizer.normalize(s, Normalizer.Form.NFD)).replaceAll("");
        return OTHER.matcher(s).replaceAll(" ").trim();
    }
}
