package com.king.myautomatedlocation;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LocationFreshnessTest {
    @Test
    public void computesLocationAgeWithoutReturningNegativeValues() {
        assertEquals(12L, LocationFreshness.ageSeconds(20_000L, 8_000L));
        assertEquals(0L, LocationFreshness.ageSeconds(8_000L, 20_000L));
    }

    @Test
    public void marksLocationStaleAfterTwoMinutes() {
        assertFalse(LocationFreshness.isStale(119L));
        assertTrue(LocationFreshness.isStale(120L));
    }
}
