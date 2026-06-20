package com.java.medigo.fragment;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.java.medigo.Adapter.ListingAdapter;
import com.java.medigo.R;
import com.java.medigo.databinding.FragmentListingBinding;
import com.java.medigo.model.Product;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ListingFragment extends Fragment {

    private FragmentListingBinding binding;
    private ListingAdapter adapter;
    private String categoryId;
    private boolean showAll = false;
    private boolean isDummy = false;
    private String dummyType = "";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            categoryId = getArguments().getString("categoryId");
            showAll = getArguments().getBoolean("showAll", false);
            isDummy = getArguments().getBoolean("isDummy", false);
            dummyType = getArguments().getString("dummyType", "");
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentListingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.listingRv.setLayoutManager(new LinearLayoutManager(getContext()));
        
        if (isDummy) {
            if ("Ambulance".equals(dummyType)) {
                binding.listingTitle.setText("Ambulance Services");
            } else if ("HomeCare".equals(dummyType)) {
                binding.listingTitle.setText("Home Nursing Care");
            } else if ("LabTests".equals(dummyType)) {
                binding.listingTitle.setText("Laboratory Tests");
            }
        }

        if (isDummy) {
            showDummyData();
        } else {
            loadFirebaseData();
        }

        binding.etSearchListing.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (adapter != null) {
                    adapter.filter(s.toString());
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void loadFirebaseData() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Query query;
        if (showAll) {
            query = db.collection("products");
        } else {
            query = db.collection("products").whereEqualTo("categoryId", categoryId);
        }

        query.get().addOnSuccessListener(ds -> {
            if (binding == null) return;
            if (!ds.isEmpty()) {
                List<Product> products = ds.toObjects(Product.class);
                setupAdapter(products);
            }
        });
    }

    private void showDummyData() {
        List<Product> products = new ArrayList<>();
        if ("Ambulance".equals(dummyType)) {
            products.add(Product.builder()
                    .productId("a1")
                    .name("Basic Life Support (BLS)")
                    .description("Our BLS ambulances are designed for patients who require medical transportation but do not need advanced life support. \n\nFeatures include: \n• Oxygen administration \n• Automated External Defibrillator (AED) \n• Basic medical kit \n• Trained medical technician onboard. \n\nIdeal for hospital transfers and non-emergency situations.")
                    .price(3500.0)
                    .categoryId("SERVICE")
                    .imageUrl(Collections.singletonList("https://www.lankahospitals.com/wp-content/uploads/2019/12/Ambulance-Services.jpg"))
                    .attributes(Arrays.asList(
                            new Product.Attribute("Oxygen", "Feature", Collections.singletonList("Available")),
                            new Product.Attribute("Technician", "Service", Collections.singletonList("Included"))
                    ))
                    .build());
            products.add(Product.builder()
                    .productId("a2")
                    .name("Advanced Life Support (ALS)")
                    .description("ALS ambulances are mobile ICUs equipped to handle critical emergencies. \n\nEquipped with: \n• Ventilator and cardiac monitor \n• Advanced drug kit \n• Defibrillator and suction machine \n• ICU-trained nurse or doctor. \n\nDedicated to saving lives during critical cardiac or respiratory emergencies.")
                    .price(7500.0)
                    .categoryId("SERVICE")
                    .imageUrl(Collections.singletonList("https://www.asirihealth.com/images/services/ambulance-service.jpg"))
                    .attributes(Arrays.asList(
                            new Product.Attribute("Ventilator", "Feature", Collections.singletonList("Available")),
                            new Product.Attribute("ICU Nurse", "Service", Collections.singletonList("Included"))
                    ))
                    .build());
            products.add(Product.builder()
                    .productId("a3")
                    .name("Air Ambulance (Helicopter)")
                    .description("The fastest way to transport critical patients across long distances within Sri Lanka. \n\nService provides: \n• Rapid response and deployment \n• Specialized medical team \n• Full ICU equipment onboard. \n\nWhen every second counts, our Air Ambulance service ensures rapid transfer to major specialized hospitals.")
                    .price(150000.0)
                    .categoryId("SERVICE")
                    .imageUrl(Collections.singletonList("https://www.senokair.com/wp-content/uploads/2018/06/senok-air-ambulance.jpg"))
                    .build());
        } else if ("HomeCare".equals(dummyType)) {
            products.add(Product.builder()
                    .productId("h1")
                    .name("Registered Nurse Visit")
                    .description("Get professional nursing care in the comfort of your home. \n\nServices include: \n• Wound dressing and care \n• Injections and IV administration \n• Vital signs monitoring \n• Post-operative care.")
                    .price(4500.0)
                    .categoryId("SERVICE")
                    .imageUrl(Collections.singletonList("https://www.careforu.lk/wp-content/uploads/2021/05/home-nursing-service-sri-lanka.jpg"))
                    .build());
            products.add(Product.builder()
                    .productId("h2")
                    .name("Elderly Care Companion")
                    .description("Compassionate care for your loved ones. Our trained caregivers assist senior citizens with daily activities, medication management, and emotional support.")
                    .price(3000.0)
                    .categoryId("SERVICE")
                    .imageUrl(Collections.singletonList("https://www.guardianlk.com/images/elder-care.jpg"))
                    .build());
        } else if ("LabTests".equals(dummyType)) {
            products.add(Product.builder()
                    .productId("l1")
                    .name("Full Blood Count (FBC)")
                    .description("A comprehensive screening test to check your overall health status, including anemia, infection, and other blood disorders.")
                    .price(1250.0)
                    .categoryId("SERVICE")
                    .imageUrl(Collections.singletonList("https://www.asirihealth.com/images/services/fbc-test.jpg"))
                    .build());
            products.add(Product.builder()
                    .productId("l2")
                    .name("Lipid Profile")
                    .description("Measures cholesterol and triglyceride levels in your blood to assess your risk of developing cardiovascular disease.")
                    .price(2500.0)
                    .categoryId("SERVICE")
                    .imageUrl(Collections.singletonList("https://www.lankahospitals.com/wp-content/uploads/2019/12/Lipid-Profile.jpg"))
                    .build());
            products.add(Product.builder()
                    .productId("l3")
                    .name("Liver Function Test (LFT)")
                    .description("A group of blood tests that measure enzymes, proteins, and other substances produced by the liver to check its health.")
                    .price(3200.0)
                    .categoryId("SERVICE")
                    .imageUrl(Collections.singletonList("https://www.asirihealth.com/images/services/lft-test.jpg"))
                    .build());
            products.add(Product.builder()
                    .productId("l4")
                    .name("HBA1C (Diabetes Test)")
                    .description("Measures your average blood sugar levels over the past 3 months. It's the primary test for diabetes management.")
                    .price(1800.0)
                    .categoryId("SERVICE")
                    .imageUrl(Collections.singletonList("https://www.lankahospitals.com/wp-content/uploads/2019/12/Hba1c-Test.jpg"))
                    .build());
            products.add(Product.builder()
                    .productId("l5")
                    .name("Kidney Function Test (KFT)")
                    .description("Checks how well your kidneys are working by measuring levels of substances like creatinine and urea in the blood.")
                    .price(2800.0)
                    .categoryId("SERVICE")
                    .imageUrl(Collections.singletonList("https://www.asirihealth.com/images/services/kft-test.jpg"))
                    .build());
        }
        setupAdapter(products);
    }

    private void setupAdapter(List<Product> products) {
        adapter = new ListingAdapter(products, product -> {
            if (isDummy) {

                Toast.makeText(getContext(), product.getName() + " details coming soon", Toast.LENGTH_SHORT).show();
            } else {

                Bundle bundle = new Bundle();
                bundle.putString("productId", product.getProductId());
                ProductDetailsFragment productDetailsFragment = new ProductDetailsFragment();
                productDetailsFragment.setArguments(bundle);
                
                if (getActivity() instanceof com.java.medigo.Activity.MainActivity) {
                    ((com.java.medigo.Activity.MainActivity) getActivity()).loadFragment(productDetailsFragment, true);
                }
            }
        });
        binding.listingRv.setAdapter(adapter);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
