package com.java.medigo.fragment;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.java.medigo.Activity.MainActivity;
import com.java.medigo.R;
import com.java.medigo.model.Booking;
import com.java.medigo.model.User;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class EditProfileFragment extends Fragment {

    private TextInputEditText etName, etEmail, etPhone;
    private ImageView imgEditProfile;
    private TextView tvLogout, tvMemberSince;
    private BarChart barChart;
    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private StorageReference storageReference;
    private Uri imageUri;
    private String currentImageUrl;
    private Context mContext;
    private ProgressDialog progressDialog;

    private final ActivityResultLauncher<Intent> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    imageUri = result.getData().getData();
                    Glide.with(this)
                            .load(imageUri)
                            .circleCrop()
                            .into(imgEditProfile);
                }
            }
    );

    private final ActivityResultLauncher<Intent> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    Glide.with(this)
                            .load(imageUri)
                            .circleCrop()
                            .into(imgEditProfile);
                }
            }
    );

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        mContext = context;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        firebaseAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        storageReference = storage.getReference();

        progressDialog = new ProgressDialog(mContext);
        progressDialog.setMessage("Updating profile...");
        progressDialog.setCancelable(false);

        etName = view.findViewById(R.id.etEditName);
        etEmail = view.findViewById(R.id.etEditEmail);
        etPhone = view.findViewById(R.id.etEditPhone);
        imgEditProfile = view.findViewById(R.id.imgEditProfile);
        tvLogout = view.findViewById(R.id.tvLogout);
        tvMemberSince = view.findViewById(R.id.tvMemberSince);
        barChart = view.findViewById(R.id.barChart);

        if (firebaseAuth.getCurrentUser() != null) {
            loadUserData();
            fetchBookingDataAndSetupChart();
        }

        view.findViewById(R.id.btnChangePhoto).setOnClickListener(this::showPhotoPopupMenu);
        view.findViewById(R.id.btnSaveProfile).setOnClickListener(v -> saveProfileData());
        tvLogout.setOnClickListener(v -> showLogoutConfirmation());

        View btnBack = view.findViewById(R.id.btnBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> handleBackNavigation());
        }

        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleBackNavigation();
            }
        });

        return view;
    }

    private void showPhotoPopupMenu(View view) {
        PopupMenu popupMenu = new PopupMenu(mContext, view);
        popupMenu.getMenu().add("Camera");
        popupMenu.getMenu().add("Gallery");
        
        popupMenu.setOnMenuItemClickListener(item -> {
            if (item.getTitle().equals("Camera")) {
                openCamera();
            } else if (item.getTitle().equals("Gallery")) {
                openGallery();
            }
            return true;
        });
        popupMenu.show();
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        galleryLauncher.launch(intent);
    }

    private void openCamera() {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.TITLE, "New Profile Picture");
        values.put(MediaStore.Images.Media.DESCRIPTION, "From Camera");
        imageUri = mContext.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);

        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        intent.putExtra(MediaStore.EXTRA_OUTPUT, imageUri);
        cameraLauncher.launch(intent);
    }

    private void fetchBookingDataAndSetupChart() {
        if (firebaseAuth.getCurrentUser() == null) return;
        String uid = firebaseAuth.getCurrentUser().getUid();
        db.collection("Bookings")
                .whereEqualTo("userId", uid)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    Map<Integer, Float> monthlyExpenses = new TreeMap<>();

                    for (int i = 0; i < 5; i++) monthlyExpenses.put(i, 0f);

                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        Booking booking = doc.toObject(Booking.class);
                        if (booking != null && booking.getDate() != null) {
                            int monthIndex = getMonthIndex(booking.getDate());
                            if (monthIndex != -1 && monthIndex < 5) {
                                float currentTotal = monthlyExpenses.getOrDefault(monthIndex, 0f);
                                monthlyExpenses.put(monthIndex, currentTotal + (float) booking.getAmount());
                            }
                        }
                    }
                    setupBarChart(monthlyExpenses);
                });
    }

    private int getMonthIndex(String dateString) {
        if (dateString.contains("January")) return 0;
        if (dateString.contains("February")) return 1;
        if (dateString.contains("March")) return 2;
        if (dateString.contains("April")) return 3;
        if (dateString.contains("May")) return 4;
        return -1;
    }

    private void setupBarChart(Map<Integer, Float> monthlyExpenses) {
        if (barChart == null) return;
        ArrayList<BarEntry> entries = new ArrayList<>();
        for (Map.Entry<Integer, Float> entry : monthlyExpenses.entrySet()) {
            entries.add(new BarEntry(entry.getKey(), entry.getValue()));
        }

        BarDataSet dataSet = new BarDataSet(entries, "Medical Expenses (LKR)");
        dataSet.setColor(Color.parseColor("#1A73E8"));
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueTextSize(10f);

        BarData barData = new BarData(dataSet);
        barChart.setData(barData);

        final String[] months = {"Jan", "Feb", "Mar", "Apr", "May"};
        XAxis xAxis = barChart.getXAxis();
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int index = (int) value;
                if (index >= 0 && index < months.length) {
                    return months[index];
                }
                return "";
            }
        });
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setLabelCount(months.length);

        barChart.getDescription().setEnabled(false);
        barChart.animateY(1500);
        barChart.getLegend().setEnabled(true);
        barChart.invalidate();
    }

    private void handleBackNavigation() {
        if (getParentFragmentManager().getBackStackEntryCount() > 0) {
            getParentFragmentManager().popBackStack();
        } else {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToHome();
            }
        }
    }

    private void showLogoutConfirmation() {
        new AlertDialog.Builder(mContext)
                .setTitle("Sign Out")
                .setMessage("Are you sure you want to sign out?")
                .setPositiveButton("Logout", (dialog, which) -> {
                    firebaseAuth.signOut();
                    if (getActivity() instanceof MainActivity) {
                        ((MainActivity) getActivity()).resetUIForLoggedOutUser();
                        ((MainActivity) getActivity()).navigateToHome();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void loadUserData() {
        if (firebaseAuth.getCurrentUser() == null) return;
        String uid = firebaseAuth.getCurrentUser().getUid();
        db.collection("Users").document(uid).get().addOnSuccessListener(ds -> {
            if (ds.exists()) {
                User user = ds.toObject(User.class);
                if (user != null) {
                    if (etName != null) etName.setText(user.getName());
                    if (etEmail != null) etEmail.setText(user.getEmail());
                    currentImageUrl = user.getProfilePicUrl();
                    if (user.getPhone() != null && etPhone != null) etPhone.setText(user.getPhone());
                    if (user.getCreatedAt() != null && tvMemberSince != null) tvMemberSince.setText(user.getCreatedAt());
                    
                    if (isAdded() && imgEditProfile != null) {
                        if (currentImageUrl != null && !currentImageUrl.isEmpty() && !currentImageUrl.equals("default")) {
                            Glide.with(this)
                                    .load(currentImageUrl)
                                    .circleCrop()
                                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                                    .placeholder(R.drawable.person)
                                    .error(R.drawable.person)
                                    .into(imgEditProfile);
                        } else {
                            imgEditProfile.setImageResource(R.drawable.person);
                        }
                    }
                }
            }
        });
    }

    private void saveProfileData() {
        String name = etName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(mContext, "Name cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        progressDialog.show();

        if (imageUri != null) {
            uploadImageAndSaveData(name, phone);
        } else {
            updateFirestoreData(name, phone, currentImageUrl);
        }
    }

    private void uploadImageAndSaveData(String name, String phone) {
        if (firebaseAuth.getCurrentUser() == null) {
            progressDialog.dismiss();
            return;
        }
        String uid = firebaseAuth.getCurrentUser().getUid();
        StorageReference fileRef = storageReference.child("profile_pics/" + uid + ".jpg");
        
        fileRef.putFile(imageUri)
                .addOnSuccessListener(ts -> fileRef.getDownloadUrl().addOnSuccessListener(uri -> {
                    updateFirestoreData(name, phone, uri.toString());
                }))
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    Toast.makeText(mContext, "Upload failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void updateFirestoreData(String name, String phone, String imageUrl) {
        if (firebaseAuth.getCurrentUser() == null) {
            progressDialog.dismiss();
            return;
        }
        String uid = firebaseAuth.getCurrentUser().getUid();
        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("phone", phone);
        if (imageUrl != null) data.put("profilePicUrl", imageUrl);

        db.collection("Users").document(uid).set(data, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    progressDialog.dismiss();
                    if (isAdded()) {
                        Toast.makeText(mContext, "Profile updated successfully", Toast.LENGTH_SHORT).show();
                        imageUri = null;
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).fetchUserBasicData();
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    Toast.makeText(mContext, "Update failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
