package com.king.myacceleretorlocation;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PlaceSearchTest {
    @Test
    public void emptyQueryMatchesEveryPlace() {
        assertTrue(PlaceSearch.matches("", "Kigali", "Kigali, Rwanda"));
        assertTrue(PlaceSearch.matches(null, "Kigali", "Kigali, Rwanda"));
    }

    @Test
    public void searchIsCaseInsensitiveAndIgnoresOuterWhitespace() {
        assertTrue(PlaceSearch.matches("  KIGALI ", "Kigali Genocide Memorial",
                "Kigali, Rwanda"));
    }

    @Test
    public void searchMatchesPlaceNameOrRegion() {
        assertTrue(PlaceSearch.matches("Tanzania", "Dodoma", "Dodoma, Tanzania"));
        assertFalse(PlaceSearch.matches("Nairobi", "Dodoma", "Dodoma, Tanzania"));
    }
}
