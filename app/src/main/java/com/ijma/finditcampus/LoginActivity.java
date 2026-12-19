package com.ijma.finditcampus;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;


import com.google.firebase.auth.FirebaseAuth;


public class LoginActivity extends BaseActivity {

    private EditText emailInput;
    private EditText passwordInput;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Reuse the login screen you already have.
        setContentView(R.layout.activity_login);

        auth = FirebaseAuth.getInstance();

        emailInput = findViewById(R.id.editEmail);
        passwordInput = findViewById(R.id.editPassword);

        Button loginButton = findViewById(R.id.buttonLogin);
        Button createAccountButton = findViewById(R.id.buttonCreateAccount);
        TextView forgotPassword = findViewById(R.id.textForgotPassword);

        loginButton.setOnClickListener(view -> login());
        createAccountButton.setOnClickListener(view ->
                startActivity(new Intent(this, SignUpActivity.class)));

        forgotPassword.setOnClickListener(view ->
                startActivity(new Intent(this, ForgotPasswordActivity.class)));
    }

    private void login() {
        String email = emailInput.getText().toString().trim().toLowerCase();
        String password = passwordInput.getText().toString();

        if (!validInput(email, password)) return;

        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    saveLoginSession(email);
                    openHome();
                })
                .addOnFailureListener(error ->
                        Toast.makeText(this, "Login failed: " + error.getMessage(),
                                Toast.LENGTH_LONG).show());
    }

    // Check email and password before sending them to Firebase.
    private boolean validInput(String email, String password) {
        if (email.isEmpty()) {
            emailInput.setError("Enter your email");
            emailInput.requestFocus();
            return false;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Enter a valid email address");
            emailInput.requestFocus();
            return false;
        }

        if (password.isEmpty()) {
            passwordInput.setError("Enter your password");
            passwordInput.requestFocus();
            return false;
        }


        return true;
    }

    private void saveLoginSession(String email) {
        getSharedPreferences("FindItCampus", MODE_PRIVATE)
                .edit()
                .putString("logged_in_email", email)
                .apply();
    }

    private void openHome() {
        startActivity(new Intent(this, HomeActivity.class));
        finish();
    }
}