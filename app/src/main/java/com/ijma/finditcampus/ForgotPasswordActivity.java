package com.ijma.finditcampus;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;


import com.google.firebase.auth.FirebaseAuth;

import java.util.Locale;

public class ForgotPasswordActivity extends BaseActivity {

    private EditText emailInput;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        auth = FirebaseAuth.getInstance();
        emailInput = findViewById(R.id.editResetEmail);
        Button resetButton = findViewById(R.id.buttonChangePassword);

        // If the user is already signed in, prefill their account email.
        if (auth.getCurrentUser() != null
                && auth.getCurrentUser().getEmail() != null) {
            emailInput.setText(auth.getCurrentUser().getEmail());
        }

        resetButton.setOnClickListener(view -> sendResetEmail());
    }

    private void sendResetEmail() {
        String email = emailInput.getText().toString().trim();

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Enter a valid email address");
            emailInput.requestFocus();
            return;
        }

        Button button = findViewById(R.id.buttonChangePassword);
        button.setEnabled(false);
        auth.sendPasswordResetEmail(email.toLowerCase(Locale.ROOT))
                .addOnSuccessListener(unused -> {
                    button.setEnabled(true);
                    new AlertDialog.Builder(this)
                            .setTitle("Check your email")
                            .setMessage("If an account exists for " + email + ", a reset link is on its way.\n\n"
                                    + "Check Spam/Junk as well. The sender is usually noreply@finditcampus-520cf.firebaseapp.com. "
                                    + "University inboxes can delay or quarantine it.")
                            .setPositiveButton("OK", (dialog, which) -> finish())
                            .setCancelable(false)
                            .show();
                })
                .addOnFailureListener(error -> {
                    button.setEnabled(true);
                    new AlertDialog.Builder(this)
                            .setTitle("Email not sent")
                            .setMessage(error.getLocalizedMessage())
                            .setPositiveButton("OK", null)
                            .show();
                });
    }
}
