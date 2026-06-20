package com.java.medigo.fragment;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.java.medigo.Activity.MainActivity;
import com.java.medigo.R;
import com.java.medigo.databinding.FragmentBookingDetailsBinding;
import com.java.medigo.model.Booking;

public class BookingDetailsFragment extends Fragment {

    private FragmentBookingDetailsBinding binding;
    private Booking booking;

    public static BookingDetailsFragment newInstance(Booking booking) {
        BookingDetailsFragment fragment = new BookingDetailsFragment();
        fragment.booking = booking;
        return fragment;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentBookingDetailsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).hideBottomNav();
        }

        if (booking != null) {
            displayBookingDetails();
        }

        binding.btnBackDetails.setOnClickListener(v -> {
            if (getParentFragmentManager().getBackStackEntryCount() > 0) {
                getParentFragmentManager().popBackStack();
            }
        });

        binding.btnGetHelp.setOnClickListener(v -> showContactBottomSheet());
    }

    private void displayBookingDetails() {

        String fullTitle = booking.getTitle();
        String doctorName = fullTitle.contains(" (") ? fullTitle.split(" \\(")[0] : fullTitle;
        binding.detailsDoctor.setText(doctorName);
        

        String spec = booking.getDoctorSpecialization();
        binding.detailsSpecialization.setText(spec != null && !spec.isEmpty() ? spec : "Specialist Doctor");


        binding.detailsNo.setText(String.format("%02d", booking.getBookingNumber()));
        

        binding.detailsTime.setText(booking.getDate());
        

        binding.detailsPatientName.setText(booking.getPatientName() != null ? booking.getPatientName() : "Self");
        binding.detailsPatientAge.setText(booking.getPatientAge() != null ? booking.getPatientAge() + " Years" : "N/A");
        binding.detailsPatientPhone.setText(booking.getPatientPhone() != null ? booking.getPatientPhone() : "N/A");


        String status = booking.getStatus();
        binding.detailsStatus.setText(status.toUpperCase());
        
        if ("Confirmed".equalsIgnoreCase(status)) {
            binding.detailsStatus.setBackgroundColor(Color.parseColor("#2E7D32")); // Green
        } else {
            binding.detailsStatus.setBackgroundColor(Color.parseColor("#FF9800")); // Orange
            binding.detailsStatus.setText("PAYMENT PENDING");
        }
    }

    private void showContactBottomSheet() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(requireContext(), R.style.BottomSheetDialogTheme);
        View view = LayoutInflater.from(getContext()).inflate(R.layout.layout_contact_bottom_sheet, null);
        bottomSheetDialog.setContentView(view);

        view.findViewById(R.id.sheet_call).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:+94112345678"));
            startActivity(intent);
            bottomSheetDialog.dismiss();
        });

        view.findViewById(R.id.sheet_email).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SENDTO);
            intent.setData(Uri.parse("mailto:support@stannclinic.lk"));
            intent.putExtra(Intent.EXTRA_SUBJECT, "Booking Help - No: " + booking.getBookingNumber());
            startActivity(intent);
            bottomSheetDialog.dismiss();
        });

        view.findViewById(R.id.btn_close_sheet).setOnClickListener(v -> bottomSheetDialog.dismiss());

        bottomSheetDialog.show();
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
