package com.android.tv.data.imdb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.Test;

/** Tests for {@link ImdbMatcher}. */
public class ImdbMatcherTest {
    private static final long DURATION = TimeUnit.MINUTES.toMillis(100);
    private static final String[] MOVIES = {"MOVIES"};
    private static final String[] EDUCATION = {"EDUCATION"};

    private static final String JOKER = "f\t8.3\t1500000\t2019\t0\tjoker\tjoaquin phoenix\t";
    private static final String WILD_CARD =
            "f\t5.6\t60000\t2015\t0\tjoker|wild card\tjason statham|sofia vergara\t";
    private static final String CASUALTY =
            "s\t6.3\t2500\t1986\t1422\tna sygnale|casualty\t\tcharlie|fairhead";
    private static final String NA_SYGNALE =
            "s\t5.1\t120\t2014\t542\tna sygnale\t\tbanach|artur|gora";

    private final ImdbMatcher mMatcher = new ImdbMatcher();

    private Map<String, ImdbRating> match(String... lines) throws IOException {
        return mMatcher.match(new BufferedReader(new StringReader(String.join("\n", lines))));
    }

    private void addFilm(String title, String description) {
        mMatcher.add(title, MOVIES, DURATION, description);
    }

    private static void assertRating(
            String score, String year, Map<String, ImdbRating> ratings, String key) {
        ImdbRating rating = ratings.get(key);
        assertTrue("no rating for " + key, rating != null);
        assertEquals(score, rating.score);
        assertEquals(year, rating.year);
    }

    private static String film(String title) {
        return ImdbMatcher.key(title, false);
    }

    private static String series(String title) {
        return ImdbMatcher.key(title, true);
    }

    @Test
    public void film_oneCandidate() throws IOException {
        addFilm("Kamerdyner", null);
        assertRating(
                "7,2",
                "2013",
                match("f\t7.2\t120000\t2013\t0\tkamerdyner|the butler\tforest whitaker\t"),
                film("Kamerdyner"));
    }

    @Test
    public void film_actorPicksLessPopular() throws IOException {
        addFilm("Joker", "Film akcji (Jason Statham, USA)");
        assertRating("5,6", "2015", match(JOKER, WILD_CARD), film("Joker"));
    }

    @Test
    public void film_severalWithoutActors_none() throws IOException {
        addFilm("Joker", "Film akcji.");
        assertTrue(match(JOKER, WILD_CARD).isEmpty());
    }

    @Test
    public void film_twoSameTitlesInEpg_none() throws IOException {
        addFilm("Joker", "(Jason Statham)");
        addFilm("Joker", "(Joaquin Phoenix)");
        assertTrue(match(JOKER, WILD_CARD).isEmpty());
    }

    @Test
    public void film_onlyCandidateWithoutTheActor_none() throws IOException {
        addFilm("Joker", "(Tom Hanks)");
        assertTrue(match(JOKER, "f\t8.8\t2000000\t1994\t0\tforrest gump\ttom hanks\t").isEmpty());
    }

    @Test
    public void film_unknownPersonIsIgnored() throws IOException {
        addFilm("Joker", "(Jan Nieznany)");
        assertRating("8,3", "2019", match(JOKER), film("Joker"));
    }

    @Test
    public void film_nameInTheTextPicks() throws IOException {
        addFilm("Joker", "Rola Jasona Stathama.");
        assertRating("5,6", "2015", match(JOKER, WILD_CARD), film("Joker"));
    }

    @Test
    public void film_nameOfPeopleInBoth_none() throws IOException {
        addFilm("Dwa", "Według powieści Jana Kowala.");
        assertTrue(
                match(
                                "f\t8.0\t900\t1999\t90\tdwa\tjan kowal\t",
                                "f\t7.0\t800\t2005\t90\tdwa\tjan kowal\t")
                        .isEmpty());
    }

    @Test
    public void film_charactersPick() throws IOException {
        addFilm("Zemsta", "Cześnik Raptusiewicz i Papkin.");
        assertRating(
                "6,5",
                "2002",
                match(
                        "f\t6.4\t67000\t2017\t90\tzemsta|revenge\t\trichard|jen",
                        "f\t6.5\t1900\t2002\t90\tzemsta\t\tczesnik|raptusiewicz|papkin"),
                film("Zemsta"));
    }

    @Test
    public void film_tooLongForTheProgrammeIsLeftOut() throws IOException {
        addFilm("Lod", "Opis.");
        assertRating(
                "7,0",
                "2002",
                match(
                        "f\t7.0\t900\t2002\t81\tlod\t\t",
                        "f\t5.0\t60\t1975\t115\tlod\t\t"),
                film("Lod"));
    }

