package com.android.tv.data.internet;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Compares the channel names of the tuner with those of a guide source. */
final class ChannelName {
    private static final Pattern SEPARATOR = Pattern.compile("[._\\-]");
    private static final Pattern NOT_ASCII = Pattern.compile("[^\\x00-\\x7F]");
    private static final Pattern EXTRA_WORD =
            Pattern.compile("\\b(?:hd|fhd|uhd|4k|sd|pl|tv|poland|polska)\\b");
    private static final Pattern EXTRA_CHARACTER = Pattern.compile("[^a-z0-9+]");

    private ChannelName() {}

    /** Returns a form of {@code name} that is equal for all spellings; it can be empty. */
    static String normalize(String name) {
        String ascii =
                Normalizer.normalize(
                        name.replace('ł', 'l').replace('Ł', 'L'), Normalizer.Form.NFKD);
        ascii = NOT_ASCII.matcher(ascii).replaceAll("").toLowerCase(Locale.ROOT);
        ascii = SEPARATOR.matcher(ascii).replaceAll(" ");
        ascii = EXTRA_WORD.matcher(ascii).replaceAll(" ");
        return EXTRA_CHARACTER.matcher(ascii).replaceAll("");
    }
}
