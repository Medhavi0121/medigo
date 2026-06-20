package com.java.medigo.fragment;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.FirebaseFirestore;
import com.java.medigo.Adapter.CategoryAdapter;
import com.java.medigo.Adapter.ListingAdapter;
import com.java.medigo.R;
import com.java.medigo.databinding.FragmentFindDoctorBinding;
import com.java.medigo.model.Category;
import com.java.medigo.model.Product;

import java.util.ArrayList;
import java.util.List;

public class FindDoctorFragment extends Fragment {

    private FragmentFindDoctorBinding binding;
    private FirebaseFirestore db;
    private List<Product> allDoctors = new ArrayList<>();
    private List<Category> allCategories = new ArrayList<>();
    private ListingAdapter doctorsAdapter;
    private CategoryAdapter categoryAdapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentFindDoctorBinding.inflate(inflater, container, false);
        db = FirebaseFirestore.getInstance();
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupRecyclerViews();
        loadCategories();
        loadAllDoctors();
        setupSearch();

        binding.tvSeeAllDoctors.setOnClickListener(v -> {
            Bundle bundle = new Bundle();
            bundle.putBoolean("showAll", true);
            ListingFragment listingFragment = new ListingFragment();
            listingFragment.setArguments(bundle);
            
            getParentFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, listingFragment)
                    .addToBackStack(null)
                    .commit();
        });
    }

    private void setupRecyclerViews() {
        binding.rvSpecialties.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.rvTopDoctors.setLayoutManager(new LinearLayoutManager(getContext()));
        doctorsAdapter = new ListingAdapter(new ArrayList<>(allDoctors), product -> {
            Bundle bundle = new Bundle();
            bundle.putString("productId", product.getProductId());
            ProductDetailsFragment detailsFragment = new ProductDetailsFragment();
            detailsFragment.setArguments(bundle);
            getParentFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, detailsFragment)
                    .addToBackStack(null)
                    .commit();
        });
        binding.rvTopDoctors.setAdapter(doctorsAdapter);
    }

    private void loadCategories() {
        db.collection("Categories").get().addOnSuccessListener(qds -> {
            if (!qds.isEmpty()) {
                allCategories = qds.toObjects(Category.class);
                categoryAdapter = new CategoryAdapter(allCategories, CategoryAdapter.TYPE_MINI, category -> {
                    Bundle bundle = new Bundle();
                    bundle.putString("categoryId", category.getCategoryId());
                    ListingFragment listingFragment = new ListingFragment();
                    listingFragment.setArguments(bundle);
                    getParentFragmentManager().beginTransaction()
                            .replace(R.id.fragmentContainer, listingFragment)
                            .addToBackStack(null)
                            .commit();
                });
                binding.rvSpecialties.setAdapter(categoryAdapter);
            }
        });
    }

    private void loadAllDoctors() {
        db.collection("products").get().addOnSuccessListener(qds -> {
            if (!qds.isEmpty()) {
                allDoctors.clear();
                allDoctors.addAll(qds.toObjects(Product.class));
                doctorsAdapter.updateList(new ArrayList<>(allDoctors));
            }
        });
    }

    private void setupSearch() {
        binding.etSearchDoctor.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString();
                filterDoctors(query);
                if (categoryAdapter != null) categoryAdapter.filter(query);
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void filterDoctors(String query) {
        List<Product> filteredList = new ArrayList<>();
        if (query.isEmpty()) {
            filteredList.addAll(allDoctors);
        } else {
            String filterPattern = query.toLowerCase().trim();
            for (Product doctor : allDoctors) {
                if (doctor.getName().toLowerCase().contains(filterPattern) || 
                    (doctor.getDescription() != null && doctor.getDescription().toLowerCase().contains(filterPattern))) {
                    filteredList.add(doctor);
                }
            }
        }
        doctorsAdapter.updateList(filteredList);
    }
}