    @Test
    public void film_slightlyLongerOrUnknownLengthStays() throws IOException {
        addFilm("Lod", "Opis.");
        assertTrue(
                match(
                                "f\t7.0\t900\t2002\t81\tlod\t\t",
                                "f\t5.0\t800\t1975\t104\tlod\t\t")
                        .isEmpty());
        assertTrue(
                match(
                                "f\t7.0\t900\t2002\t81\tlod\t\t",
                                "f\t5.0\t800\t1975\t0\tlod\t\t")
                        .isEmpty());
    }

    @Test
    public void film_sameStory_muchMorePopular() throws IOException {
        addFilm("Wielki Gatsby", "Jay Gatsby spotyka Daisy.");
        assertRating(
                "7,2",
                "2013",
                match(
                        "f\t6.4\t29429\t1974\t90\twielki gatsby\t\tgatsby|daisy",
                        "f\t7.2\t655057\t2013\t90\twielki gatsby\t\tgatsby|daisy"),
                film("Wielki Gatsby"));
    }

    @Test
    public void film_sameStory_lessThanTenTimesMorePopular_none() throws IOException {
        addFilm("Wielki Gatsby", "Jay Gatsby spotyka Daisy.");
        assertTrue(
                match(
                                "f\t6.4\t1001\t1974\t90\twielki gatsby\t\tgatsby|daisy",
                                "f\t7.2\t10000\t2013\t90\twielki gatsby\t\tgatsby|daisy")
                        .isEmpty());
    }

    @Test
    public void film_muchMorePopularButNotInTheDescription_none() throws IOException {
        addFilm("Szczescie", "Robert wychowuje syna.");
        assertTrue(
                match(
                                "f\t8.0\t67322\t2006\t90\tszczescie\t\tchris",
                                "f\t5.0\t250\t2019\t90\tszczescie\t\trobert")
                        .isEmpty());
        assertTrue(
                match(
                                "f\t8.0\t67322\t2006\t90\tszczescie\t\tchris",
                                "f\t5.0\t250\t2019\t90\tszczescie\t\tmarta")
                        .isEmpty());
    }

    @Test
    public void film_knownActorOfNoCandidate_otherHintsDoNotHelp() throws IOException {
        addFilm("Dolittle", "John Dolittle (Eddie Murphy)");
        assertTrue(
                match(
                                "f\t5.6\t81454\t2020\t90\tdolittle\t\tdolittle|john",
                                "f\t6.0\t100\t1967\t150\tdolittle\t\tdolittle",
                                "f\t7.0\t900\t1988\t90\tksiaze\teddie murphy\t")
                        .isEmpty());
    }

    @Test
    public void film_strandAndNumeral() throws IOException {
        addFilm("Wieczór z gwiazdami - Rocky 5", null);
        assertRating(
                "5,4",
                "1990",
                match("f\t5.4\t166773\t1990\t104\trocky v\tsylvester stallone\t"),
                film("Wieczór z gwiazdami - Rocky 5"));
    }

    @Test
    public void series_charactersBeatEpisodeCount() throws IOException {
        mMatcher.add("Na sygnale - odc. 971", MOVIES, DURATION, "Artur dostaje wezwanie.");
        mMatcher.add("Na sygnale - odc. 972", MOVIES, DURATION, "Pacjent dziękuje Banachowi.");
        Map<String, ImdbRating> ratings = match(CASUALTY, NA_SYGNALE);
        assertRating("5,1", "2014", ratings, series("Na sygnale - odc. 971"));
        assertRating("5,1", "2014", ratings, series("Na sygnale - odc. 972"));
    }

    @Test
    public void series_descriptionsOfAllEpisodesAreJoined() throws IOException {
        // The episode titles differ, so only the resolved name is common.
        mMatcher.add("Na sygnale - Burza, odc. 1", MOVIES, DURATION, "Artur ma dyżur.");
        mMatcher.add("Na sygnale - Cisza, odc. 2", MOVIES, DURATION, "Banach wraca.");
        assertEquals(2, match(CASUALTY, NA_SYGNALE).size());
    }

    @Test
    public void series_episodeCountDecides() throws IOException {
        mMatcher.add("Dom - odc. 101", MOVIES, DURATION, "Opis.");
        assertRating(
                "7,0",
                "2005",
                match("s\t8.0\t900\t1999\t2\tdom\t\t", "s\t7.0\t800\t2005\t108\tdom\t\t"),
                series("Dom - odc. 101"));
    }

    @Test
    public void series_equalCharacters_none() throws IOException {
        mMatcher.add("Dom - odc. 101", MOVIES, DURATION, "Anna, Robert, Celina i Dawid.");
        assertTrue(
                match(
                                "s\t8.0\t900\t1999\t2\tdom\t\tanna|robert",
                                "s\t7.0\t800\t2005\t108\tdom\t\tcelina|dawid")
                        .isEmpty());
    }

