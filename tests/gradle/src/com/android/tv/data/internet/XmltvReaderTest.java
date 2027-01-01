package com.android.tv.data.internet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.Test;

/** Tests for {@link XmltvReader}. */
public class XmltvReaderTest {
    private static final String ONE =
            "<channel id='One'><display-name>One HD</display-name></channel>";

    @Test
    public void ShouldReadOnlyWantedChannels() throws IOException {
        Map<String, List<EpgEntry>> result =
                read(
                        ONE
                                + "<channel id='Two'><display-name>Two</display-name></channel>"
                                + programme("One", "10", "11", "<title>A</title>")
                                + programme("Two", "10", "11", "<title>B</title>"));

        assertEquals(Collections.singleton("one"), result.keySet());
        EpgEntry entry = result.get("one").get(0);
        assertEquals("A", entry.title);
        assertEquals(millis("2027-01-02T09:00:00Z"), entry.startMillis);
        assertEquals(millis("2027-01-02T10:00:00Z"), entry.endMillis);
    }

    @Test
    public void ShouldUseTheSourceChannelWithMostProgrammes() throws IOException {
        List<EpgEntry> entries =
                readOne(
                        "<channel id='x'><display-name>One</display-name></channel>"
                                + programme("One", "10", "11", "<title>A</title>")
                                + programme("x", "10", "11", "<title>B</title>")
                                + programme("x", "11", "12", "<title>C</title>"));

        assertEquals(2, entries.size());
        assertEquals("B", entries.get(0).title);
    }

    @Test
    public void ShouldSkipEndedProgrammes() throws IOException {
        List<EpgEntry> entries =
                readOne(
                        programme("One", "07", "08", "<title>Old</title>")
                                + programme("One", "08", "10", "<title>Now</title>"));

        assertEquals(1, entries.size());
        assertEquals("Now", entries.get(0).title);
    }

    @Test
    public void ShouldDropTheAdvertOfTheSource() throws IOException {
        List<EpgEntry> entries =
                readOne(
                        programme("One", "10", "11", "<title>A</title><desc>EPG.OVH stwo</desc>")
                                + programme("One", "11", "12", "<title>B</title><desc>b</desc>"));

        assertNull(entries.get(0).description);
        assertEquals("b", entries.get(1).description);
    }

    @Test
    public void ShouldAddTheEpisodeToTheTitle() throws IOException {
        assertEquals("A, s. 2, odc. 5", titleWithEpisode("A", "S02E05"));
        assertEquals("A, s. 2, odc. 5", titleWithEpisode("A", "S2 E5"));
        assertEquals("A, odc. 5", titleWithEpisode("A", "E5/13"));
        assertEquals("A, odc. 5", titleWithEpisode("A", "5"));
        assertEquals("A, s. 2", titleWithEpisode("A", "S2"));
        assertEquals("A", titleWithEpisode("A", "?"));
        assertEquals("A (odc. 5)", titleWithEpisode("A (odc. 5)", "E5"));
    }

    @Test
    public void ShouldTranslateCategories() {
        assertEquals("MOVIES", GenreMapper.toCanonical("komedia romantyczna"));
        assertEquals("MOVIES", GenreMapper.toCanonical("Serial kryminalny"));
        assertEquals("FAMILY_KIDS,MOVIES", GenreMapper.toCanonical("Film Animowany"));
        assertEquals("FAMILY_KIDS", GenreMapper.toCanonical("serial animowany"));
        assertEquals("EDUCATION", GenreMapper.toCanonical("film dokumentalny"));
        assertEquals("ENTERTAINMENT", GenreMapper.toCanonical("serial paradokumentalny"));
        assertEquals("NEWS", GenreMapper.toCanonical("program informacyjny"));
        assertNull(GenreMapper.toCanonical("magazyn filmowy"));
    }

    @Test
    public void ShouldRemoveOverlapsAndRepeats() throws IOException {
        List<EpgEntry> entries =
                readOne(
                        programme("One", "11", "12", "<title>B</title>")
                                + programme("One", "10", "12", "<title>A</title>")
                                + programme("One", "11", "12", "<title>B</title>"));

        assertEquals(2, entries.size());
        assertEquals("A", entries.get(0).title);
        assertEquals(entries.get(1).startMillis, entries.get(0).endMillis);
    }

    @Test
    public void ShouldFailOnATruncatedFile() {
        assertThrows(
                IOException.class,
                () -> readDocument("<tv>" + ONE + "<programme channel='One'><title>A"));
    }

    private static String titleWithEpisode(String title, String episode) throws IOException {
        String content =
                "<title>" + title + "</title><episode-num>" + episode + "</episode-num>";
        return readOne(programme("One", "10", "11", content)).get(0).title;
    }

    private static String programme(String channel, String start, String stop, String content) {
        return "<programme channel='" + channel + "' start='20270102" + start
                + "0000 +0100' stop='20270102" + stop + "0000 +0100'>" + content + "</programme>";
    }

    private static List<EpgEntry> readOne(String content) throws IOException {
        return read(ONE + content).get("one");
    }

    private static Map<String, List<EpgEntry>> read(String content) throws IOException {
        return readDocument("<tv>" + content + "</tv>");
    }

    private static Map<String, List<EpgEntry>> readDocument(String xml) throws IOException {
        return XmltvReader.read(
                new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)),
                Collections.singleton("one"),
                millis("2027-01-02T08:00:00Z"));
    }

    private static long millis(String time) {
        return Instant.parse(time).toEpochMilli();
    }
}
