package com.java.medigo.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class User {

    private String uid;

    private String name;

    private String email;

    private String phone;

    private String profilePicUrl;

    private String createdAt;
}