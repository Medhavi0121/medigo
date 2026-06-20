package com.java.medigo.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.java.medigo.R;
import com.java.medigo.model.Appointment;
import java.util.List;

public class AppointmentAdapter extends RecyclerView.Adapter<AppointmentAdapter.ViewHolder> {

    private List<Appointment> appointmentList;

    public AppointmentAdapter(List<Appointment> appointmentList) {
        this.appointmentList = appointmentList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_appointment, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Appointment appointment = appointmentList.get(position);
        holder.drName.setText(appointment.getDoctorName());
        holder.dateTime.setText(appointment.getDateTime());
        holder.status.setText(appointment.getStatus());
    }

    @Override
    public int getItemCount() {
        return appointmentList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView drName, dateTime, status;
        Button btnCancel;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            drName = itemView.findViewById(R.id.it_dr_name);
            dateTime = itemView.findViewById(R.id.it_date_time);
            status = itemView.findViewById(R.id.it_status);
            btnCancel = itemView.findViewById(R.id.it_btn_cancel);
        }
    }
}
