package com.java.medigo.fragment;

import android.app.Activity;
import android.content.Intent;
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
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.java.medigo.R;
import com.java.medigo.databinding.FragmentCardPaymentBinding;
import com.java.medigo.model.Booking;
import com.java.medigo.model.Product;
import com.java.medigo.utils.NotificationHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import lk.payhere.androidsdk.PHConstants;
import lk.payhere.androidsdk.PHMainActivity;
import lk.payhere.androidsdk.PHResponse;
import lk.payhere.androidsdk.model.InitRequest;
import lk.payhere.androidsdk.model.StatusResponse;

public class CardPaymentFragment extends Fragment {

    private FragmentCardPaymentBinding binding;
    private Product product;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String patientName, patientPhone, patientAge, doctorSpecialization;

    public static CardPaymentFragment newInstance(Product product) {
        CardPaymentFragment fragment = new CardPaymentFragment();
        fragment.product = product;
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            patientName = getArguments().getString("patientName");
            patientPhone = getArguments().getString("patientPhone");
            patientAge = getArguments().getString("patientAge");
            doctorSpecialization = getArguments().getString("doctorSpecialization");
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentCardPaymentBinding.inflate(inflater, container, false);
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (product != null) {
            String priceText = String.format(Locale.getDefault(), "Rs. %,.2f", product.getPrice());
            binding.tvSummaryAmount.setText(priceText);
            binding.btnPayNow.setText("Pay " + priceText);
        }

        if (patientName != null) {
            binding.tvSummaryPatient.setText(patientName);
        }

        binding.btnBackPayment.setOnClickListener(v -> {
            if (getParentFragmentManager().getBackStackEntryCount() > 0) {
                getParentFragmentManager().popBackStack();
            }
        });

        binding.btnPayNow.setOnClickListener(v -> startPayHerePayment());
    }

    private void startPayHerePayment() {
        if (product == null) return;

        InitRequest req = new InitRequest();
        req.setMerchantId("1224929");
        req.setMerchantSecret("MjMwNzg1ODQyNTE4MTQ5NTY3ODUyMTEzNjY2OTY5MTY5OTM4NzE2");
        req.setCurrency("LKR");
        req.setAmount(product.getPrice());
        req.setOrderId("BOOK-" + System.currentTimeMillis());
        req.setItemsDescription(product.getName());

        req.getCustomer().setFirstName(patientName != null ? patientName : "Guest");
        req.getCustomer().setLastName("");
        req.getCustomer().setEmail(mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getEmail() : "");
        req.getCustomer().setPhone(patientPhone != null ? patientPhone : "");
        req.getCustomer().getAddress().setAddress("Clinic Road");
        req.getCustomer().getAddress().setCity("Colombo");
        req.getCustomer().getAddress().setCountry("Sri Lanka");

        req.setNotifyUrl("https://medigo.requestcatcher.com/");

        Intent intent = new Intent(getContext(), PHMainActivity.class);
        intent.putExtra(PHConstants.INTENT_EXTRA_DATA, req);
        payHereLauncher.launch(intent);
    }

    private final ActivityResultLauncher<Intent> payHereLauncher = registerForActivityResult
            (new ActivityResultContracts.StartActivityForResult(), result -> {

                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Intent intent = result.getData();
                    if (intent.hasExtra(PHConstants.INTENT_EXTRA_RESULT)) {
                        PHResponse<StatusResponse> response =
                                (PHResponse<StatusResponse>) intent.getSerializableExtra(PHConstants.INTENT_EXTRA_RESULT);

                        if (response != null && response.isSuccess()) {
                            StatusResponse statusResponse = response.getData();
                            Log.i("PAYHERE", "Payment Successful! Payment No: " + statusResponse.getPaymentNo());
                            processBooking();
                        } else {
                            if (response != null && response.getData() != null) {
                                Log.e("PAYHERE", response.getData().getMessage());
                            }
                        }
                    }
                } else if (result.getResultCode() == Activity.RESULT_CANCELED) {
                    Log.e("PAYHERE", "Payment Cancelled!");
                }
            });

    private void processBooking() {
        if (mAuth.getCurrentUser() == null || product == null) return;

        final android.content.Context appContext = requireContext().getApplicationContext();
        String docId = product.getDocumentId() != null ? product.getDocumentId() : product.getProductId();

        int nextNumber = product.getBookedCount() + 1;
        String userId = mAuth.getCurrentUser().getUid();
        String date = new SimpleDateFormat("MMM dd, yyyy | hh:mm a", Locale.getDefault()).format(new Date());

        String bookingTitle = product.getName() + " (Patient: " + (patientName != null ? patientName : "Self") + ")";
        String spec = doctorSpecialization != null ? doctorSpecialization : (product.getCategoryId() != null ? product.getCategoryId() : "Specialist");

        Booking booking = Booking.builder()
                .title(bookingTitle)
                .date(date)
                .status("Confirmed")
                .userId(userId)
                .productId(docId)
                .bookingNumber(nextNumber)
                .patientName(patientName)
                .patientPhone(patientPhone)
                .patientAge(patientAge)
                .doctorSpecialization(spec)
                .amount(product.getPrice())
                .paymentMethod("Card")
                .build();

        db.collection("products")
                .document(docId)
                .update("bookedCount", FieldValue.increment(1))
                .addOnSuccessListener(aVoid -> {
                    db.collection("Bookings")
                            .add(booking)
                            .addOnSuccessListener(documentReference -> {
                                NotificationHelper.showNotification(appContext, "Payment Successful! 💳",
                                        "Patient: " + (patientName != null ? patientName : "You") + " (No: " + nextNumber + ")");

                                Toast.makeText(appContext, "Payment Successful!", Toast.LENGTH_LONG).show();

                                getParentFragmentManager().beginTransaction()
                                        .replace(R.id.fragmentContainer, new MyBookingFragment())
                                        .addToBackStack(null)
                                        .commit();
                            });
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(appContext, "Error saving booking", Toast.LENGTH_SHORT).show();
                });
    }
}
