package com.android.tv.data.internet;

import android.media.tv.TvContract.Programs.Genres;
import androidx.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** Translates the categories of the guide source into the genres of TvContract. */
final class GenreMapper {
    /** The first match wins. */
    private static final Map<Pattern, String> GENRES = new LinkedHashMap<>();

    static {
        add("paradokument|doku-soap", Genres.ENTERTAINMENT);
        add("dokument|documentary|edukac|naukow|historyczn|kurs język", Genres.EDUCATION);
        add("przyrodnicz", Genres.ANIMAL_WILDLIFE);
        add("informacyjn|publicyst|wiadomości|report|^news", Genres.NEWS);
        // A film must stay a film to get a rating.
        add("^film anim", Genres.FAMILY_KIDS + "," + Genres.MOVIES);
        add("dla dzieci|animowan|anime", Genres.FAMILY_KIDS);
        add(
                "sport|piłk|football|soccer|tenis|tennis|hockey|basketball|rugby|narciar|kolarst",
                Genres.SPORTS);
        add("muzy|music|koncert|concert", Genres.MUSIC);
        add("kulinarn|poradnik|mody|ogrodnicz", Genres.LIFE_STYLE);
        add("turystyczn|podróż", Genres.TRAVEL);
        add(
                "^film|^serial|komedi|dramat|telenowela|thriller|horror|western|^fantas",
                Genres.MOVIES);
        add("rozrywk|reality|teleturniej|kabaret|talk.show|widowisko", Genres.ENTERTAINMENT);
    }

    private GenreMapper() {}

    private static void add(String pattern, String genre) {
        GENRES.put(Pattern.compile(pattern), genre);
    }

    /** Returns the genres of {@code category}, or null when it is not known. */
    @Nullable
    static String toCanonical(String category) {
        String lowerCase = category.toLowerCase(Locale.ROOT);
        for (Map.Entry<Pattern, String> genre : GENRES.entrySet()) {
            if (genre.getKey().matcher(lowerCase).find()) {
                return genre.getValue();
            }
        }
        return null;
    }
}
