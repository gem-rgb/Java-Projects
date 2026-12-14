package com.king.myautomatedlocation;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.button.MaterialButton;

public class MapsActivity extends FragmentActivity implements OnMapReadyCallback {
    private static final int REQUEST_LOCATION_PERMISSION = 2000;
    private static final long LOCATION_UPDATE_INTERVAL_MS = 5000L;
    private static final long FASTEST_LOCATION_UPDATE_INTERVAL_MS = 2000L;
    private static final float FOLLOW_ZOOM = 16f;

    private final Handler statusHandler = new Handler(Looper.getMainLooper());
    private final Runnable statusRefresh = new Runnable() {
        @Override
        public void run() {
            updateLocationStatus();
            if (isResumed) {
                statusHandler.postDelayed(this, 1000L);
            }
        }
    };

    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;
    private TextView locationStatus;
    private MaterialButton followButton;
    private MaterialButton centerButton;
    private Marker userMarker;
    private Location lastLocation;
    private boolean isResumed;
    private boolean isFollowing = true;
    private boolean hasCenteredInitialLocation;
    private boolean permissionRequested;
    private boolean locationUpdatesRequested;

    private final LocationCallback locationCallback = new LocationCallback() {
        @Override
        public void onLocationResult(LocationResult result) {
            if (!isResumed) {
                return;
            }
            if (result == null || result.getLastLocation() == null) {
                updateStatus(R.string.location_status_waiting);
                return;
            }
            updateLocation(result.getLastLocation());
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_maps);

        locationStatus = findViewById(R.id.location_status);
        followButton = findViewById(R.id.follow_location);
        centerButton = findViewById(R.id.center_location);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        followButton.setOnClickListener(view -> toggleFollowMode());
        centerButton.setOnClickListener(view -> centerOnCurrentLocation());

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment == null) {
            updateStatus(R.string.location_status_map_unavailable);
            return;
        }
        mapFragment.getMapAsync(this);
        updateFollowButton();
    }

    @Override
    protected void onResume() {
        super.onResume();
        isResumed = true;
        statusHandler.removeCallbacks(statusRefresh);
        statusHandler.post(statusRefresh);
        startLocationUpdatesIfReady();
    }

    @Override
    protected void onPause() {
        isResumed = false;
        statusHandler.removeCallbacks(statusRefresh);
        stopLocationUpdates();
        super.onPause();
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        mMap.getUiSettings().setZoomControlsEnabled(true);
        mMap.getUiSettings().setCompassEnabled(true);
        mMap.getUiSettings().setMyLocationButtonEnabled(false);
        mMap.setMinZoomPreference(3f);
        mMap.setMaxZoomPreference(20f);
        mMap.setOnCameraMoveStartedListener(reason -> {
            if (reason == GoogleMap.OnCameraMoveStartedListener.REASON_GESTURE && isFollowing) {
                isFollowing = false;
                updateFollowButton();
            }
        });
        startLocationUpdatesIfReady();
    }

    private void startLocationUpdatesIfReady() {
        if (!isResumed || mMap == null) {
            return;
        }
        if (!hasLocationPermission()) {
            updateStatus(R.string.location_status_permission);
            return;
        }
        if (!isLocationEnabled()) {
            updateStatus(R.string.location_status_services_off);
            return;
        }

        if (locationUpdatesRequested) {
            return;
        }
        LocationRequest request = LocationRequest.create()
                .setInterval(LOCATION_UPDATE_INTERVAL_MS)
                .setFastestInterval(FASTEST_LOCATION_UPDATE_INTERVAL_MS)
                .setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);
        try {
            locationUpdatesRequested = true;
            fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
                    .addOnFailureListener(this, exception -> {
                        locationUpdatesRequested = false;
                        showLocationFailure(exception);
                    });
            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(this, location -> {
                        if (location != null && isResumed) {
                            updateLocation(location);
                        } else if (lastLocation == null) {
                            updateStatus(R.string.location_status_waiting);
                        }
                    })
                    .addOnFailureListener(this, this::showLocationFailure);
        } catch (SecurityException exception) {
            locationUpdatesRequested = false;
            updateStatus(R.string.location_status_permission);
        }
    }

    private void stopLocationUpdates() {
        if (locationUpdatesRequested) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
            locationUpdatesRequested = false;
        }
    }

    private void updateLocation(Location location) {
        lastLocation = location;
        LatLng position = new LatLng(location.getLatitude(), location.getLongitude());
        if (mMap != null) {
            if (userMarker == null) {
                userMarker = mMap.addMarker(new MarkerOptions()
                        .position(position)
                        .title(getString(R.string.my_location_marker))
                        .snippet(getAccuracyDescription(location)));
            } else {
                userMarker.setPosition(position);
                userMarker.setSnippet(getAccuracyDescription(location));
            }
            if (isFollowing || !hasCenteredInitialLocation) {
                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(position, FOLLOW_ZOOM));
                hasCenteredInitialLocation = true;
            }
        }
        updateLocationStatus();
    }

    private String getAccuracyDescription(Location location) {
        if (!location.hasAccuracy()) {
            return getString(R.string.location_accuracy_unknown);
        }
        return getString(R.string.location_accuracy, Math.round(location.getAccuracy()));
    }

    private void updateLocationStatus() {
        if (lastLocation == null) {
            return;
        }
        long ageSeconds = LocationFreshness.ageSeconds(
                System.currentTimeMillis(), lastLocation.getTime());
        String accuracy = getAccuracyDescription(lastLocation);
        if (!isLocationEnabled()) {
            locationStatus.setText(R.string.location_status_services_off);
        } else if (LocationFreshness.isStale(ageSeconds)) {
            locationStatus.setText(getString(R.string.location_status_stale,
                    ageSeconds / 60L, accuracy));
        } else {
            locationStatus.setText(getString(R.string.location_status_available,
                    ageSeconds, accuracy));
        }
    }

    private void updateStatus(int messageResource) {
        if (locationStatus != null) {
            locationStatus.setText(messageResource);
        }
    }

    private void showLocationFailure(Exception exception) {
        String detail = exception.getLocalizedMessage();
        String message = detail == null || detail.trim().isEmpty()
                ? getString(R.string.location_status_error)
                : getString(R.string.location_status_error_detail, detail);
        locationStatus.setText(message);
    }

    private boolean isLocationEnabled() {
        LocationManager manager = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (manager == null) {
            return false;
        }
        return manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                || manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void centerOnCurrentLocation() {
        if (!hasLocationPermission()) {
            requestLocationPermission();
            return;
        }
        if (!isLocationEnabled()) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.location_services_title)
                    .setMessage(R.string.location_services_message)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.open_location_settings, (dialog, which) ->
                            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)))
                    .show();
            updateStatus(R.string.location_status_services_off);
            return;
        }
        isFollowing = true;
        updateFollowButton();
        if (lastLocation != null && mMap != null) {
            LatLng position = new LatLng(lastLocation.getLatitude(), lastLocation.getLongitude());
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(position, FOLLOW_ZOOM));
            hasCenteredInitialLocation = true;
        }
        startLocationUpdatesIfReady();
        updateStatus(lastLocation == null ? R.string.location_status_waiting
                : R.string.location_status_following);
    }

    private void toggleFollowMode() {
        if (!hasLocationPermission()) {
            requestLocationPermission();
            return;
        }
        isFollowing = !isFollowing;
        updateFollowButton();
        if (isFollowing) {
            centerOnCurrentLocation();
        }
    }

    private void updateFollowButton() {
        if (followButton == null) {
            return;
        }
        followButton.setText(isFollowing
                ? R.string.follow_location_on : R.string.follow_location_off);
        followButton.setContentDescription(getString(isFollowing
                ? R.string.follow_location_on_accessibility
                : R.string.follow_location_off_accessibility));
    }

    private void requestLocationPermission() {
        if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                Manifest.permission.ACCESS_FINE_LOCATION)) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.location_permission_title)
                    .setMessage(R.string.location_permission_message)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.continue_label, (dialog, which) ->
                            requestPermissions())
                    .show();
            return;
        }
        if (permissionRequested) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.location_permission_title)
                    .setMessage(R.string.location_permission_settings_message)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.open_app_settings, (dialog, which) ->
                            openAppSettings())
                    .show();
            return;
        }
        requestPermissions();
    }

    private void requestPermissions() {
        permissionRequested = true;
        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION},
                REQUEST_LOCATION_PERMISSION);
    }

    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", getPackageName(), null));
        startActivity(intent);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_LOCATION_PERMISSION) {
            return;
        }
        boolean granted = false;
        for (int grantResult : grantResults) {
            granted |= grantResult == PackageManager.PERMISSION_GRANTED;
        }
        if (!granted) {
            isFollowing = false;
            updateFollowButton();
            updateStatus(R.string.location_status_permission_denied);
            Toast.makeText(this, R.string.location_permission_denied, Toast.LENGTH_LONG).show();
            return;
        }
        startLocationUpdatesIfReady();
    }
}
