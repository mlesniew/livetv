package com.android.tv.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** Tests for {@link EpgText}. */
public class EpgTextTest {
    @Test
    public void shouldRepairAllPolishLetters() {
        String garbled = "ŕăćůńóúęýŔĂĆŮŃÓÚĘÝ";
        assertEquals("ąćęłńóśźżĄĆĘŁŃÓŚŹŻ", new EpgText(garbled).fix(garbled));
    }

    @Test
    public void shouldRepairTitleWhenOnlyDescriptionRevealsTheError() {
        EpgText text = new EpgText("Pićkna i bestia", null, "Maůýeństwo z Paryýa.");
        assertEquals("Piękna i bestia", text.fix("Pićkna i bestia"));
        assertEquals("Małżeństwo z Paryża.", text.fix("Maůýeństwo z Paryýa."));
    }

    @Test
    public void shouldNotChangeCorrectPolishText() {
        assertUnchanged("Ćma", "Nocą ćma leci do światła.");
        assertUnchanged("Ćma", "Film o koniu");
        assertUnchanged("Nový Smokovec", "Wycieczka w słowackie góry");
    }

    @Test
    public void shouldNotChangeCzechOrSlovakText() {
        assertUnchanged("Dobrý den", null);
        assertUnchanged("Můj dům", "Příběh o domě, který stojí u řeky.");
        assertUnchanged("Vŕba", "Starý strom pri potoku šumí.");
    }

    @Test
    public void shouldNotChangeTextWithCharactersOutsideIso88592() {
        assertEquals("sić… ýycie", new EpgText("ŕ").fix("sić… ýycie"));
    }

    @Test
    public void shouldAcceptMissingTexts() {
        assertNull(new EpgText(null, null, null).fix(null));
        assertNull(new EpgText("ŕ", null, null).fix(null));
    }

    private static void assertUnchanged(String title, String description) {
        EpgText text = new EpgText(title, description);
        assertEquals(title, text.fix(title));
        assertEquals(description, text.fix(description));
    }
}
