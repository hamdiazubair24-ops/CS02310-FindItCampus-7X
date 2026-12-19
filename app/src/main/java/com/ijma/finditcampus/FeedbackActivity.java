package com.ijma.finditcampus;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.widget.Toolbar;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Every signed-in user can read all feedback; submitting feedback is optional for reading.
public class FeedbackActivity extends BaseActivity {
    private final ArrayList<String> feedbackRows = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private RatingBar ratingBar;
    private EditText messageInput;
    private DatabaseReference feedbackRef;
    private ValueEventListener feedbackListener;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_feedback);

        Toolbar toolbar = findViewById(R.id.toolbarFeedback);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Feedback");
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        ratingBar = findViewById(R.id.ratingBar);
        messageInput = findViewById(R.id.editFeedbackMessage);
        ListView list = findViewById(R.id.listFeedback);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, feedbackRows);
        list.setAdapter(adapter);

        feedbackRef = FirebaseDatabase.getInstance(
                "https://finditcampus-520cf-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("feedback");
        findViewById(R.id.buttonSubmitFeedback).setOnClickListener(v -> submitFeedback());
    }

    @Override
    protected void onStart() {
        super.onStart();
        // This listener reads the complete feedback list, not just this user's feedback.
        feedbackListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                feedbackRows.clear();
                List<String> newestFirst = new ArrayList<>();
                for (DataSnapshot row : snapshot.getChildren()) {
                    String message = row.child("message").getValue(String.class);
                    String date = row.child("createdAt").getValue(String.class);
                    Object ratingValue = row.child("rating").getValue();
                    int rating = ratingValue instanceof Number
                            ? ((Number) ratingValue).intValue() : 0;
                    String displayName = row.child("displayName").getValue(String.class);
                    if (displayName == null || displayName.trim().isEmpty()) {
                        displayName = "Campus member";
                    }
                    newestFirst.add(displayName + "  ★" + rating
                            + "\n\"" + (message == null ? "" : message) + "\"\n"
                            + (date == null ? "" : date));
                }
                for (int i = newestFirst.size() - 1; i >= 0; i--) {
                    feedbackRows.add(newestFirst.get(i));
                }
                if (feedbackRows.isEmpty()) {
                    feedbackRows.add("No feedback has been submitted yet. You can still view this page without submitting feedback.");
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(DatabaseError error) {
                feedbackRows.clear();
                feedbackRows.add("Feedback could not be loaded: " + error.getMessage());
                adapter.notifyDataSetChanged();
            }
        };
        feedbackRef.addValueEventListener(feedbackListener);
    }

    @Override
    protected void onStop() {
        if (feedbackListener != null && feedbackRef != null) {
            feedbackRef.removeEventListener(feedbackListener);
            feedbackListener = null;
        }
        super.onStop();
    }

    private void submitFeedback() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "Please log in again.", Toast.LENGTH_SHORT).show();
            return;
        }
        String message = messageInput.getText().toString().trim();
        int rating = Math.round(ratingBar.getRating());
        if (message.isEmpty() || rating < 1) {
            Toast.makeText(this, "Choose a rating and write a short comment.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (message.length() > 1000) {
            messageInput.setError("Please keep feedback under 1000 characters.");
            return;
        }

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        String date = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        Map<String, Object> row = new HashMap<>();
        row.put("userId", uid);
        row.put("displayName", "Campus member");
        row.put("rating", rating);
        row.put("message", message);
        row.put("createdAt", date);

        feedbackRef.push().setValue(row)
                .addOnSuccessListener(unused -> {
                    messageInput.setText("");
                    ratingBar.setRating(0);
                    Toast.makeText(this, "Thank you for your feedback.", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(error -> Toast.makeText(this,
                        "Could not save feedback: " + error.getMessage(), Toast.LENGTH_LONG).show());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
