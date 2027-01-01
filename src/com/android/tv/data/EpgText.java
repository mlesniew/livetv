package com.android.tv.data;

import androidx.annotation.Nullable;
import java.nio.charset.Charset;
import java.util.regex.Pattern;

/**
 * Repairs the Polish letters of one programme.
 *
 * <p>The tuner app of some boxes reads ISO-8859-13 text as ISO-8859-2 on some channels, so "się"
 * becomes "sić". Such a word alone looks correct; other texts of the programme reveal the error.
 */
final class EpgText {
    private static final Charset ACTUAL = Charset.forName("ISO-8859-13");
    private static final Charset ASSUMED = Charset.forName("ISO-8859-2");

    /** The wrong forms of ą and ć. */
    private static final Pattern WRONG = Pattern.compile("[ŕăŔĂ]");

    /** The wrong forms of ł, ś and ż. Czech titles have them too: only a description counts. */
    private static final Pattern MAYBE_WRONG = Pattern.compile("[ůúýŮÚÝ]");

    /**
     * Polish, Czech and Slovak letters that appear only in correct text. Ą and Ľ are not here: they
     * are the wrong forms of quotation marks.
     */
    private static final Pattern CORRECT =
            Pattern.compile("[ąłśźżŁŚŹŻáčďěíľĺňôřšťžÁČĎĚÍĹŇÔŘŠŤŽ]");

    private final boolean mIsWrong;

    EpgText(@Nullable String title, String... descriptions) {
        String description = "";
        for (String text : descriptions) {
            if (text != null) {
                description += text;
            }
        }
        String all = title + description;
        mIsWrong =
                (WRONG.matcher(all).find() || MAYBE_WRONG.matcher(description).find())
                        && !CORRECT.matcher(all).find();
    }

    /** Returns {@code text}, which belongs to the same programme, with correct letters. */
    @Nullable
    String fix(@Nullable String text) {
        if (!mIsWrong || text == null || !ASSUMED.newEncoder().canEncode(text)) {
            return text;
        }
        return new String(text.getBytes(ASSUMED), ACTUAL);
    }
}
