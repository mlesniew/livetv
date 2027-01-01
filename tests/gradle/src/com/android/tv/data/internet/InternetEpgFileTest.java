package com.android.tv.data.internet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import org.junit.Test;

/** Tests for {@link InternetEpgFile}. */
public class InternetEpgFileTest {
    @Test
    public void ShouldReadWhatItWrote() throws IOException {
        InternetEpgFile result =
                InternetEpgFile.read(new ByteArrayInputStream(write(createFile())));

        assertEquals("\"tag\"", result.etag);
        assertEquals(new HashSet<>(Arrays.asList("one", "two")), result.names);
        assertEquals(Collections.singleton("one"), result.entries.keySet());
        EpgEntry entry = result.entries.get("one").get(0);
        assertEquals(1, entry.startMillis);
        assertEquals(2, entry.endMillis);
        assertEquals("Żółw", entry.title);
        assertNull(entry.episodeTitle);
        assertEquals("Opis", entry.description);
        assertEquals("MOVIES", entry.genres);
    }

    @Test
    public void ShouldFailOnATruncatedFile() throws IOException {
        byte[] bytes = write(createFile());
        byte[] truncated = Arrays.copyOf(bytes, bytes.length - 3);

        assertThrows(
                IOException.class,
                () -> InternetEpgFile.read(new ByteArrayInputStream(truncated)));
    }

    private static InternetEpgFile createFile() {
        EpgEntry entry = new EpgEntry(1, 2, "Żółw", null, "Opis", "MOVIES");
        return new InternetEpgFile(
                "\"tag\"",
                new HashSet<>(Arrays.asList("one", "two")),
                Collections.singletonMap("one", Collections.singletonList(entry)));
    }

    private static byte[] write(InternetEpgFile file) throws IOException {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        file.write(stream);
        return stream.toByteArray();
    }
}
