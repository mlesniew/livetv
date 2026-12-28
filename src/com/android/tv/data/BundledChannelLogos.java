package com.android.tv.data;

import android.content.ContentResolver;
import android.content.Context;
import androidx.annotation.Nullable;
import java.text.Normalizer;
import java.util.Locale;

/** Finds channel logos built into the APK, for tuners that provide none. */
public final class BundledChannelLogos {
    private static final String PREFIX = "logo_";
    private static final String TYPE = "drawable";

    private BundledChannelLogos() {}

    /** Returns the URI of the logo for {@code displayName}, or null if the APK has none. */
    @Nullable
    public static String findUri(Context context, @Nullable String displayName) {
        String name = toResourceName(displayName);
        if (name == null) {
            return null;
        }
        String packageName = context.getPackageName();
        if (context.getResources().getIdentifier(name, TYPE, packageName) == 0) {
            return null;
        }
        return ContentResolver.SCHEME_ANDROID_RESOURCE
                + "://" + packageName + "/" + TYPE + "/" + name;
    }

    /** Returns the drawable name for {@code displayName}, or null if no usable letters remain. */
    @Nullable
    static String toResourceName(@Nullable String displayName) {
        if (displayName == null) {
            return null;
        }
        // NFD splits accents from letters, but "ł" has no decomposition.
        String key = displayName.toLowerCase(Locale.ROOT).replace('ł', 'l');
        key = Normalizer.normalize(key, Normalizer.Form.NFD)
                .replace("+", "plus")
                .replace("&", "and")
                .replaceAll("[^a-z0-9]", "");
        return key.isEmpty() ? null : PREFIX + key;
    }
}
