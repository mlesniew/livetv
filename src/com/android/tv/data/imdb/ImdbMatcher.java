package com.android.tv.data.imdb;

import androidx.annotation.Nullable;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds the IMDb ratings of programmes from the guide.
 *
 * <p>A wrong rating is worse than none, so an uncertain match gives nothing. The number of votes
 * alone never decides between titles. Each line of the data file has these fields, separated by
 * tabs: kind (f or s), rating, votes, year, number of episodes of a series or minutes of a film
 * (0 = unknown), titles, people, characters. The last three are normalized as in {@link TitleText}
 * and separated by {@code |}. People are full names and are given only for films. Characters are
 * words from their names, given for series and for films that share a title with another film.
 */
public final class ImdbMatcher {
    private static final int MIN_VOTES = 50;
    private static final int MIN_CHARACTER_HITS = 2;
    private static final int MAX_EPISODES_RATIO = 3;
    /** How many times more votes a film needs than others that fit the description as well. */
    private static final int MIN_VOTES_RATIO = 10;
    /** A film may be a little shorter on TV than in IMDb. */
    private static final double MIN_LENGTH_RATIO = 0.95;
    private static final int FIELD_COUNT = 8;

    private static final Pattern PARENTHESES = Pattern.compile("\\(([^()]*)\\)");
    private static final Pattern RATING = Pattern.compile("\\d{1,2}\\.\\d");

    /** All programmes that share the same names. */
    private static final class Group {
        final List<String> names;
        final boolean isSeries;
        final Set<String> keys = new HashSet<>();
        final Set<String> descriptions = new LinkedHashSet<>();
        int lastEpisode;
        long durationMillis;
        boolean strict;

        Group(List<String> names, boolean isSeries) {
            this.names = names;
            this.isSeries = isSeries;
        }

        void add(Group other) {
            keys.addAll(other.keys);
            descriptions.addAll(other.descriptions);
            lastEpisode = Math.max(lastEpisode, other.lastEpisode);
            durationMillis = Math.max(durationMillis, other.durationMillis);
            strict |= other.strict;
        }
    }

    /** A title from the data file. */
    private static final class Candidate {
        final String rating;
        final int votes;
        final String year;
        /** The number of episodes of a series, or of minutes of a film. */
        final int length;

        final Set<String> people;
        final Set<String> characters;

        Candidate(
                String rating,
                int votes,
                String year,
                int length,
                Set<String> people,
                Set<String> characters) {
            this.rating = rating;
            this.votes = votes;
            this.year = year;
            this.length = length;
            this.people = people;
            this.characters = characters;
        }

        boolean hasTooFewEpisodesFor(int episode) {
            return length > 0 && episode > MAX_EPISODES_RATIO * length;
        }

        boolean isTooLongFor(long durationMillis) {
            return TimeUnit.MINUTES.toMillis(length) * MIN_LENGTH_RATIO > durationMillis;
        }
    }

    private final Map<String, Group> mGroups = new LinkedHashMap<>();

    /** Adds a programme from the guide. Programmes that get no rating are ignored. */
    public void add(
            @Nullable String title,
            @Nullable String[] genres,
            long durationMillis,
            @Nullable String description) {
        EpgTitle parsed = EpgTitle.parse(title, genres, durationMillis);
        if (parsed == null) {
            return;
        }
        String id = key(String.join("|", parsed.names), parsed.isSeries);
        Group group = mGroups.get(id);
        if (group == null) {
            group = new Group(parsed.names, parsed.isSeries);
            mGroups.put(id, group);
        }
        group.keys.add(key(title, parsed.isSeries));
        group.lastEpisode = Math.max(group.lastEpisode, parsed.episode);
        group.durationMillis = Math.max(group.durationMillis, durationMillis);
        group.strict |= parsed.strict;
        if (description != null) {
            group.descriptions.add(description);
        }
    }

    /** Returns the key of a programme title in the result of {@link #match}. */
    public static String key(String title, boolean isSeries) {
        return (isSeries ? "s:" : "f:") + title;
    }

    /** Returns the rating of a programme from the result of {@link #match}, or null. */
    @Nullable
    public static ImdbRating find(
            Map<String, ImdbRating> ratings,
            @Nullable String title,
            @Nullable String[] genres,
            long durationMillis) {
        ImdbRating rating = ratings.get(key(title, true));
        if (rating == null) {
            rating = ratings.get(key(title, false));
        }
        // Another programme with the same title may be of a kind that gets no rating. Reading the
        // title is slow, so do it only for titles that have one.
        return rating == null || EpgTitle.parse(title, genres, durationMillis) == null
                ? null
                : rating;
    }

