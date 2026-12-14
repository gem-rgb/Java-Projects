package com.king.myacceleretorlocation;

import android.content.Context;

import com.google.android.gms.maps.model.LatLng;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public final class PlaceCatalog {
    private PlaceCatalog() {
    }

    public static List<Place> getPlaces() {
        List<Place> places = new ArrayList<>();
        places.add(new Place("dodoma", R.string.place_dodoma, R.string.city_dodoma,
                R.string.desc_dodoma, Place.Category.CITY,
                new LatLng(-6.172943, 35.7031096)));
        places.add(new Place("nairobi", R.string.place_nairobi, R.string.city_nairobi,
                R.string.desc_nairobi, Place.Category.CITY,
                new LatLng(-1.3032051, 36.707308)));
        places.add(new Place("kigali", R.string.place_kigali, R.string.city_kigali,
                R.string.desc_kigali, Place.Category.CITY,
                new LatLng(-1.9297648, 29.9871556)));
        places.add(new Place("kampala", R.string.place_kampala, R.string.city_kampala,
                R.string.desc_kampala, Place.Category.CITY,
                new LatLng(0.3130291, 32.5290843)));
        places.add(new Place("dar-es-salaam", R.string.place_dar, R.string.city_dar,
                R.string.desc_dar, Place.Category.CITY,
                new LatLng(-6.769511, 38.9740948)));

        places.add(new Place("kigali-memorial", R.string.place_kigali_memorial,
                R.string.city_kigali, R.string.desc_kigali_memorial, Place.Category.CULTURE,
                new LatLng(-1.9307, 30.0606)));
        places.add(new Place("kimironko-market", R.string.place_kimironko,
                R.string.city_kigali, R.string.desc_kimironko, Place.Category.FOOD,
                new LatLng(-1.9446, 30.1278)));
        places.add(new Place("uhuru-park", R.string.place_uhuru_park,
                R.string.city_nairobi, R.string.desc_uhuru_park, Place.Category.NATURE,
                new LatLng(-1.2921, 36.8219)));
        places.add(new Place("nairobi-museum", R.string.place_nairobi_museum,
                R.string.city_nairobi, R.string.desc_nairobi_museum, Place.Category.CULTURE,
                new LatLng(-1.2743, 36.8144)));
        places.add(new Place("kasubi-tombs", R.string.place_kasubi,
                R.string.city_kampala, R.string.desc_kasubi, Place.Category.CULTURE,
                new LatLng(0.3351, 32.5533)));
        places.add(new Place("craft-village", R.string.place_craft_village,
                R.string.city_kampala, R.string.desc_craft_village, Place.Category.FOOD,
                new LatLng(0.3158, 32.5814)));
        places.add(new Place("tanzania-museum", R.string.place_tanzania_museum,
                R.string.city_dar, R.string.desc_tanzania_museum, Place.Category.CULTURE,
                new LatLng(-6.7991, 39.2705)));
        places.add(new Place("kariakoo-market", R.string.place_kariakoo,
                R.string.city_dar, R.string.desc_kariakoo, Place.Category.FOOD,
                new LatLng(-6.8146, 39.2762)));
        places.add(new Place("nyerere-square", R.string.place_nyerere_square,
                R.string.city_dodoma, R.string.desc_nyerere_square, Place.Category.NATURE,
                new LatLng(-6.1628, 35.7515)));
        return Collections.unmodifiableList(places);
    }

    public static List<Place> filter(Context context, List<Place> places, String query,
                                     Place.Category category, boolean favoritesOnly,
                                     boolean recentOnly, Set<String> favoriteIds,
                                     List<String> recentIds) {
        List<Place> result = new ArrayList<>();
        for (Place place : places) {
            if (category != null && place.getCategory() != category) {
                continue;
            }
            if (!PlaceSearch.matches(query,
                    context.getString(place.getNameRes()),
                    context.getString(place.getCityRes()))) {
                continue;
            }
            if (favoritesOnly && (favoriteIds == null || !favoriteIds.contains(place.getId()))) {
                continue;
            }
            if (recentOnly && (recentIds == null || !recentIds.contains(place.getId()))) {
                continue;
            }
            result.add(place);
        }
        if (recentOnly && recentIds != null) {
            result.sort((first, second) -> Integer.compare(
                    recentIds.indexOf(first.getId()), recentIds.indexOf(second.getId())));
        }
        return result;
    }
}
