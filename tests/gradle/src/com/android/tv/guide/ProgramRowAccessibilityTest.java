package com.android.tv.guide;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.view.View;
import java.util.concurrent.TimeUnit;
import org.junit.Before;
import org.junit.Test;

/** Tests for {@link ProgramRow#focusSearchAccessibility}. */
public class ProgramRowAccessibilityTest {
    private static final long HOUR = TimeUnit.HOURS.toMillis(1);
    private static final long VIEW_END = 2 * HOUR;
    private static final long EPG_END = 150 * HOUR;

    private final ProgramGuide mGuide = mock(ProgramGuide.class);
    private final ProgramManager mManager = mock(ProgramManager.class);
    private final ProgramItemView mNoInformation = mock(ProgramItemView.class);
    private final ProgramRow mRow = mock(ProgramRow.class, CALLS_REAL_METHODS);

    @Before
    public void setUp() {
        when(mGuide.getProgramManager()).thenReturn(mManager);
        when(mManager.getToUtcMillis()).thenReturn(VIEW_END);
        // A channel without programs has one entry for the whole EPG range.
        when(mNoInformation.getTableEntry())
                .thenReturn(
                        ProgramManager.createTableEntryForTest(1, null, null, 0, EPG_END, false));
        mRow.setProgramGuide(mGuide);
    }

    @Test
    public void noScreenReader_doesNotMoveTimeline() {
        when(mGuide.isScreenReaderActive()).thenReturn(false);
        mRow.focusSearchAccessibility(mNoInformation, View.FOCUS_FORWARD);
        verify(mManager, never()).shiftTime(anyLong());
    }

    @Test
    public void screenReader_makesNextEntryVisible() {
        when(mGuide.isScreenReaderActive()).thenReturn(true);
        mRow.focusSearchAccessibility(mNoInformation, View.FOCUS_FORWARD);
        verify(mManager).shiftTime(EPG_END - VIEW_END + HOUR / 2);
    }
}
