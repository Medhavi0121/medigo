package com.java.medigo.fragment;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.java.medigo.Adapter.BookingAdapter;
import com.java.medigo.R;
import com.java.medigo.Activity.MainActivity;
import com.java.medigo.model.Booking;

import java.util.ArrayList;
import java.util.List;

public class MyAppointmentFragment extends Fragment {

    private RecyclerView recyclerView;
    private BookingAdapter adapter;
    private List<Booking> bookingList;
    private LinearLayout emptyState;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    private MaterialCardView nextCard;
    private TextView tvNextDoctor, tvNextSpec, tvNextDate, tvNextNumber;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_my_appointment, container, false);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        recyclerView = view.findViewById(R.id.rv_appointments);
        emptyState = view.findViewById(R.id.empty_state);
        nextCard = view.findViewById(R.id.card_next_appointment);
        tvNextDoctor = view.findViewById(R.id.tv_next_doctor);
        tvNextSpec = view.findViewById(R.id.tv_next_specialization);
        tvNextDate = view.findViewById(R.id.tv_next_date);
        tvNextNumber = view.findViewById(R.id.tv_next_number);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        bookingList = new ArrayList<>();
        adapter = new BookingAdapter(bookingList);
        recyclerView.setAdapter(adapter);

        if (mAuth.getCurrentUser() != null) {
            fetchActiveAppointments();
        }

        return view;
    }

    private void fetchActiveAppointments() {
        String userId = mAuth.getCurrentUser().getUid();
        db.collection("Bookings")
                .whereEqualTo("userId", userId)
                .whereEqualTo("status", "Confirmed")
                .addSnapshotListener((value, error) -> {
                    if (error != null) return;
                    if (value != null) {
                        bookingList.clear();
                        List<Booking> allAppointments = value.toObjects(Booking.class);
                        if (!allAppointments.isEmpty()) {
                            Booking next = allAppointments.get(0);
                            setupHighlightCard(next);
                            if (allAppointments.size() > 1) {
                                bookingList.addAll(allAppointments.subList(1, allAppointments.size()));
                                viewLabel(true);
                            } else {
                                viewLabel(false);
                            }
                            nextCard.setVisibility(View.VISIBLE);
                            emptyState.setVisibility(View.GONE);
                            recyclerView.setVisibility(View.VISIBLE);
                        } else {
                            nextCard.setVisibility(View.GONE);
                            viewLabel(false);
                            emptyState.setVisibility(View.VISIBLE);
                            recyclerView.setVisibility(View.GONE);
                        }
                        adapter.notifyDataSetChanged();
                    }
                });
    }

    private void setupHighlightCard(Booking booking) {
        tvNextDoctor.setText(booking.getTitle().split("\\(")[0].trim());
        tvNextSpec.setText(booking.getDoctorSpecialization());
        tvNextDate.setText(booking.getDate());
        tvNextNumber.setText("No. " + String.format("%02d", booking.getBookingNumber()));
    }

    private void viewLabel(boolean show) {
        if (getView() != null) {
            View label = getView().findViewById(R.id.tv_list_label);
            if (label != null) label.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }
}
