package com.java.medigo.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Booking {
    private String title;
    private String date;
    private String status;
    private String userId;
    private String productId;
    private int bookingNumber;
    private String patientName;
    private String patientPhone;
    private String patientAge;
    private String doctorSpecialization;
    private double amount;
    private String paymentMethod;
}
