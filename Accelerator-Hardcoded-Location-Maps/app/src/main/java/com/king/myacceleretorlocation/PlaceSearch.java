package com.king.myacceleretorlocation;

import java.util.Locale;

public final class PlaceSearch {
    private PlaceSearch() {
    }

    public static boolean matches(String query, String name, String city) {
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (normalizedQuery.isEmpty()) {
            return true;
        }
        return name.toLowerCase(Locale.ROOT).contains(normalizedQuery)
                || city.toLowerCase(Locale.ROOT).contains(normalizedQuery);
    }
}
