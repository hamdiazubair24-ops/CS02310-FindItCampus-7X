package com.ijma.finditcampus;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

// Profile tab with account information, live new-report notifications, feedback, and logout.
public class ProfileFragment extends Fragment {
    private Switch notificationSwitch;
    private final ActivityResultLauncher<String> notificationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (!isAdded() || notificationSwitch == null) return;
                if (granted) {
                    saveNotificationPreference(true);
                    ItemNotificationHelper.createChannel(requireContext());
                    Toast.makeText(requireContext(), "Notifications are enabled.", Toast.LENGTH_SHORT).show();
                } else {
                    notificationSwitch.setOnCheckedChangeListener(null);
                    notificationSwitch.setChecked(false);
                    attachNotificationSwitchListener();
                    saveNotificationPreference(false);
                    Toast.makeText(requireContext(), "Notification permission was not allowed.", Toast.LENGTH_LONG).show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent,
                             @Nullable Bundle state) {
        View view = inflater.inflate(R.layout.fragment_profile, parent, false);
        TextView name = view.findViewById(R.id.textProfileName);
        TextView email = view.findViewById(R.id.textProfileEmail);
        notificationSwitch = view.findViewById(R.id.switchNotifications);

        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
            email.setText(FirebaseAuth.getInstance().getCurrentUser().getEmail());
            FirebaseFirestore.getInstance().collection("users").document(uid).get()
                    .addOnSuccessListener(doc -> {
                        if (!isAdded()) return;
                        String savedName = doc.getString("name");
                        if (savedName != null) name.setText(savedName);
                    });
        }

        notificationSwitch.setChecked(requireContext().getSharedPreferences("FindItCampus", 0)
                .getBoolean("notifications_enabled", true));
        attachNotificationSwitchListener();

        view.findViewById(R.id.buttonProfileFeedback).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), FeedbackActivity.class)));
        view.findViewById(R.id.buttonProfileLogout).setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            requireContext().getSharedPreferences("FindItCampus", 0).edit().clear().apply();
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            requireActivity().finish();
        });
        return view;
    }

    private void attachNotificationSwitchListener() {
        notificationSwitch.setOnCheckedChangeListener((button, checked) -> {
            if (!checked) {
                saveNotificationPreference(false);
                Toast.makeText(requireContext(), "New-report notifications are off.", Toast.LENGTH_SHORT).show();
                return;
            }

            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                    requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else {
                saveNotificationPreference(true);
                ItemNotificationHelper.createChannel(requireContext());
                Toast.makeText(requireContext(), "New-report notifications are on while the app is open.",
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void saveNotificationPreference(boolean enabled) {
        requireContext().getSharedPreferences("FindItCampus", 0).edit()
                .putBoolean("notifications_enabled", enabled).apply();
    }

    @Override
    public void onDestroyView() {
        notificationSwitch = null;
        super.onDestroyView();
    }
}
