package com.java.medigo.fragment;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.java.medigo.R;
import com.java.medigo.databinding.FragmentPaymentBinding;
import com.java.medigo.model.Booking;
import com.java.medigo.model.Product;
import com.java.medigo.model.User;
import com.java.medigo.utils.NotificationHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.Executor;

import lk.payhere.androidsdk.PHConfigs;
import lk.payhere.androidsdk.PHConstants;
import lk.payhere.androidsdk.PHMainActivity;
import lk.payhere.androidsdk.PHResponse;
import lk.payhere.androidsdk.model.InitRequest;
import lk.payhere.androidsdk.model.StatusResponse;

public class PaymentFragment extends Fragment {

    private FragmentPaymentBinding binding;
    private Product product;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private boolean isCardSelected = true;
    private String currentUserPhone = "";
    private String categoryName = "Specialist";

    private final double SERVICE_CHARGE = 500.0;
    private double totalAmount = 0.0;
    private final String MERCHANT_ID = "1224929";


    private Executor executor;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;

    public static PaymentFragment newInstance(Product product) {
        PaymentFragment fragment = new PaymentFragment();
        fragment.product = product;
        return fragment;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentPaymentBinding.inflate(inflater, container, false);
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupBiometric(); 

        if (product != null) {
            double consultationFee = product.getPrice();
            totalAmount = consultationFee + SERVICE_CHARGE;

            binding.payDoctorName.setText(product.getName());
            
            
            if (product.getCategoryId() != null) {
                db.collection("Categories").document(product.getCategoryId())
                        .get()
                        .addOnSuccessListener(documentSnapshot -> {
                            if (documentSnapshot.exists()) {
                                categoryName = documentSnapshot.getString("name");
                                binding.paySpecialization.setText(categoryName);
                            } else {
                                binding.paySpecialization.setText("Specialist");
                            }
                        });
            } else {
                binding.paySpecialization.setText("Specialist");
            }
            
            binding.tvConsultationFee.setText("Rs. " + String.format(Locale.getDefault(), "%,.0f", consultationFee));
            binding.tvServiceCharge.setText("Rs. " + String.format(Locale.getDefault(), "%,.0f", SERVICE_CHARGE));
            binding.payAmount.setText("Rs. " + String.format(Locale.getDefault(), "%,.0f", totalAmount));

            String date = new SimpleDateFormat("MMMM dd, yyyy | hh:mm a", Locale.getDefault()).format(new Date());
            binding.payDate.setText(date);
        }

        loadCurrentUserInfo();
        setupPatientDetailsToggle();
        updateUI();

        binding.cardPayCard.setOnClickListener(v -> {
            isCardSelected = true;
            updateUI();
        });

        binding.cardPayCash.setOnClickListener(v -> {
            isCardSelected = false;
            updateUI();
        });

        binding.btnConfirmPay.setOnClickListener(v -> {
            if (validateInputs()) {
             
                biometricPrompt.authenticate(promptInfo);
            }
        });
    }

    private void setupBiometric() {
        executor = ContextCompat.getMainExecutor(requireContext());
        biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                // Handle cases where user cancels or error occurs
                if (errorCode != BiometricPrompt.ERROR_USER_CANCELED && errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                    Toast.makeText(getContext(), "Auth Error: " + errString, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
              
                if (isCardSelected) {
                    startPayHerePayment();
                } else {
                    processFinalBooking("Pending");
                }
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                Toast.makeText(getContext(), "Authentication failed!", Toast.LENGTH_SHORT).show();
            }
        });

