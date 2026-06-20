package com.java.medigo.model;

import com.google.firebase.firestore.DocumentId;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {
    @DocumentId
    private String documentId;
    
    private String productId;
    private String name;
    private String description;
    private double price;
    private String categoryId;
    private List<String> imageUrl;
    private int patientCount;
    private boolean status;
    private int reviewCount;
    private int experience;
    private int dailyPatientCount;
    private float rating;
    private int bookedCount;
    

    private double latitude;
    private double longitude;
    private String clinicAddress;

    private List<Attribute> attributes;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static  class Attribute {
        private String name;
        private String type;
        private List<String> values;
    }
}
