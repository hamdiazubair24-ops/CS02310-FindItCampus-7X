package com.ijma.finditcampus;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.HashSet;
import java.util.Set;

// Hosts the three main app sections and their bottom navigation.
public class HomeActivity extends BaseActivity {
    private BottomNavigationView navigation;
    private int selectedTab = R.id.nav_dashboard;
    private ListenerRegistration newItemListener;
    private final Set<String> knownItemIds = new HashSet<>();
    private boolean firstItemSnapshot = true;
    private final ActivityResultLauncher<String> notificationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    getSharedPreferences("FindItCampus", MODE_PRIVATE).edit()
                            .putBoolean("notifications_enabled", false).apply();
                } else {
                    ItemNotificationHelper.createChannel(this);
                }
            });

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_home);

        // A signed-out user must return to the login screen.
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            openLogin();
            return;
        }

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        navigation = findViewById(R.id.bottomNavigation);

        if (state != null) {
            selectedTab = state.getInt("selected_tab", R.id.nav_dashboard);
        }
        navigation.setSelectedItemId(selectedTab);
        showTab(selectedTab);
        navigation.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });

        // Back from another bottom tab returns to Dashboard first.
        // Back from Dashboard follows Android's normal Activity back behaviour.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (selectedTab != R.id.nav_dashboard) {
                    navigation.setSelectedItemId(R.id.nav_dashboard);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    private void showTab(int tabId) {
        selectedTab = tabId;
        Fragment fragment;
        if (tabId == R.id.nav_my_reports) {
            fragment = new MyReportsFragment();
        } else if (tabId == R.id.nav_profile) {
            fragment = new ProfileFragment();
        } else {
            fragment = new DashboardFragment();
        }

        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    // Android's Toolbar overflow menu displays the three-dot menu automatically.
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.home_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.menu_my_reports) {
            navigation.setSelectedItemId(R.id.nav_my_reports);
            return true;
        }
        if (id == R.id.menu_account) {
            navigation.setSelectedItemId(R.id.nav_profile);
            return true;
        }
        if (id == R.id.menu_feedback) {
            startActivity(new Intent(this, FeedbackActivity.class));
            return true;
        }
        if (id == R.id.menu_refresh) {
            showTab(selectedTab);
            Toast.makeText(this, "Refreshing reports...", Toast.LENGTH_SHORT).show();
            return true;
        }
        if (id == R.id.menu_logout) {
            FirebaseAuth.getInstance().signOut();
            getSharedPreferences("FindItCampus", MODE_PRIVATE).edit().clear().apply();
            openLogin();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // Notifications are shown for new reports while this app screen is active.
    @Override
    protected void onStart() {
        super.onStart();
        requestNotificationPermissionIfNeeded();
        startNewItemNotifications();
    }

    private void requestNotificationPermissionIfNeeded() {
        boolean enabled = getSharedPreferences("FindItCampus", MODE_PRIVATE)
                .getBoolean("notifications_enabled", true);
        if (enabled && Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void startNewItemNotifications() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
        firstItemSnapshot = true;
        knownItemIds.clear();
        newItemListener = FirebaseFirestore.getInstance().collection("items")
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null || snapshot == null) return;
                    // Wait for the server snapshot so cached old reports are not announced as new.
                    if (firstItemSnapshot && snapshot.getMetadata().isFromCache()) return;
                    if (firstItemSnapshot) {
                        for (QueryDocumentSnapshot document : snapshot) {
                            knownItemIds.add(document.getId());
                        }
                        firstItemSnapshot = false;
                        return;
                    }
                    String currentUid = FirebaseAuth.getInstance().getUid();
                    boolean notificationsEnabled = getSharedPreferences("FindItCampus", MODE_PRIVATE)
                            .getBoolean("notifications_enabled", true);
                    for (DocumentChange change : snapshot.getDocumentChanges()) {
                        if (change.getType() != DocumentChange.Type.ADDED) continue;
                        QueryDocumentSnapshot document = change.getDocument();
                        if (!knownItemIds.add(document.getId())) continue;
                        String ownerId = document.getString("ownerId");
                        if (currentUid != null && currentUid.equals(ownerId)) continue;
                        if (!notificationsEnabled) continue;
                        String itemName = document.getString("name");
                        String itemType = document.getString("type");
                        ItemNotificationHelper.showNewItem(this,
                                itemName == null ? "A new campus item" : itemName,
                                itemType == null ? "A new lost-and-found report was added."
                                        : itemType + " item reported on campus.");
                    }
                });
    }

    @Override
    protected void onStop() {
        if (newItemListener != null) {
            newItemListener.remove();
            newItemListener = null;
        }
        super.onStop();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt("selected_tab", selectedTab);
        super.onSaveInstanceState(outState);
    }

    private void openLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
