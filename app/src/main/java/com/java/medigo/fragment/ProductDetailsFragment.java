package com.java.medigo.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.java.medigo.Activity.MainActivity;
import com.java.medigo.Activity.SignInActivity;
import com.java.medigo.Adapter.SectionAdapter;
import com.java.medigo.R;
import com.java.medigo.databinding.FragmentProductDetailsBinding;
import com.java.medigo.model.Product;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProductDetailsFragment extends Fragment {

    private String productId;
    private FragmentProductDetailsBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private Product currentProduct;
    private Map<String, String> selectedAttributes = new HashMap<>();

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            productId = getArguments().getString("productId");
        }
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentProductDetailsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        

        Animation fadeIn = AnimationUtils.loadAnimation(getContext(), R.anim.fade_in);
        view.startAnimation(fadeIn);

        setupUI();
        loadProductData();
    }

    private void setupUI() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).hideBottomNav();
        }

        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                requireActivity().getSupportFragmentManager().popBackStack();
            }
        });

        binding.btnBook.setOnClickListener(v -> {
            Animation anim = AnimationUtils.loadAnimation(getContext(), R.anim.click_animation);
            v.startAnimation(anim);

            if (mAuth.getCurrentUser() == null) {
                Toast.makeText(getContext(), "Please login to book", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(getContext(), SignInActivity.class);
                startActivity(intent);
                return;
            }

            if (currentProduct != null && currentProduct.getAttributes() != null) {
                for (Product.Attribute attr : currentProduct.getAttributes()) {
                    if (!selectedAttributes.containsKey(attr.getName())) {
                        Toast.makeText(getContext(), "Please select " + attr.getName(), Toast.LENGTH_SHORT).show();
                        return;
                    }
                }
            }

            if (currentProduct != null) {
                PaymentFragment paymentFragment = PaymentFragment.newInstance(currentProduct);
                getParentFragmentManager().beginTransaction()
                        .replace(R.id.fragmentContainer, paymentFragment)
                        .addToBackStack(null)
                        .commit();
            }
        });
    }

    private void loadProductData() {
        if (productId == null) return;

        db.collection("products")
                .document(productId)
                .addSnapshotListener((documentSnapshot, e) -> {
                    if (e != null) {
                        Log.e("MediGo", "Listen failed.", e);
                        return;
                    }

                    if (documentSnapshot != null && documentSnapshot.exists()) {
                        currentProduct = documentSnapshot.toObject(Product.class);
                        if (currentProduct != null) {
                            displayProductInfo(currentProduct);
                        }
                    } else {
                        searchByField();
                    }
                });
    }

    private void searchByField() {
        db.collection("products")
                .whereEqualTo("productId", productId)
                .get()
                .addOnSuccessListener(qds -> {
                    if (!qds.isEmpty()) {
                        currentProduct = qds.getDocuments().get(0).toObject(Product.class);
                        if (currentProduct != null) {
                            displayProductInfo(currentProduct);
                        }
                    }
                });
    }

    private void displayProductInfo(Product product) {
        if (binding == null) return;


        Animation fadeIn = AnimationUtils.loadAnimation(getContext(), R.anim.fade_in);
        binding.productImgSlider.startAnimation(fadeIn);
        binding.detailsTitle.startAnimation(fadeIn);

        binding.detailsTitle.setText(product.getName());
        binding.detailsPrice.setText("Rs. " + String.format("%,.0f", product.getPrice()));
        binding.detailsDesc.setText(product.getDescription());

        binding.detailsPatients.setText(String.valueOf(product.getPatientCount()) + "+");
        binding.detailsReviewCount.setText("(" + product.getReviewCount() + " Reviews)");
        binding.detailsExperience.setText(String.valueOf(product.getExperience()) + " Yrs");
        binding.detailsDailyPatients.setText(String.valueOf(product.getDailyPatientCount()));

        int available = product.getDailyPatientCount() - product.getBookedCount();
        binding.detailsAvailableSlots.setText(String.valueOf(Math.max(0, available)));

        if (available <= 0) {
            binding.btnBook.setEnabled(false);
            binding.btnBook.setText("No Slots");
            binding.btnBook.setAlpha(0.5f);
        } else {
            binding.btnBook.setEnabled(true);
            binding.btnBook.setText("Book Now");
            binding.btnBook.setAlpha(1.0f);
        }

        binding.detailsRatingBar.setRating(product.getRating());
        binding.detailsRatingText.setText(String.valueOf(product.getRating()));

        if (product.getImageUrl() != null && !product.getImageUrl().isEmpty()) {
            Glide.with(requireContext())
                    .load(product.getImageUrl().get(0))
                    .placeholder(R.drawable.doctor)
                    .centerCrop()
                    .into(binding.productImgSlider);
        }

        binding.productDetailsAttributeContainer.removeAllViews();
        selectedAttributes.clear();
        if (product.getAttributes() != null) {
            product.getAttributes().forEach(attribute -> {
                renderAttribute(attribute, binding.productDetailsAttributeContainer);
            });
        }

        loadSimilarProducts();
    }

    private void loadSimilarProducts() {
        db.collection("products")
                .limit(6)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                        if (binding == null) return;
                        if (!queryDocumentSnapshots.isEmpty()) {
                            List<Product> products = queryDocumentSnapshots.toObjects(Product.class);
                            LinearLayoutManager layoutManager = new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false);
                            binding.productDetailsSimilarSection.itemSectionContainer.setLayoutManager(layoutManager);
                            SectionAdapter adapter = new SectionAdapter(products, product -> {
                                Bundle bundle = new Bundle();
                                bundle.putString("productId", product.getProductId());
                                ProductDetailsFragment detailsFragment = new ProductDetailsFragment();
                                detailsFragment.setArguments(bundle);
                                getParentFragmentManager().beginTransaction()
                                        .replace(R.id.fragmentContainer, detailsFragment)
                                        .addToBackStack(null)
                                        .commit();
                            });
                            binding.productDetailsSimilarSection.itemSectionTitle.setText("Care You Can Trust");
                            binding.productDetailsSimilarSection.itemSectionContainer.setAdapter(adapter);
                        }
                    }
                });
    }

    private void renderAttribute(Product.Attribute attribute, ViewGroup container) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        TextView label = new TextView(getContext());
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(200, ViewGroup.LayoutParams.WRAP_CONTENT);
        layoutParams.gravity = Gravity.CENTER_VERTICAL;
        label.setLayoutParams(layoutParams);
        label.setText(attribute.getName());
        row.addView(label);

        ChipGroup group = new ChipGroup(getContext());
        group.setSingleSelection(true);
        group.setSelectionRequired(false);

        attribute.getValues().forEach(value -> {
            Chip chip = new Chip(getContext());
            chip.setText(value);
            chip.setCheckable(true);
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    selectedAttributes.put(attribute.getName(), value);
                } else {
                    selectedAttributes.remove(attribute.getName());
                }
            });
            group.addView(chip);
        });
        row.addView(group);
        container.addView(row);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).showBottomNav();
        }
        binding = null;
    }
}
