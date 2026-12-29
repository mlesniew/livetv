package com.android.tv.data.imdb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import org.junit.Test;

/** Tests for {@link EpgTitle}. */
public class EpgTitleTest {
    private static final long TWO_HOURS = TimeUnit.MINUTES.toMillis(120);

    private static EpgTitle parse(String title, String... genres) {
        return EpgTitle.parse(title, genres, TWO_HOURS);
    }

    private static void assertSeries(String title, int episode, String... names) {
        EpgTitle parsed = parse(title, "MOVIES");
        assertTrue(title, parsed.isSeries);
        assertEquals(title, Arrays.asList(names), parsed.names);
        assertEquals(title, episode, parsed.episode);
    }

    private static void assertFilm(String title, String... names) {
        EpgTitle parsed = parse(title, "MOVIES");
        assertFalse(title, parsed.isSeries);
        assertEquals(title, Arrays.asList(names), parsed.names);
        assertEquals(title, 0, parsed.episode);
        assertFalse(title, parsed.strict);
    }

    @Test
    public void series_nameIsBeforeTheMarker() {
        assertSeries("Vera - s. IX, odc. 1", 1, "vera");
        assertSeries("Hardcorowy lombard - s. I", 0, "hardcorowy lombard");
        assertSeries("Blondynka s.IX - Odc. 101 (seria 9, odc. 2)", 101, "blondynka");
    }

    @Test
    public void series_wordMarkers() {
        assertSeries("Vera - seria 3", 0, "vera");
        assertSeries("Vera (SEZON IV)", 0, "vera");
    }

    @Test
    public void series_partsAreRemovedFromTheEnd() {
        assertSeries(
                "Sprawiedliwi - Wydział Kryminalny - s. XXI, odc. 1052",
                1052,
                "sprawiedliwi wydzial kryminalny",
                "sprawiedliwi");
    }

    @Test
    public void series_episodeTitleIsNeverTheName() {
        assertSeries(
                "Zig i Sharko - Na dobre i na złe, odc. 1",
                1,
                "zig i sharko na dobre i na zle",
                "zig i sharko");
    }

    @Test
    public void series_strandIsDropped() {
        assertSeries("Serialowa nostalgia - Dom - odc. 1/25 - Co", 1, "dom");
    }

    @Test
    public void series_markerWithoutName_null() {
        assertNull(parse("odc. 5", "MOVIES"));
    }

    @Test
    public void film_wholeTitle() {
        assertFilm("Kino nocne - Angol", "angol");
        assertFilm("Hit na sobotę - Dopóki piłka w grze", "dopoki pilka w grze");
        assertFilm("Batman - Początek", "batman poczatek");
    }

    @Test
    public void film_unknownStrand_wholeTitleIsTriedFirst() {
        assertFilm(
                "Gwiazdy w akcji - Tożsamość zdrajcy",
                "gwiazdy w akcji tozsamosc zdrajcy",
                "tozsamosc zdrajcy");
        assertFilm(
                "Niedziela z... Ewą Kasprzyk - Głód serca",
                "niedziela z ewa kasprzyk glod serca",
                "glod serca");
    }

    @Test
    public void film_partOfASeriesOfFilmsIsNotTheName() {
        assertFilm("Morderstwa we Francji - Le Mans", "morderstwa we francji le mans");
        assertFilm("Teatr Telewizji - Ożenek", "teatr telewizji ozenek");
        assertFilm("Kinomaniak - Gra", "kinomaniak gra");
    }

    @Test
    public void film_arabicAndRomanNumerals() {
        assertFilm("Rocky 5", "rocky 5", "rocky v");
        assertFilm("Rocky II", "rocky ii", "rocky 2");
        assertFilm("Kino nocne - Rocky 5", "rocky 5", "rocky v");
        assertFilm("Apollo 13", "apollo 13");
        assertFilm("9", "9");
    }

    @Test
    public void film_lengthLimit() {
        String[] movies = {"MOVIES"};
        assertNull(EpgTitle.parse("Joker", movies, TimeUnit.MINUTES.toMillis(69)));
        assertEquals(
                Arrays.asList("joker"),
                EpgTitle.parse("Joker", movies, TimeUnit.MINUTES.toMillis(70)).names);
    }

    @Test
    public void unratedProgrammes_null() {
        assertNull(parse("24 godziny - odc. 142", "NEWS"));
        assertNull(parse("Joker", "EDUCATION"));
        assertNull(EpgTitle.parse("Joker", null, TWO_HOURS));
        assertNull(parse(null, "MOVIES"));
        assertNull(parse(" ", "MOVIES"));
    }

    @Test
    public void strict_seriesOutsideFilmAndFamilyGenres() {
        String title = "Vera - odc. 1";
        assertTrue(parse(title, "EDUCATION").strict);
        assertTrue(parse(title, "GAMING").strict);
        assertTrue(EpgTitle.parse(title, null, TWO_HOURS).strict);
        assertFalse(parse(title, "MOVIES").strict);
        assertFalse(parse(title, "FAMILY_KIDS").strict);
    }
}