    /** Reads {@code data} once and returns the ratings by {@link #key}. */
    public Map<String, ImdbRating> match(BufferedReader data) throws IOException {
        Map<String, List<Candidate>> candidates = new HashMap<>();
        Set<String> wantedPeople = new HashSet<>();
        for (Group group : mGroups.values()) {
            for (String name : group.names) {
                candidates.put(key(name, group.isSeries), new ArrayList<>());
            }
            if (!group.isSeries) {
                wantedPeople.addAll(peopleIn(group.descriptions));
            }
        }
        Set<String> knownPeople = new HashSet<>();
        String line;
        while ((line = data.readLine()) != null) {
            readLine(line, candidates, wantedPeople, knownPeople);
        }

        Map<String, ImdbRating> result = new HashMap<>();
        for (Map.Entry<String, Group> entry : groupsByFoundName(candidates).entrySet()) {
            Group group = entry.getValue();
            List<Candidate> found = candidates.get(entry.getKey());
            Candidate winner =
                    group.isSeries ? pickSeries(group, found) : pickFilm(group, found, knownPeople);
            if (winner == null || winner.votes < MIN_VOTES || winner.rating.isEmpty()) {
                continue;
            }
            ImdbRating rating = new ImdbRating(winner.rating.replace('.', ','), winner.year);
            for (String key : group.keys) {
                result.put(key, rating);
            }
        }
        return result;
    }

    private static void readLine(
            String line,
            Map<String, List<Candidate>> candidates,
            Set<String> wantedPeople,
            Set<String> knownPeople) {
        String[] fields = line.split("\t", -1);
        if (fields.length != FIELD_COUNT) {
            return;
        }
        boolean isSeries = fields[0].equals("s");
        String rating = fields[1];
        int votes;
        int length;
        try {
            votes = Integer.parseInt(fields[2]);
            length = Integer.parseInt(fields[4]);
        } catch (NumberFormatException e) {
            return;
        }
        if (!isSeries && !fields[0].equals("f")
                || !rating.isEmpty() && !RATING.matcher(rating).matches()) {
            return;
        }

        String[] people = null;
        if (!isSeries && !wantedPeople.isEmpty()) {
            people = fields[6].split("\\|");
            for (String person : people) {
                if (wantedPeople.contains(person)) {
                    knownPeople.add(person);
                }
            }
        }
        Candidate candidate = null;
        for (String title : fields[5].split("\\|")) {
            List<Candidate> found = candidates.get(key(title, isSeries));
            if (found == null) {
                continue;
            }
            if (candidate == null) {
                candidate =
                        new Candidate(
                                rating,
                                votes,
                                fields[3],
                                length,
                                setOf(people != null ? people : fields[6].split("\\|")),
                                setOf(fields[7].split("\\|")));
            }
            if (!found.contains(candidate)) {
                found.add(candidate);
            }
        }
    }

    private static Set<String> setOf(String[] items) {
        Set<String> result = new HashSet<>(Arrays.asList(items));
        result.remove("");
        return result;
    }

    /** Joins the groups whose first name with any candidate is the same. */
    private Map<String, Group> groupsByFoundName(Map<String, List<Candidate>> candidates) {
        Map<String, Group> result = new LinkedHashMap<>();
        for (Group group : mGroups.values()) {
            for (String name : group.names) {
                String key = key(name, group.isSeries);
                if (candidates.get(key).isEmpty()) {
                    continue;
                }
                Group joined = result.get(key);
                if (joined == null) {
                    joined = new Group(group.names, group.isSeries);
                    result.put(key, joined);
                }
                joined.add(group);
                break;
            }
        }
        return result;
    }

    @Nullable
    private static Candidate pickFilm(
            Group group, List<Candidate> candidates, Set<String> knownPeople) {
        Set<String> actors = peopleIn(group.descriptions);
        actors.retainAll(knownPeople);
        if (actors.isEmpty()) {
            return candidates.size() == 1
                    ? candidates.get(0)
                    : pickFilmWithoutActors(group, candidates);
        }
        Candidate winner = null;
        for (Candidate candidate : candidates) {
            Set<String> common = new HashSet<>(candidate.people);
            common.retainAll(actors);
            if (common.isEmpty()) {
                continue;
            }
            if (winner != null) {
                return null;
            }
            winner = candidate;
        }
        return winner;
    }

    /** Picks one of several films when the description names no actors in parentheses. */
    @Nullable
    private static Candidate pickFilmWithoutActors(Group group, List<Candidate> candidates) {
        List<String> texts = new ArrayList<>();
        for (String description : group.descriptions) {
            texts.add(TitleText.normalize(description));
        }
        List<Candidate> named = new ArrayList<>();
        for (Candidate candidate : candidates) {
            if (isAnyoneNamedIn(candidate.people, texts)) {
                named.add(candidate);
            }
        }
        if (named.size() == 1) {
            return named.get(0);
        }
        TreeSet<String> words = wordsOf(group.descriptions);
        if (mostHits(candidates, words) >= MIN_CHARACTER_HITS) {
            Candidate winner = pickByCharacters(candidates, words);
            if (winner != null) {
                return winner;
            }
        }

        List<Candidate> possible = new ArrayList<>();
        for (Candidate candidate : candidates) {
            if (!candidate.isTooLongFor(group.durationMillis)) {
                possible.add(candidate);
            }
        }
        if (possible.size() < 2) {
            return possible.isEmpty() ? null : possible.get(0);
        }
        // All that is left is the same story filmed again: the popular version is shown, but only
        // when the description fits it.
        Collections.sort(possible, (a, b) -> Integer.compare(b.votes, a.votes));
        Candidate first = possible.get(0);
        int hits = characterHits(first.characters, words);
        return hits > 0
                        && hits == mostHits(candidates, words)
                        && first.votes >= (long) MIN_VOTES_RATIO * possible.get(1).votes
                ? first
                : null;
    }

