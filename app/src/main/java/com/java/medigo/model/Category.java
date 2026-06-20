package com.java.medigo.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Category {

    private String categoryId;
    private String name;
    private String description;
    private String docCount;
    private String imageUrl;


}
