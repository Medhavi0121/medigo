package com.java.medigo.fragment;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.java.medigo.R;
import com.java.medigo.Activity.MainActivity;

public class MapFragment extends Fragment implements OnMapReadyCallback {

    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private final LatLng OFFICE = new LatLng(6.8915, 79.8660);

    private LatLng lastUserLatLng;
    private boolean firstUpdate = true;
    private TextView distanceTxt, timeTxt;
    private View myLocationBtn, navigateBtn, backBtn, locationDetailCard;
    private final List<RouteInfo> routeInfoList = new ArrayList<>();

    private Marker userMarker;
    private final List<Polyline> routePolylines = new ArrayList<>();

    private static final String API_KEY = "AIzaSyBivtS06f3FGmfyYMm7oSxN07d5_EhZmCY";

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_map, container, false);

        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).hideBottomNav();
        }

        distanceTxt = view.findViewById(R.id.distanceTxt);
        timeTxt = view.findViewById(R.id.timeTxt);
        myLocationBtn = view.findViewById(R.id.fabMyLocation);
        navigateBtn = view.findViewById(R.id.btnViewDetails);
        backBtn = view.findViewById(R.id.btnBack);
        locationDetailCard = view.findViewById(R.id.locationDetailCard);

        backBtn.setOnClickListener(v -> requireActivity().onBackPressed());

        myLocationBtn.setOnClickListener(v -> {
            if (lastUserLatLng != null && mMap != null) {
                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(lastUserLatLng, 16f));
            }
        });

        navigateBtn.setOnClickListener(v -> {
            if (!hasPermission()) {
                requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 100);
                return;
            }

            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(location -> {
                        if (location == null) {
                            Toast.makeText(getContext(), "Getting location...", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        lastUserLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                        fetchRoutesFromRoutesAPI(lastUserLatLng, OFFICE);
                    });
            startLocationUpdates();
        });

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        return view;
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        mMap.getUiSettings().setZoomControlsEnabled(false);
        mMap.getUiSettings().setMyLocationButtonEnabled(false);

        mMap.addMarker(new MarkerOptions()
                .position(OFFICE)
                .title("ST. Ann Nursing Clinic")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));

        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(OFFICE, 14f));
        locationDetailCard.setVisibility(View.VISIBLE);

        if (hasPermission()) {
            mMap.setMyLocationEnabled(true);
        } else {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 100);
        }

        mMap.setOnPolylineClickListener(clicked -> {
            for (Polyline p : routePolylines) {
                p.setColor(0xFFB0BEC5);
                p.setWidth(8f);
            }
            clicked.setColor(0xFFFF6D00);
            clicked.setWidth(14f);

            int index = routePolylines.indexOf(clicked);
            if (index != -1 && index < routeInfoList.size()) {
                RouteInfo info = routeInfoList.get(index);
                updateUI(info.distance, info.duration);
            }
        });

        startLocationUpdates();
    }

    private void fetchRoutesFromRoutesAPI(LatLng origin, LatLng dest) {
        new Thread(() -> {
            try {
                URL url = new URL("https://routes.googleapis.com/directions/v2:computeRoutes");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("X-Goog-Api-Key", API_KEY);
                conn.setRequestProperty("X-Goog-FieldMask", "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline");
                conn.setDoOutput(true);

                JSONObject body = new JSONObject();
                JSONObject originObj = new JSONObject();
                JSONObject destObj = new JSONObject();
                JSONObject originLatLng = new JSONObject();
                originLatLng.put("latitude", origin.latitude);
                originLatLng.put("longitude", origin.longitude);
                JSONObject destLatLng = new JSONObject();
                destLatLng.put("latitude", dest.latitude);
                destLatLng.put("longitude", dest.longitude);

                originObj.put("location", new JSONObject().put("latLng", originLatLng));
                destObj.put("location", new JSONObject().put("latLng", destLatLng));
                body.put("origin", originObj);
                body.put("destination", destObj);
                body.put("travelMode", "DRIVE");
                body.put("routingPreference", "TRAFFIC_AWARE");
                body.put("computeAlternativeRoutes", true);
                body.put("languageCode", "en");

                OutputStream os = conn.getOutputStream();
                os.write(body.toString().getBytes());
                os.flush();
                os.close();

                int code = conn.getResponseCode();
                InputStreamReader streamReader = (code == 200) ? new InputStreamReader(conn.getInputStream()) : new InputStreamReader(conn.getErrorStream());
                BufferedReader br = new BufferedReader(streamReader);
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);

                if (code != 200) {
                    requireActivity().runOnUiThread(() -> Toast.makeText(getContext(), "Routes API ERROR " + code, Toast.LENGTH_SHORT).show());
                    return;
                }

                JSONObject json = new JSONObject(sb.toString());
                JSONArray routes = json.getJSONArray("routes");

                requireActivity().runOnUiThread(() -> {
                    clearRoutes();
                    for (int i = 0; i < routes.length(); i++) {
                        try {
                            JSONObject route = routes.getJSONObject(i);
                            float distance = (float) route.getDouble("distanceMeters");
                            String durationStr = route.getString("duration").replace("s", "");
                            int duration = (int) Float.parseFloat(durationStr);

                            RouteInfo info = new RouteInfo();
                            info.distance = distance;
                            info.duration = duration;
                            routeInfoList.add(info);

                            String poly = route.getJSONObject("polyline").getString("encodedPolyline");
                            List<LatLng> points = decodePoly(poly);

                            Polyline polyline = mMap.addPolyline(new PolylineOptions()
                                    .addAll(points)
                                    .width(i == 0 ? 16f : 9f)
                                    .color(i == 0 ? 0xFFD50000 : 0xFFB0BEC5));
                            polyline.setClickable(true);
                            routePolylines.add(polyline);

                            if (i == 0) updateUI(distance, duration);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                });
            } catch (Exception e) {
                requireActivity().runOnUiThread(() -> Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private void updateUI(float meters, int seconds) {
        float km = meters / 1000f;
        int min = seconds / 60;
        distanceTxt.setText(km < 1 ? (int) meters + " m" : String.format(Locale.getDefault(), "%.1f km", km));
        timeTxt.setText(min < 1 ? "<1 min" : min + " min");
    }

    private void clearRoutes() {
        for (Polyline p : routePolylines) p.remove();
        routePolylines.clear();
        routeInfoList.clear();
    }

    private void updateUserMarker() {
        if (mMap == null || lastUserLatLng == null) return;
        if (userMarker == null) {
            userMarker = mMap.addMarker(new MarkerOptions()
                    .position(lastUserLatLng)
                    .title("You")
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));
        } else {
            userMarker.setPosition(lastUserLatLng);
        }
    }

    private void startLocationUpdates() {
        LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000).build();
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult result) {
                Location loc = result.getLastLocation();
                if (loc == null) return;
                lastUserLatLng = new LatLng(loc.getLatitude(), loc.getLongitude());
                updateUserMarker();
                if (firstUpdate) {
                    firstUpdate = false;
                    LatLngBounds bounds = new LatLngBounds.Builder().include(lastUserLatLng).include(OFFICE).build();
                    mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 150));
                }
            }
        };

        if (hasPermission()) {
            fusedLocationClient.requestLocationUpdates(request, locationCallback, requireActivity().getMainLooper());
        }
    }

    private boolean hasPermission() {
        return ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onStop() {
        super.onStop();
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).showBottomNav();
        }
    }

    private List<LatLng> decodePoly(String encoded) {
        List<LatLng> poly = new ArrayList<>();
        int index = 0, len = encoded.length();
        int lat = 0, lng = 0;
        while (index < len) {
            int b, shift = 0, result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlat = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lat += dlat;
            shift = 0;
            result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlng = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lng += dlng;
            poly.add(new LatLng(lat / 1E5, lng / 1E5));
        }
        return poly;
    }

    private static class RouteInfo {
        float distance;
        int duration;
    }
}
