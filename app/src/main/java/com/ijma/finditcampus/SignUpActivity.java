package com.ijma.finditcampus;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.EditText;
import android.widget.Toast;


import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

// Creates a new campus account and saves the user's name in Firestore.
public class SignUpActivity extends BaseActivity {
    private EditText nameInput, emailInput, passwordInput, confirmInput;
    private FirebaseAuth auth;
    private FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        nameInput = findViewById(R.id.editSignUpName);
        emailInput = findViewById(R.id.editSignUpEmail);
        passwordInput = findViewById(R.id.editSignUpPassword);
        confirmInput = findViewById(R.id.editConfirmPassword);

        findViewById(R.id.buttonSignUp).setOnClickListener(view -> createAccount());
        findViewById(R.id.buttonBackToLogin).setOnClickListener(view -> finish());
    }

    private void createAccount() {
        String name = nameInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim().toLowerCase();
        String password = passwordInput.getText().toString();
        String confirm = confirmInput.getText().toString();

        if (name.isEmpty()) {
            nameInput.setError("Enter your name");
            nameInput.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Enter a valid email address");
            emailInput.requestFocus();
            return;
        }
        if (password.length() < 6) {
            passwordInput.setError("Use at least 6 characters");
            passwordInput.requestFocus();
            return;
        }
        if (!password.equals(confirm)) {
            confirmInput.setError("Passwords do not match");
            confirmInput.requestFocus();
            return;
        }

        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    if (auth.getCurrentUser() == null) {
                        Toast.makeText(this, "Account created. Please log in.", Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    }

                    String userId = auth.getCurrentUser().getUid();
                    Map<String, Object> profile = new HashMap<>();
                    profile.put("name", name);
                    profile.put("email", email);

                    firestore.collection("users").document(userId).set(profile)
                            .addOnSuccessListener(unused -> {
                                getSharedPreferences("FindItCampus", MODE_PRIVATE).edit()
                                        .putString("logged_in_email", email).apply();
                                Toast.makeText(this, "Account created successfully.", Toast.LENGTH_SHORT).show();
                                startActivity(new Intent(this, HomeActivity.class));
                                finish();
                            })
                            .addOnFailureListener(error -> Toast.makeText(this,
                                    "Account created, but profile could not be saved: " + error.getMessage(),
                                    Toast.LENGTH_LONG).show());
                })
                .addOnFailureListener(error -> Toast.makeText(this,
                        "Could not create account: " + error.getMessage(), Toast.LENGTH_LONG).show());
    }
}
