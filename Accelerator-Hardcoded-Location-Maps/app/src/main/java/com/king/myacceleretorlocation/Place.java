package com.king.myacceleretorlocation;

import androidx.annotation.StringRes;

import com.google.android.gms.maps.model.LatLng;

public final class Place {
    public enum Category {
        CITY, NATURE, CULTURE, FOOD
    }

    private final String id;
    @StringRes private final int nameRes;
    @StringRes private final int cityRes;
    @StringRes private final int descriptionRes;
    private final Category category;
    private final LatLng position;

    public Place(String id, @StringRes int nameRes, @StringRes int cityRes,
                 @StringRes int descriptionRes, Category category, LatLng position) {
        this.id = id;
        this.nameRes = nameRes;
        this.cityRes = cityRes;
        this.descriptionRes = descriptionRes;
        this.category = category;
        this.position = position;
    }

    public String getId() {
        return id;
    }

    @StringRes
    public int getNameRes() {
        return nameRes;
    }

    @StringRes
    public int getCityRes() {
        return cityRes;
    }

    @StringRes
    public int getDescriptionRes() {
        return descriptionRes;
    }

    public Category getCategory() {
        return category;
    }

    public LatLng getPosition() {
        return position;
    }
}
