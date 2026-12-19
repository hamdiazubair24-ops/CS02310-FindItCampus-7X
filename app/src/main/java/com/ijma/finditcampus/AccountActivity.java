package com.ijma.finditcampus;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

// Account screen. The switch controls new-report alerts while the app is open.
public class AccountActivity extends BaseActivity {
    private Switch notificationSwitch;
    private final ActivityResultLauncher<String> notificationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    saveNotificationPreference(true);
                    ItemNotificationHelper.createChannel(this);
                    Toast.makeText(this, "Notifications are enabled.", Toast.LENGTH_SHORT).show();
                } else {
                    notificationSwitch.setOnCheckedChangeListener(null);
                    notificationSwitch.setChecked(false);
                    attachNotificationSwitchListener();
                    saveNotificationPreference(false);
                    Toast.makeText(this, "Notification permission was not allowed.", Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_account);
        TextView nameView = findViewById(R.id.textAccountName);
        TextView emailView = findViewById(R.id.textAccountEmail);
        notificationSwitch = findViewById(R.id.switchNotifications);
        Button feedbackButton = findViewById(R.id.buttonOpenFeedback);
        Button logoutButton = findViewById(R.id.buttonAccountLogout);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) { logout(); return; }
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        String email = FirebaseAuth.getInstance().getCurrentUser().getEmail();
        emailView.setText(email == null ? "" : email);
        nameView.setText("Campus user");

        FirebaseFirestore.getInstance().collection("users").document(uid).get()
                .addOnSuccessListener(document -> {
                    String name = document.getString("name");
                    if (name != null && !name.trim().isEmpty()) nameView.setText(name);
                });

        notificationSwitch.setChecked(getSharedPreferences("FindItCampus", MODE_PRIVATE)
                .getBoolean("notifications_enabled", true));
        attachNotificationSwitchListener();

        feedbackButton.setOnClickListener(view ->
                startActivity(new Intent(this, FeedbackActivity.class)));
        logoutButton.setOnClickListener(view -> logout());
    }

    private void attachNotificationSwitchListener() {
        notificationSwitch.setOnCheckedChangeListener((button, checked) -> {
            if (!checked) {
                saveNotificationPreference(false);
                Toast.makeText(this, "New-report notifications are off.", Toast.LENGTH_SHORT).show();
            } else if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else {
                saveNotificationPreference(true);
                ItemNotificationHelper.createChannel(this);
                Toast.makeText(this, "New-report notifications are on while the app is open.",
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void saveNotificationPreference(boolean enabled) {
        getSharedPreferences("FindItCampus", MODE_PRIVATE).edit()
                .putBoolean("notifications_enabled", enabled).apply();
    }

    private void logout() {
        FirebaseAuth.getInstance().signOut();
        getSharedPreferences("FindItCampus", MODE_PRIVATE).edit().clear().apply();
        Toast.makeText(this, "You are logged out.", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