    @Test
    public void series_strictTooManyEpisodes_none() throws IOException {
        mMatcher.add("Interwencja - odc. 586", EDUCATION, DURATION, null);
        assertTrue(match("s\t7.5\t300\t2010\t8\tinterwencja\t\t").isEmpty());
    }

    @Test
    public void series_sameButNotStrict() throws IOException {
        mMatcher.add("Interwencja - odc. 586", MOVIES, DURATION, null);
        assertRating(
                "7,5",
                "2010",
                match("s\t7.5\t300\t2010\t8\tinterwencja\t\t"),
                series("Interwencja - odc. 586"));
    }

    @Test
    public void series_shorterNameWhenTheWholeOneIsUnknown() throws IOException {
        String title = "Zig i Sharko - Na dobre i na złe, odc. 1";
        mMatcher.add(title, MOVIES, DURATION, null);
        assertRating(
                "6,8",
                "2010",
                match(
                        "s\t4.0\t900\t1999\t900\tna dobre i na zle\t\t",
                        "s\t6.8\t2000\t2010\t78\tzig i sharko\t\t"),
                series(title));
    }

    @Test
    public void fewVotesWinnerDoesNotPassToOther() throws IOException {
        mMatcher.add("Detektywi - odc. 5", MOVIES, DURATION, "Adamski pyta Zawadę.");
        assertTrue(
                match(
                                "s\t6.0\t17\t2005\t900\tdetektywi\t\tadamski|zawada",
                                "s\t8.1\t9000\t2011\t60\tdetektywi\t\tsmith|brown")
                        .isEmpty());
    }

    @Test
    public void votes49_none() throws IOException {
        addFilm("Joker", null);
        assertTrue(match("f\t8.3\t49\t2019\t0\tjoker\t\t").isEmpty());
    }

    @Test
    public void votes50_rating() throws IOException {
        addFilm("Joker", null);
        assertRating("8,3", "", match("f\t8.3\t50\t\t0\tjoker\t\t"), film("Joker"));
    }

    @Test
    public void filmAndSeriesDoNotMix() throws IOException {
        addFilm("Joker", null);
        mMatcher.add("Dom - odc. 1", MOVIES, DURATION, null);
        assertTrue(
                match("s\t8.3\t500\t2019\t5\tjoker\t\t", "f\t7.0\t500\t2019\t0\tdom\t\t").isEmpty());
    }

    @Test
    public void damagedLineIsSkipped() throws IOException {
        addFilm("Joker", null);
        Map<String, ImdbRating> ratings =
                match(
                        "f\t8.0\t100",
                        "",
                        "f\t8.0\tmany\t2001\t0\tjoker\t\t",
                        "f\tbad\t100\t2001\t0\tjoker\t\t",
                        JOKER);
        assertRating("8,3", "2019", ratings, film("Joker"));
    }

    @Test
    public void emptyFile_none() throws IOException {
        addFilm("Joker", null);
        assertNull(match("").get(film("Joker")));
    }

    @Test
    public void unratedProgrammeIsIgnored() throws IOException {
        mMatcher.add("Joker", EDUCATION, DURATION, null);
        mMatcher.add(null, null, 0, null);
        assertTrue(match(JOKER).isEmpty());
    }

    @Test
    public void find_sameTitleOfAnUnratedProgramme_none() throws IOException {
        addFilm("Joker", null);
        Map<String, ImdbRating> ratings = match(JOKER);
        assertEquals("8,3", ImdbMatcher.find(ratings, "Joker", MOVIES, DURATION).score);
        assertNull(ImdbMatcher.find(ratings, "Joker", EDUCATION, DURATION));
        assertNull(ImdbMatcher.find(ratings, "Joker", MOVIES, TimeUnit.MINUTES.toMillis(30)));
        assertNull(ImdbMatcher.find(ratings, "Batman", MOVIES, DURATION));
        assertNull(ImdbMatcher.find(ratings, null, MOVIES, DURATION));
    }

    @Test
    public void find_series() throws IOException {
        mMatcher.add("Interwencja - odc. 5", MOVIES, DURATION, null);
        Map<String, ImdbRating> ratings = match("s\t7.5\t300\t2010\t8\tinterwencja\t\t");
        assertEquals(
                "7,5", ImdbMatcher.find(ratings, "Interwencja - odc. 5", MOVIES, 0).score);
        assertNull(ImdbMatcher.find(ratings, "Interwencja - odc. 5", new String[] {"NEWS"}, 0));
    }
}