    /** Returns whether a text has the full name of any of {@code people}, in any case. */
    private static boolean isAnyoneNamedIn(Set<String> people, List<String> texts) {
        for (String person : people) {
            if (person.indexOf(' ') < 0) {
                continue;
            }
            StringBuilder regex = new StringBuilder("\\b");
            for (String word : person.split(" ")) {
                if (regex.length() > 2) {
                    regex.append(' ');
                }
                // The end of a Polish name changes, as in "Filip Bajon" and "Filipa Bajona".
                boolean endsWithVowel = word.length() > 3 && "aeiouy".indexOf(lastOf(word)) >= 0;
                regex.append(endsWithVowel ? word.substring(0, word.length() - 1) : word)
                        .append(word.length() > 2 ? "[a-z]{0,3}\\b" : "\\b");
            }
            Pattern pattern = null;
            String start = person.substring(0, Math.min(3, person.indexOf(' ')));
            for (String text : texts) {
                if (!text.contains(start)) {
                    continue;
                }
                if (pattern == null) {
                    pattern = Pattern.compile(regex.toString());
                }
                if (pattern.matcher(text).find()) {
                    return true;
                }
            }
        }
        return false;
    }

    private static char lastOf(String word) {
        return word.charAt(word.length() - 1);
    }

    @Nullable
    private static Candidate pickSeries(Group group, List<Candidate> candidates) {
        Candidate winner =
                candidates.size() == 1 ? candidates.get(0) : pickSeriesOfSeveral(group, candidates);
        if (winner != null && group.strict && winner.hasTooFewEpisodesFor(group.lastEpisode)) {
            return null;
        }
        return winner;
    }

    @Nullable
    private static Candidate pickSeriesOfSeveral(Group group, List<Candidate> candidates) {
        TreeSet<String> words = wordsOf(group.descriptions);
        if (mostHits(candidates, words) >= MIN_CHARACTER_HITS) {
            return pickByCharacters(candidates, words);
        }
        Candidate left = null;
        for (Candidate candidate : candidates) {
            if (candidate.hasTooFewEpisodesFor(group.lastEpisode)) {
                continue;
            }
            if (left != null) {
                return null;
            }
            left = candidate;
        }
        return left;
    }

    private static TreeSet<String> wordsOf(Collection<String> descriptions) {
        TreeSet<String> words = new TreeSet<>();
        for (String description : descriptions) {
            words.addAll(Arrays.asList(TitleText.normalize(description).split(" ")));
        }
        return words;
    }

    private static int mostHits(List<Candidate> candidates, TreeSet<String> words) {
        int most = 0;
        for (Candidate candidate : candidates) {
            most = Math.max(most, characterHits(candidate.characters, words));
        }
        return most;
    }

    /** Returns the candidate with at least twice as many characters as any other, or null. */
    @Nullable
    private static Candidate pickByCharacters(List<Candidate> candidates, TreeSet<String> words) {
        Candidate best = null;
        int bestHits = -1;
        int nextHits = -1;
        for (Candidate candidate : candidates) {
            int hits = characterHits(candidate.characters, words);
            if (hits > bestHits) {
                nextHits = bestHits;
                best = candidate;
                bestHits = hits;
            } else if (hits > nextHits) {
                nextHits = hits;
            }
        }
        return bestHits >= 2 * nextHits ? best : null;
    }

    /** Counts the character words that occur in {@code words}, also with another case ending. */
    private static int characterHits(Collection<String> characters, TreeSet<String> words) {
        int hits = 0;
        for (String character : characters) {
            int length = Math.min(character.length(), Math.max(4, character.length() - 1));
            String start = character.substring(0, length);
            String word = words.ceiling(start);
            if (word != null && word.startsWith(start)) {
                hits++;
            }
        }
        return hits;
    }

    /** Returns the normalized names that the descriptions give in parentheses. */
    private static Set<String> peopleIn(Collection<String> descriptions) {
        Set<String> result = new HashSet<>();
        for (String description : descriptions) {
            Matcher matcher = PARENTHESES.matcher(description);
            while (matcher.find()) {
                for (String part : matcher.group(1).split(",")) {
                    String name = TitleText.normalize(part);
                    if (name.indexOf(' ') > 0) {
                        result.add(name);
                    }
                }
            }
        }
        return result;
    }
}
