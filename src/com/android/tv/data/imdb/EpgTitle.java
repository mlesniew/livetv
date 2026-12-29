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

    /** Words that show that the first part of a film title is the name of a programme strand. */
    private static final Pattern STRAND_WORD =
            Pattern.compile(
                    "\\b(?:hit|hity|kino|kina|filmowy|filmowa|filmowe|seans|premiera|klasyka"
                            + "|gwiazda|gwiazdy|gwiazd|gwiazdami|wieczor|piatek|sobota|sobote"
                            + "|niedziela|niedziele)\\b");

    private static final Pattern LAST_NUMERAL = Pattern.compile("(?<= )(?:[2-9]|[ivx]+)$");
    private static final List<String> ROMAN =
            Arrays.asList("", "", "ii", "iii", "iv", "v", "vi", "vii", "viii", "ix");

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
        if (!isSeries) {
            addOtherFilmNames(parts, names);
        }
        if (names.isEmpty()) {
            return null;
        }
        int episode = hasEpisode ? Integer.parseInt(episodeMatcher.group(1)) : 0;
        boolean strict = isSeries && !isMovieGenre && !genreList.contains("FAMILY_KIDS");
        return new EpgTitle(isSeries, names, episode, strict);
    }

    /** Adds the name without an unknown strand, and the names with the other kind of numeral. */
    private static void addOtherFilmNames(List<String> parts, List<String> names) {
        if (parts.size() > 1
                && STRAND_WORD.matcher(TitleText.normalize(parts.get(0))).find()) {
            String rest =
                    TitleText.normalize(
                            String.join(SEPARATOR, parts.subList(1, parts.size())));
            if (!rest.isEmpty()) {
                names.add(rest);
            }
        }
        for (String name : new ArrayList<>(names)) {
            Matcher numeral = LAST_NUMERAL.matcher(name);
            if (!numeral.find()) {
                continue;
            }
            String last = numeral.group();
            int number = ROMAN.indexOf(last);
            if (number > 0) {
                names.add(name.substring(0, numeral.start()) + number);
            } else if (Character.isDigit(last.charAt(0))) {
                names.add(name.substring(0, numeral.start()) + ROMAN.get(last.charAt(0) - '0'));
            }
        }
    }
}
