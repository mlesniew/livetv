package com.android.tv.data;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.android.tv.data.api.BaseProgram;
import org.junit.Test;

/** Tests for {@link ProgramDescriptions}. */
public class ProgramDescriptionsTest {
    @Test
    public void shortTextPresent_isUsed() {
        assertEquals("a", ProgramDescriptions.choose("a", "b"));
    }

    @Test
    public void blankShortText_fallsBackToLongText() {
        assertEquals("b", ProgramDescriptions.choose("", "b"));
        assertEquals("b", ProgramDescriptions.choose(" ", "b"));
        assertEquals("b", ProgramDescriptions.choose(null, "b"));
    }

    @Test
    public void bothTextsBlank_isEmpty() {
        assertEquals("", ProgramDescriptions.choose(null, null));
        assertEquals("", ProgramDescriptions.choose(" ", " "));
    }

    @Test
    public void forDisplay_readsBothTextsOfProgram() {
        BaseProgram program = mock(BaseProgram.class);
        when(program.getDescription()).thenReturn(" ");
        when(program.getLongDescription()).thenReturn("long");
        assertEquals("long", ProgramDescriptions.forDisplay(program));

        when(program.getDescription()).thenReturn("short");
        assertEquals("short", ProgramDescriptions.forDisplay(program));
    }
}
