package com.android.tv.data.imdb;

import androidx.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The film or series name read from the title of a programme in the guide. */
final class EpgTitle {
    private static final long MIN_FILM_MILLIS = TimeUnit.MINUTES.toMillis(70);
    private static final String SEPARATOR = " - ";

    private static final Pattern EPISODE =
            Pattern.compile("(?<![\\p{L}\\d])(?i:odc)\\.\\s*(\\d{1,6})");
    private static final Pattern SEASON =
            Pattern.compile(
                    "(?<![\\p{L}\\d])(?:(?i:s)\\.\\s*|(?i:seria|sezon)\\s+)"
                            + "(?:\\d+|[IVXLC]+)(?![\\p{L}\\d])");
    private static final Pattern NAME_END = Pattern.compile("[\\s\\-,.:(]+$");

    /** Names of programme strands that some channels put before the title, normalized. */
    private static final Set<String> STRANDS =
            new HashSet<>(
                    Arrays.asList(
                            "wieczorynka",
                            "dla nieslyszacych",
                            "angielskie sniadanie",
                            "serialowa nostalgia",
                            "od ucha do ucha",
                            "kino nocne",
                            "kino mocnych wrazen",
                            "hit na sobote",
                            "gwiazdy w poludnie",
                            "bilet do kina",
                            "klasyka kina",
                            "retro kino",
                            "panorama kina polskiego",
                            "na wschod od hollywood",
                            "zakochana jedynka"));

    final boolean isSeries;
    /** Normalized names, in the order to try. */
    final List<String> names;
    /** The episode number, or 0 when there is none. */
    final int episode;
    /** Whether this is a series of a genre where a match by the title alone is less certain. */
    final boolean strict;

    private EpgTitle(boolean isSeries, List<String> names, int episode, boolean strict) {
        this.isSeries = isSeries;
        this.names = Collections.unmodifiableList(names);
        this.episode = episode;
        this.strict = strict;
    }

    /** Reads {@code title}; returns null when the programme gets no rating. */
    @Nullable
    static EpgTitle parse(@Nullable String title, @Nullable String[] genres, long durationMillis) {
        List<String> genreList = genres == null ? Collections.emptyList() : Arrays.asList(genres);
        if (title == null || genreList.contains("NEWS")) {
            return null;
        }
        Matcher episodeMatcher = EPISODE.matcher(title);
        Matcher seasonMatcher = SEASON.matcher(title);
        boolean hasEpisode = episodeMatcher.find();
        boolean hasSeason = seasonMatcher.find();
        boolean isSeries = hasEpisode || hasSeason;
        boolean isMovieGenre = genreList.contains("MOVIES");
        if (!isSeries && (!isMovieGenre || durationMillis < MIN_FILM_MILLIS)) {
            return null;
        }

        String name = title;
        if (isSeries) {
            int end =
                    Math.min(
                            hasEpisode ? episodeMatcher.start() : title.length(),
                            hasSeason ? seasonMatcher.start() : title.length());
            name = NAME_END.matcher(title.substring(0, end)).replaceAll("");
        }
        List<String> parts = Arrays.asList(name.split(SEPARATOR));
        while (parts.size() > 1 && STRANDS.contains(TitleText.normalize(parts.get(0)))) {
            parts = parts.subList(1, parts.size());
        }

        List<String> names = new ArrayList<>();
        int shortest = isSeries ? 1 : parts.size();
        for (int count = parts.size(); count >= shortest && count > 0; count--) {
            String candidate = TitleText.normalize(String.join(SEPARATOR, parts.subList(0, count)));
            if (!candidate.isEmpty() && !names.contains(candidate)) {
                names.add(candidate);
            }
        }
        if (names.isEmpty()) {
            return null;
        }
        int episode = hasEpisode ? Integer.parseInt(episodeMatcher.group(1)) : 0;
        boolean strict = isSeries && !isMovieGenre && !genreList.contains("FAMILY_KIDS");
        return new EpgTitle(isSeries, names, episode, strict);
    }
}