        BiometricPrompt.PromptInfo.Builder builder = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Identity Verification")
                .setSubtitle("Please verify to confirm your booking")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL);

        promptInfo = builder.build();
    }

    private void loadCurrentUserInfo() {
        if (mAuth.getCurrentUser() != null) {
            db.collection("Users").document(mAuth.getCurrentUser().getUid())
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            User user = documentSnapshot.toObject(User.class);
                            if (user != null) {
                                currentUserPhone = user.getPhone() != null ? user.getPhone() : "";
                                if (!binding.cbBookForSomeone.isChecked()) {
                                    binding.etPatientName.setText(user.getName());
                                    binding.etPatientPhone.setText(currentUserPhone);
                                }
                            }
                        }
                    });
        }
    }

    private void setupPatientDetailsToggle() {
        binding.cbBookForSomeone.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                binding.etPatientName.setText("");
                binding.etPatientPhone.setText("");
                binding.etPatientAge.setText("");
                binding.tilPatientPhone.setVisibility(View.VISIBLE);
                binding.etPatientName.requestFocus();
            } else {
                binding.tilPatientPhone.setVisibility(View.GONE);
                loadCurrentUserInfo();
            }
        });
    }

    private boolean validateInputs() {
        String name = binding.etPatientName.getText().toString().trim();
        String age = binding.etPatientAge.getText().toString().trim();
        String phone = binding.etPatientPhone.getText().toString().trim();

        if (name.isEmpty()) {
            Toast.makeText(getContext(), "Please enter patient name", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (age.isEmpty()) {
            Toast.makeText(getContext(), "Please enter patient age", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (binding.cbBookForSomeone.isChecked() && phone.isEmpty()) {
            Toast.makeText(getContext(), "Please enter patient phone number", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void updateUI() {
        binding.radioCard.setChecked(isCardSelected);
        binding.radioCash.setChecked(!isCardSelected);

        int activeColor = Color.parseColor("#1A73E8");
        int inactiveColor = Color.parseColor("#F2F4F7");

        binding.cardPayCard.setStrokeColor(isCardSelected ? activeColor : inactiveColor);
        binding.cardPayCash.setStrokeColor(!isCardSelected ? activeColor : inactiveColor);

        if (isCardSelected) {
            binding.btnConfirmPay.setText("Continue to Payment");
        } else {
            binding.btnConfirmPay.setText("Complete Booking");
        }
    }

    private void startPayHerePayment() {
        if (product == null) return;

        InitRequest req = new InitRequest();
        req.setMerchantId(MERCHANT_ID);
        req.setMerchantSecret("MjMwNzg1ODQyNTE4MTQ5NTY3ODUyMTEzNjY2OTY5MTY5OTM4NzE2");
        req.setCurrency("LKR");
        req.setAmount(totalAmount);
        req.setOrderId("BOOK-" + System.currentTimeMillis());
        req.setItemsDescription(product.getName());

        String name = binding.etPatientName.getText().toString().trim();
        String phone = binding.cbBookForSomeone.isChecked() ? 
                binding.etPatientPhone.getText().toString().trim() : currentUserPhone;

        req.getCustomer().setFirstName(name);
        req.getCustomer().setLastName("");
        req.getCustomer().setEmail(mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getEmail() : "");
        req.getCustomer().setPhone(phone);
        req.getCustomer().getAddress().setAddress("Clinic Road");
        req.getCustomer().getAddress().setCity("Colombo");
        req.getCustomer().getAddress().setCountry("Sri Lanka");

        req.setNotifyUrl("https://medigo.requestcatcher.com/");

        Intent intent = new Intent(getContext(), PHMainActivity.class);
        intent.putExtra(PHConstants.INTENT_EXTRA_DATA, req);
        PHConfigs.setBaseUrl(PHConfigs.SANDBOX_URL);
        payHereLauncher.launch(intent);
    }

    private final ActivityResultLauncher<Intent> payHereLauncher = registerForActivityResult
            (new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Intent intent = result.getData();
                    if (intent.hasExtra(PHConstants.INTENT_EXTRA_RESULT)) {
                        PHResponse<StatusResponse> response = (PHResponse<StatusResponse>) intent.getSerializableExtra(PHConstants.INTENT_EXTRA_RESULT);
                        if (response != null && response.isSuccess()) {
                            processFinalBooking("Confirmed");
                        } else {
                            Toast.makeText(getContext(), "Payment Failed", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
            });

    private void processFinalBooking(String status) {
        if (mAuth.getCurrentUser() == null || product == null) return;

        final android.content.Context appContext = requireContext().getApplicationContext();
        String docId = product.getDocumentId() != null ? product.getDocumentId() : product.getProductId();
        
        String patientName = binding.etPatientName.getText().toString().trim();
        String patientAge = binding.etPatientAge.getText().toString().trim();
        String finalPhone = binding.cbBookForSomeone.isChecked() ? 
                binding.etPatientPhone.getText().toString().trim() : currentUserPhone;

        int nextNumber = product.getBookedCount() + 1;
        String userId = mAuth.getCurrentUser().getUid();
        String dateString = binding.payDate.getText().toString();

        String bookingTitle = product.getName() + " (Patient: " + patientName + ")";

     
        Booking booking = Booking.builder()
                .title(bookingTitle)
                .date(dateString)
                .status(status)
                .userId(userId)
                .productId(docId)
                .bookingNumber(nextNumber)
                .patientName(patientName)
                .patientPhone(finalPhone)
                .patientAge(patientAge)
                .doctorSpecialization(categoryName)
                .amount(totalAmount)
                .paymentMethod(isCardSelected ? "Card" : "Cash")
                .build();

        db.collection("products").document(docId).update("bookedCount", FieldValue.increment(1));
        db.collection("Bookings").add(booking).addOnSuccessListener(documentReference -> {
            NotificationHelper.showNotification(appContext, "Booking Successful! 🏥",
                    "Patient: " + patientName + " (No: " + nextNumber + ")");
            
            Toast.makeText(appContext, "Booking Successful!", Toast.LENGTH_SHORT).show();
            navigateToMyBookings();
        });
    }

    private void navigateToMyBookings() {
        if (isAdded()) {
            BottomNavigationView bottomNavigationView = getActivity().findViewById(R.id.bottomNavigationView);
            if (bottomNavigationView != null) {
                bottomNavigationView.setSelectedItemId(R.id.bottom_nav_my_bookings);
            }
            getParentFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, new MyBookingFragment())
                    .commit();
        }
    }
}
