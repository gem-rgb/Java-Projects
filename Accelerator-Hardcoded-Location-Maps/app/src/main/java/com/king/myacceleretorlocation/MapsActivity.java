package com.king.myacceleretorlocation;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MapsActivity extends FragmentActivity implements OnMapReadyCallback {
    private static final int REQUEST_LOCATION_PERMISSION = 2000;
    private static final String PREFERENCES_NAME = "travel_preferences";
    private static final String FAVORITES_KEY = "favorite_places";
    private static final String RECENTS_KEY = "recent_places";
    private static final String MAP_TYPE_KEY = "map_type";
    private static final String RECENT_SEPARATOR = "|";
    private static final int MAX_RECENT_PLACES = 8;
    private static final float MAX_NEARBY_DISTANCE_METERS = 50000f;

    private enum FilterMode {
        ALL, CITIES, NATURE, CULTURE, FOOD, FAVORITES, RECENT, NEARBY
    }

    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;
    private SharedPreferences preferences;
    private EditText searchInput;
    private TextView selectedPlaceTitle;
    private TextView selectedPlaceMeta;
    private TextView selectedPlaceDescription;
    private TextView placeCount;
    private MaterialButton favoriteButton;
    private MaterialButton mapTypeButton;
    private LinearLayout filterItems;
    private final List<Place> allPlaces = PlaceCatalog.getPlaces();
    private final Map<String, Marker> markersById = new HashMap<>();
    private Set<String> favoriteIds = new HashSet<>();
    private List<String> recentIds = new ArrayList<>();
    private Place selectedPlace;
    private Location userLocation;
    private FilterMode filterMode = FilterMode.ALL;
    private int mapTypeIndex;
    private boolean locationPermissionRequested;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_maps);

        preferences = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE);
        favoriteIds = new HashSet<>(preferences.getStringSet(FAVORITES_KEY,
                new HashSet<>()));
        recentIds = readRecentIds();
        mapTypeIndex = Math.max(0, Math.min(2, preferences.getInt(MAP_TYPE_KEY, 0)));
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        searchInput = findViewById(R.id.place_search);
        selectedPlaceTitle = findViewById(R.id.selected_place_title);
        selectedPlaceMeta = findViewById(R.id.selected_place_meta);
        selectedPlaceDescription = findViewById(R.id.selected_place_description);
        placeCount = findViewById(R.id.place_count);
        favoriteButton = findViewById(R.id.favorite_place);
        mapTypeButton = findViewById(R.id.map_type);
        filterItems = findViewById(R.id.category_filter_items);

        findViewById(R.id.zoom_in).setOnClickListener(view -> zoomBy(1f));
        findViewById(R.id.zoom_out).setOnClickListener(view -> zoomBy(-1f));
        findViewById(R.id.my_location).setOnClickListener(view -> requestCurrentLocation());
        findViewById(R.id.show_all).setOnClickListener(view -> showAllDestinations());
        findViewById(R.id.get_directions).setOnClickListener(view -> openDirections());
        favoriteButton.setOnClickListener(view -> toggleFavorite());
        mapTypeButton.setOnClickListener(view -> cycleMapType());
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence value, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence value, int start, int before, int count) {
                filterMode = FilterMode.ALL;
                updateFilterButtons();
                refreshPlaces();
            }

            @Override
            public void afterTextChanged(Editable value) {
            }
        });

        createFilterButtons();
        updateMapTypeLabel();
        updateDetails(null);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        mMap.getUiSettings().setZoomControlsEnabled(false);
        mMap.getUiSettings().setCompassEnabled(true);
        mMap.setMinZoomPreference(3f);
        mMap.setMaxZoomPreference(20f);
        mMap.setMapType(getSelectedMapType());
        mMap.setOnMarkerClickListener(marker -> {
            Place place = (Place) marker.getTag();
            if (place != null) {
                selectPlace(place, true);
            }
            return false;
        });

        refreshPlaces();
        updateMyLocationLayer();
        updateMapTypeLabel();
        mMap.setOnMapLoadedCallback(() -> {
            if (selectedPlace == null && filterMode == FilterMode.ALL
                    && searchInput.getText().length() == 0) {
                fitPlaces(getFilteredPlaces());
            }
        });
        animateOverlay(findViewById(R.id.map_header), 0);
        animateOverlay(findViewById(R.id.category_filters), 100);
        animateOverlay(findViewById(R.id.map_controls), 160);
        animateOverlay(findViewById(R.id.place_card), 220);
    }

    private void createFilterButtons() {
        String[] labels = {
                getString(R.string.filter_all),
                getString(R.string.filter_cities),
                getString(R.string.filter_nature),
                getString(R.string.filter_culture),
                getString(R.string.filter_food),
                getString(R.string.filter_favorites),
                getString(R.string.filter_recent),
                getString(R.string.filter_nearby)
        };
        FilterMode[] modes = FilterMode.values();
        for (int i = 0; i < modes.length; i++) {
            final FilterMode mode = modes[i];
            MaterialButton button = new MaterialButton(this);
            button.setText(labels[i]);
            button.setTextAllCaps(false);
            button.setTextSize(12);
            button.setMinHeight(dp(38));
            button.setMinimumHeight(dp(38));
            button.setInsetTop(0);
            button.setInsetBottom(0);
            button.setCornerRadius(dp(18));
            button.setStrokeWidth(dp(1));
            button.setStrokeColorResource(R.color.map_control_stroke);
            button.setContentDescription(getString(R.string.filter_places_accessibility, labels[i]));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(40));
            params.setMarginEnd(dp(8));
            filterItems.addView(button, params);
            button.setOnClickListener(view -> {
                if (searchInput.getText().length() > 0) {
                    searchInput.setText("");
                }
                filterMode = mode;
                refreshPlaces();
                updateFilterButtons();
                if (mode == FilterMode.NEARBY) {
                    requestCurrentLocation();
                }
            });
        }
        updateFilterButtons();
    }

    private void updateFilterButtons() {
        for (int i = 0; i < filterItems.getChildCount(); i++) {
            MaterialButton button = (MaterialButton) filterItems.getChildAt(i);
            boolean selected = FilterMode.values()[i] == filterMode;
            button.setBackgroundTintList(ContextCompat.getColorStateList(this,
                    selected ? R.color.map_accent : R.color.map_surface));
            button.setTextColor(ContextCompat.getColor(this,
                    selected ? R.color.white : R.color.map_ink));
        }
    }

    private List<Place> getFilteredPlaces() {
        Place.Category category = null;
        switch (filterMode) {
            case CITIES:
                category = Place.Category.CITY;
                break;
            case NATURE:
                category = Place.Category.NATURE;
                break;
            case CULTURE:
                category = Place.Category.CULTURE;
                break;
            case FOOD:
                category = Place.Category.FOOD;
                break;
            default:
                break;
        }
        List<Place> places = PlaceCatalog.filter(this, allPlaces, searchInput.getText().toString(),
                category, filterMode == FilterMode.FAVORITES, filterMode == FilterMode.RECENT,
                favoriteIds, recentIds);
        if (filterMode == FilterMode.NEARBY && userLocation != null) {
            List<Place> nearbyPlaces = new ArrayList<>();
            for (Place place : places) {
                if (distanceTo(place) <= MAX_NEARBY_DISTANCE_METERS) {
                    nearbyPlaces.add(place);
                }
            }
            nearbyPlaces.sort((first, second) -> Float.compare(
                    distanceTo(first), distanceTo(second)));
            places = nearbyPlaces;
        } else if (filterMode == FilterMode.NEARBY) {
            places.clear();
        }
        return places;
    }

    private void refreshPlaces() {
        if (mMap == null) {
            return;
        }
        List<Place> places = getFilteredPlaces();
        markersById.clear();
        mMap.clear();
        for (Place place : places) {
            Marker marker = mMap.addMarker(new MarkerOptions()
                    .position(place.getPosition())
                    .title(getString(place.getNameRes()))
                    .snippet(getString(place.getCityRes()))
                    .icon(BitmapDescriptorFactory.defaultMarker(markerHue(place.getCategory()))));
            if (marker != null) {
                marker.setTag(place);
                markersById.put(place.getId(), marker);
            }
        }
        placeCount.setText(getString(R.string.map_place_count, places.size()));
        placeCount.setContentDescription(getString(R.string.place_count_accessibility,
                places.size()));

        if (selectedPlace != null && markersById.containsKey(selectedPlace.getId())) {
            updateDetails(selectedPlace);
        } else if (places.isEmpty()) {
            selectedPlace = null;
            updateDetails(null);
            if (filterMode == FilterMode.FAVORITES) {
                selectedPlaceDescription.setText(R.string.favorites_empty);
            } else if (filterMode == FilterMode.RECENT) {
                selectedPlaceDescription.setText(R.string.recents_empty);
            } else if (filterMode == FilterMode.NEARBY) {
                selectedPlaceDescription.setText(R.string.nearby_empty);
            } else {
                selectedPlaceDescription.setText(R.string.empty_results);
            }
        } else if (selectedPlace == null || !markersById.containsKey(selectedPlace.getId())) {
            updateDetails(null);
        }
        if (places.size() == 1) {
            selectPlace(places.get(0), false);
        } else if (!places.isEmpty() && (selectedPlace == null
                || !markersById.containsKey(selectedPlace.getId()))) {
            fitPlaces(places);
        }
    }

    private void selectPlace(Place place, boolean recordRecent) {
        selectedPlace = place;
        updateDetails(place);
        Marker marker = markersById.get(place.getId());
        if (marker != null && mMap != null) {
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(place.getPosition(),
                    place.getCategory() == Place.Category.CITY ? 12f : 15f), 600, null);
            marker.showInfoWindow();
        }
        if (recordRecent) {
            addRecent(place);
        }
    }

    private void updateDetails(Place place) {
        MaterialButton directionsButton = findViewById(R.id.get_directions);
        if (place == null) {
            selectedPlaceTitle.setText(R.string.all_destinations);
            selectedPlaceMeta.setText(R.string.select_a_pin);
            selectedPlaceDescription.setText(R.string.map_card_intro);
            favoriteButton.setText(R.string.save_favorite);
            favoriteButton.setContentDescription(getString(R.string.save_favorite));
            favoriteButton.setEnabled(false);
            directionsButton.setEnabled(false);
            return;
        }
        selectedPlaceTitle.setText(place.getNameRes());
        String metadata = getString(R.string.place_metadata,
                getString(place.getCityRes()), getCategoryLabel(place.getCategory()));
        if (filterMode == FilterMode.NEARBY && userLocation != null) {
            metadata += " · " + getString(R.string.place_distance_km,
                    distanceTo(place) / 1000f);
        }
        selectedPlaceMeta.setText(metadata);
        selectedPlaceDescription.setText(place.getDescriptionRes());
        boolean isFavorite = favoriteIds.contains(place.getId());
        favoriteButton.setText(isFavorite ? R.string.remove_favorite : R.string.save_favorite);
        favoriteButton.setContentDescription(getString(isFavorite
                ? R.string.remove_favorite_accessibility : R.string.save_favorite_accessibility,
                getString(place.getNameRes())));
        favoriteButton.setEnabled(true);
        directionsButton.setEnabled(true);
        selectedPlaceTitle.setContentDescription(getString(R.string.selected_place_accessibility,
                getString(place.getNameRes()), getString(place.getCityRes()),
                getCategoryLabel(place.getCategory())));
    }

    private String getCategoryLabel(Place.Category category) {
        switch (category) {
            case CITY:
                return getString(R.string.category_city);
            case NATURE:
                return getString(R.string.category_nature);
            case CULTURE:
                return getString(R.string.category_culture);
            case FOOD:
                return getString(R.string.category_food);
            default:
                throw new IllegalArgumentException("Unknown place category: " + category);
        }
    }

    private float distanceTo(Place place) {
        float[] results = new float[1];
        Location.distanceBetween(userLocation.getLatitude(), userLocation.getLongitude(),
                place.getPosition().latitude, place.getPosition().longitude, results);
        return results[0];
    }

    private float markerHue(Place.Category category) {
        switch (category) {
            case CITY:
                return BitmapDescriptorFactory.HUE_AZURE;
            case NATURE:
                return BitmapDescriptorFactory.HUE_GREEN;
            case CULTURE:
                return BitmapDescriptorFactory.HUE_VIOLET;
            case FOOD:
                return BitmapDescriptorFactory.HUE_ORANGE;
            default:
                throw new IllegalArgumentException("Unknown place category: " + category);
        }
    }

    private void toggleFavorite() {
        if (selectedPlace == null) {
            return;
        }
        if (favoriteIds.contains(selectedPlace.getId())) {
            favoriteIds.remove(selectedPlace.getId());
        } else {
            favoriteIds.add(selectedPlace.getId());
        }
        preferences.edit().putStringSet(FAVORITES_KEY, new HashSet<>(favoriteIds)).apply();
        updateDetails(selectedPlace);
        if (filterMode == FilterMode.FAVORITES) {
            refreshPlaces();
        }
    }

    private void addRecent(Place place) {
        recentIds.remove(place.getId());
        recentIds.add(0, place.getId());
        if (recentIds.size() > MAX_RECENT_PLACES) {
            recentIds = new ArrayList<>(recentIds.subList(0, MAX_RECENT_PLACES));
        }
        preferences.edit().putString(RECENTS_KEY, joinRecentIds(recentIds)).apply();
    }

    private List<String> readRecentIds() {
        String saved = preferences.getString(RECENTS_KEY, "");
        if (saved == null || saved.isEmpty()) {
            return new ArrayList<>();
        }
        List<String> ids = new ArrayList<>();
        for (String id : saved.split("\\Q" + RECENT_SEPARATOR + "\\E")) {
            if (containsPlace(id) && !ids.contains(id)) {
                ids.add(id);
            }
        }
        return ids;
    }

    private String joinRecentIds(List<String> ids) {
        StringBuilder result = new StringBuilder();
        for (String id : ids) {
            if (result.length() > 0) {
                result.append(RECENT_SEPARATOR);
            }
            result.append(id);
        }
        return result.toString();
    }

    private boolean containsPlace(String id) {
        for (Place place : allPlaces) {
            if (place.getId().equals(id)) {
                return true;
            }
        }
        return false;
    }

    private void showAllDestinations() {
        filterMode = FilterMode.ALL;
        searchInput.setText("");
        updateFilterButtons();
        refreshPlaces();
        fitPlaces(getFilteredPlaces());
    }

    private void fitPlaces(List<Place> places) {
        if (mMap == null || places.isEmpty()) {
            return;
        }
        if (places.size() == 1) {
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(
                    places.get(0).getPosition(), 12f), 650, null);
            return;
        }
        LatLngBounds.Builder builder = new LatLngBounds.Builder();
        for (Place place : places) {
            builder.include(place.getPosition());
        }
        LatLngBounds bounds = builder.build();
        mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(
                bounds, dp(24), dp(190), dp(88), dp(145)), 700, null);
    }

    private void zoomBy(float amount) {
        if (mMap == null) {
            return;
        }
        float currentZoom = mMap.getCameraPosition().zoom;
        float targetZoom = Math.max(3f, Math.min(20f, currentZoom + amount));
        mMap.animateCamera(CameraUpdateFactory.zoomTo(targetZoom), 300, null);
    }

    private void cycleMapType() {
        mapTypeIndex = (mapTypeIndex + 1) % 3;
        preferences.edit().putInt(MAP_TYPE_KEY, mapTypeIndex).apply();
        if (mMap != null) {
            mMap.setMapType(getSelectedMapType());
        }
        updateMapTypeLabel();
    }

    private int getSelectedMapType() {
        switch (mapTypeIndex) {
            case 1:
                return GoogleMap.MAP_TYPE_SATELLITE;
            case 2:
                return GoogleMap.MAP_TYPE_TERRAIN;
            default:
                return GoogleMap.MAP_TYPE_NORMAL;
        }
    }

    private void updateMapTypeLabel() {
        int[] labels = {R.string.map_layer_road, R.string.map_layer_satellite,
                R.string.map_layer_terrain};
        int[] descriptions = {R.string.map_layer_road_accessibility,
                R.string.map_layer_satellite_accessibility,
                R.string.map_layer_terrain_accessibility};
        mapTypeButton.setText(labels[mapTypeIndex]);
        mapTypeButton.setContentDescription(getString(R.string.change_map_layer)
                + ". " + getString(descriptions[mapTypeIndex]));
    }

    private void requestCurrentLocation() {
        if (hasLocationPermission()) {
            showCurrentLocation();
            return;
        }
        if (locationPermissionRequested
                && !ActivityCompat.shouldShowRequestPermissionRationale(this,
                Manifest.permission.ACCESS_FINE_LOCATION)) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.location_permission_title)
                    .setMessage(R.string.location_permission_denied)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.open_app_settings, (dialog, which) -> {
                        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", getPackageName(), null));
                        startActivity(intent);
                    })
                    .show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.location_permission_title)
                .setMessage(R.string.location_permission_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.continue_label, (dialog, which) -> {
                    locationPermissionRequested = true;
                    ActivityCompat.requestPermissions(this,
                            new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION},
                            REQUEST_LOCATION_PERMISSION);
                })
                .show();
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void updateMyLocationLayer() {
        if (mMap != null && hasLocationPermission()) {
            mMap.setMyLocationEnabled(true);
        }
    }

    private void showCurrentLocation() {
        updateMyLocationLayer();
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location == null) {
                        Toast.makeText(this, R.string.location_unavailable,
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    userLocation = location;
                    LatLng currentLocation = new LatLng(location.getLatitude(),
                            location.getLongitude());
                    if (mMap != null) {
                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLocation, 15f),
                                650, null);
                        if (filterMode == FilterMode.NEARBY) {
                            refreshPlaces();
                        }
                    }
                })
                .addOnFailureListener(this, exception -> Toast.makeText(this,
                        getString(R.string.location_failed) + " " + exception.getLocalizedMessage(),
                        Toast.LENGTH_LONG).show());
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_LOCATION_PERMISSION) {
            return;
        }
        boolean granted = false;
        for (int result : grantResults) {
            granted |= result == PackageManager.PERMISSION_GRANTED;
        }
        if (!granted) {
            Toast.makeText(this, R.string.location_permission_denied, Toast.LENGTH_LONG).show();
            return;
        }
        updateMyLocationLayer();
        showCurrentLocation();
    }

    private void openDirections() {
        if (selectedPlace == null) {
            return;
        }
        LatLng destination = selectedPlace.getPosition();
        Uri navigationUri = Uri.parse("google.navigation:q="
                + destination.latitude + "," + destination.longitude);
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, navigationUri));
        } catch (ActivityNotFoundException noNavigationApp) {
            Uri mapUri = Uri.parse("geo:" + destination.latitude + ","
                    + destination.longitude + "?q=" + destination.latitude + ","
                    + destination.longitude + "("
                    + Uri.encode(getString(selectedPlace.getNameRes())) + ")");
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, mapUri));
            } catch (ActivityNotFoundException noMapApp) {
                Toast.makeText(this, R.string.directions_unavailable,
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private void animateOverlay(View view, long delay) {
        view.setAlpha(0f);
        view.setTranslationY(dp(20));
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delay)
                .setDuration(450)
                .start();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
