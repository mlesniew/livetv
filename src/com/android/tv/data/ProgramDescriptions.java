package com.android.tv.data;

import androidx.annotation.Nullable;
import com.android.tv.data.api.BaseProgram;

/** Picks the programme description to show: many tuners fill only the long one. */
public final class ProgramDescriptions {
    private ProgramDescriptions() {}

    /** Returns the description to show for {@code program}, or an empty string. */
    public static String forDisplay(BaseProgram program) {
        return choose(program.getDescription(), program.getLongDescription());
    }

    /** Returns {@code shortText} unless it is blank, then {@code longText}; never null. */
    static String choose(@Nullable String shortText, @Nullable String longText) {
        if (!isBlank(shortText)) {
            return shortText;
        }
        return isBlank(longText) ? "" : longText;
    }

    private static boolean isBlank(@Nullable String text) {
        return text == null || text.trim().isEmpty();
    }
}
