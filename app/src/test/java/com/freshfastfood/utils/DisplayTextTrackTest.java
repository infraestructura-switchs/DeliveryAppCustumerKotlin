package com.freshfastfood.utils;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DisplayTextTrackTest {

    @Test
    public void openTrackOnlyWhileOrderIsInProgress() {
        assertTrue(DisplayText.canTrack("pending"));
        assertTrue(DisplayText.canTrack("asignado"));
        assertTrue(DisplayText.canTrack("processing"));
        assertFalse(DisplayText.canTrack("completed"));
        assertFalse(DisplayText.canTrack("cancelled"));
    }
}
