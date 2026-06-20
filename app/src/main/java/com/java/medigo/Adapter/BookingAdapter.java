package com.java.medigo.Adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import com.java.medigo.R;
import com.java.medigo.fragment.BookingDetailsFragment;
import com.java.medigo.model.Booking;

import java.util.List;

public class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.ViewHolder> {
    private List<Booking> bookingList;

    public BookingAdapter(List<Booking> bookingList) {
        this.bookingList = bookingList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_booking, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Booking booking = bookingList.get(position);
        holder.title.setText(booking.getTitle());
        holder.date.setText(booking.getDate());
        holder.bookingNumber.setText(String.format("%02d", booking.getBookingNumber()));

        if (booking.getPatientName() != null && !booking.getPatientName().isEmpty()) {
            holder.tvPatientName.setText("Patient: " + booking.getPatientName());
            holder.tvPatientName.setVisibility(View.VISIBLE);
        } else {
            holder.tvPatientName.setVisibility(View.GONE);
        }

        if ("Pending".equalsIgnoreCase(booking.getStatus())) {
            holder.status.setText("Payment Pending");
            holder.status.setBackgroundResource(R.drawable.bg_status_pending);
            holder.status.setTextColor(Color.parseColor("#FF9800"));
            
            holder.divider.setVisibility(View.VISIBLE);
            holder.unpaidActionLayout.setVisibility(View.VISIBLE);
        } else {
            holder.status.setText("Confirmed");
            holder.status.setBackgroundResource(R.drawable.bg_status_confirmed);
            holder.status.setTextColor(Color.parseColor("#2E7D32"));
            
            holder.divider.setVisibility(View.GONE);
            holder.unpaidActionLayout.setVisibility(View.GONE);
        }


        holder.itemView.setOnClickListener(v -> {
            if (v.getContext() instanceof AppCompatActivity) {
                AppCompatActivity activity = (AppCompatActivity) v.getContext();
                activity.getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragmentContainer, BookingDetailsFragment.newInstance(booking))
                        .addToBackStack(null)
                        .commit();
            }
        });
    }

    @Override
    public int getItemCount() { return bookingList.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView title, date, status, bookingNumber, tvPatientName;
        View divider, unpaidActionLayout;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.tvBookingTitle);
            date = itemView.findViewById(R.id.tvBookingDate);
            status = itemView.findViewById(R.id.tvStatus);
            bookingNumber = itemView.findViewById(R.id.tvBookingNumber);
            tvPatientName = itemView.findViewById(R.id.tvPatientNameDisplay);
            divider = itemView.findViewById(R.id.divider);
            unpaidActionLayout = itemView.findViewById(R.id.layout_unpaid_action);
        }
    }
}
