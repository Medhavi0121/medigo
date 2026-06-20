package com.java.medigo.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.java.medigo.databinding.ActivitySignUpBinding;
import com.java.medigo.model.User;

public class SignUpActivity extends AppCompatActivity {

    private ActivitySignUpBinding binding;
    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);


        binding = ActivitySignUpBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());


        firebaseAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();


        binding.btnSignUpCreate.setOnClickListener(v -> {
            registerUser();
        });


        binding.tvBackToLogin.setOnClickListener(v -> {
            finish();
        });
    }

    private void registerUser() {
        String name = binding.etName.getText().toString().trim();
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();
        String confirmPassword = binding.etConfirmPassword.getText().toString().trim();


        if (name.isEmpty()) {
            binding.etName.setError("Please enter your name.");
            binding.etName.requestFocus();
            return;
        }
        if (email.isEmpty()) {
            binding.etEmail.setError("Please enter your email.");
            binding.etEmail.requestFocus();
            return;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.setError("Please enter a valid email address.");
            binding.etEmail.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            binding.etPassword.setError("Please enter your password.");
            binding.etPassword.requestFocus();
            return;
        } else if (password.length() < 6) {
            binding.etPassword.setError("Password must be at least 6 characters.");
            binding.etPassword.requestFocus();
            return;
        }
        if (!password.equals(confirmPassword)) {
            binding.etConfirmPassword.setError("Passwords do not match!");
            binding.etConfirmPassword.requestFocus();
            return;
        }

        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        String userId = firebaseAuth.getCurrentUser().getUid();

                        saveUserToFirestore(userId, name, email);
                    } else {
                        Toast.makeText(SignUpActivity.this, "Authentication Failed: " +
                                task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveUserToFirestore(String userId, String name, String email) {

        User user = User.builder()
                .uid(userId)
                .name(name)
                .email(email)
                .phone("")
                .profilePicUrl("default")
                .createdAt("March 2026")
                .build();


        db.collection("Users").document(userId)
                .set(user)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(SignUpActivity.this, "Account successfully registered!", Toast.LENGTH_SHORT).show();


                    startActivity(new Intent(SignUpActivity.this, MainActivity.class));
                    finishAffinity();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(SignUpActivity.this, "Database Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}