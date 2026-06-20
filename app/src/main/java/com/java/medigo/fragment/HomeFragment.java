package com.java.medigo.fragment;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.java.medigo.Activity.MainActivity;
import com.java.medigo.Adapter.SectionAdapter;
import com.java.medigo.R;
import com.java.medigo.databinding.FragmentHomeBinding;
import com.java.medigo.model.Booking;
import com.java.medigo.model.Product;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private ListenerRegistration appointmentListener;
    private MapView map = null;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        Configuration.getInstance().load(getContext(), PreferenceManager.getDefaultSharedPreferences(getContext()));
        
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        setupServiceClickListeners();

        binding.btnCallNow.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:+94112345678"));
            startActivity(intent);
        });

        binding.btnOpenMap.setOnClickListener(v -> {
            loadFragment(new MapFragment());
        });

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        

        map = binding.homeMapView;
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.ALWAYS);

        GeoPoint startPoint = new GeoPoint(6.8915, 79.8660);
        map.getController().setZoom(15.0);
        map.getController().setCenter(startPoint);

        Marker startMarker = new Marker(map);
        startMarker.setPosition(startPoint);
        startMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        startMarker.setTitle("ST. Ann Nursing Clinic");
        map.getOverlays().add(startMarker);

        loadUpcomingAppointment();
        loadSimilarProducts();
    }

    private void setupServiceClickListeners() {
        binding.serviceConsultation.setOnClickListener(v -> loadFragment(new FindDoctorFragment()));

        binding.serviceAmbulance.setOnClickListener(v -> {
            Bundle bundle = new Bundle();
            bundle.putBoolean("isDummy", true);
            bundle.putString("dummyType", "Ambulance");
            ListingFragment fragment = new ListingFragment();
            fragment.setArguments(bundle);
            loadFragment(fragment);
        });

        binding.serviceHomeCare.setOnClickListener(v -> {
            Bundle bundle = new Bundle();
            bundle.putBoolean("isDummy", true);
            bundle.putString("dummyType", "HomeCare");
            ListingFragment fragment = new ListingFragment();
            fragment.setArguments(bundle);
            loadFragment(fragment);
        });

        binding.serviceLabTests.setOnClickListener(v -> {
            Bundle bundle = new Bundle();
            bundle.putBoolean("isDummy", true);
            bundle.putString("dummyType", "LabTests");
            ListingFragment fragment = new ListingFragment();
            fragment.setArguments(bundle);
            loadFragment(fragment);
        });
    }

    private void loadFragment(Fragment fragment) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).loadFragment(fragment, true);
        } else {
            getParentFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, fragment)
                    .addToBackStack(null)
                    .commit();
        }
    }

    private void loadUpcomingAppointment() {
        if (mAuth.getCurrentUser() == null) {
            if (binding != null) binding.upcomingAppointmentCard.setVisibility(View.GONE);
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();

        appointmentListener = db.collection("Bookings")
                .whereEqualTo("userId", userId)
                .orderBy("date", Query.Direction.DESCENDING)
                .limit(1)
                .addSnapshotListener((value, error) -> {
                    if (binding == null) return;

                    if (error != null) {
                        Log.e("MediGo", "Error loading upcoming appointment", error);
                        return;
                    }

                    if (value != null && !value.isEmpty()) {
                        Booking latestBooking = value.toObjects(Booking.class).get(0);
                        binding.upcomingAppointmentCard.setVisibility(View.VISIBLE);
                        binding.tvUpcomingDoctor.setText(latestBooking.getTitle());
                        binding.tvUpcomingDate.setText(latestBooking.getDate());
                        binding.btnUpcomingStatus.setText(latestBooking.getStatus());
                    } else {
                        binding.upcomingAppointmentCard.setVisibility(View.GONE);
                    }
                });
    }

    private void loadSimilarProducts() {
        db.collection("products")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                        if (binding == null) return;
                        if (!queryDocumentSnapshots.isEmpty()) {
                            List<Product> products = queryDocumentSnapshots.toObjects(Product.class);
                            LinearLayoutManager layoutManager = new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false);
                            binding.homeSimilarSection.itemSectionContainer.setLayoutManager(layoutManager);

                            SectionAdapter adapter = new SectionAdapter(products, product -> {
                                Bundle bundle = new Bundle();
                                bundle.putString("productId", product.getDocumentId());
                                ProductDetailsFragment productDetailsFragment = new ProductDetailsFragment();
                                productDetailsFragment.setArguments(bundle);

                                loadFragment(productDetailsFragment);
                            });
                            binding.homeSimilarSection.itemSectionTitle.setText("Care You Can Trust");
                            binding.homeSimilarSection.itemSectionContainer.setAdapter(adapter);
                        }
                    }
                });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (map != null) map.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (map != null) map.onPause();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (appointmentListener != null) {
            appointmentListener.remove();
        }
        binding = null;
    }
}
