package com.ijma.finditcampus;

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.widget.LinearLayout;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.google.firebase.auth.FirebaseAuth;

// Shows one Firestore report and lets its owner edit, resolve, or delete it.
public class ItemDetailsActivity extends BaseActivity {
    private FirebaseRepository repository;
    private Item currentItem;
    private String itemId;
    private ImageView photo;
    private TextView name, type, category, location, date, time, description, contact, status, owner;
    private Button editButton, deleteButton, receivedButton, resolveButton;
    private boolean firstResume = true;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_item_details);
        repository = new FirebaseRepository();
        itemId = getIntent().getStringExtra("firestore_item_id");
        Toolbar toolbar = findViewById(R.id.toolbarDetails);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Item details");
        }
        toolbar.setNavigationOnClickListener(v -> finish());
        photo = findViewById(R.id.imageDetail);
        name = findViewById(R.id.textDetailName);
        type = findViewById(R.id.textDetailType);
        category = findViewById(R.id.textDetailCategory);
        location = findViewById(R.id.textDetailLocation);
        date = findViewById(R.id.textDetailDate);
        time = findViewById(R.id.textDetailTime);
        description = findViewById(R.id.textDetailDescription);
        contact = findViewById(R.id.textDetailContact);
        status = findViewById(R.id.textDetailStatus);
        owner = findViewById(R.id.textDetailOwner);
        editButton = findViewById(R.id.buttonEditItem);
        deleteButton = findViewById(R.id.buttonDeleteItem);
        receivedButton = findViewById(R.id.buttonIReceivedItem);
        resolveButton = findViewById(R.id.buttonResolveItem);
        if (itemId == null || itemId.isEmpty()) { finish(); return; }
        loadItem();
    }


    @Override
    protected void onResume() {
        super.onResume();
        // The first load happens in onCreate. Later resumes refresh changed report data.
        if (firstResume) {
            firstResume = false;
        } else if (itemId != null && !itemId.isEmpty()) {
            loadItem();
        }
    }

    private void loadItem() {
        repository.getItem(itemId, new FirebaseRepository.ItemsCallback() {
            @Override public void onItemsLoaded(java.util.List<Item> items) {
                if (items.isEmpty()) {
                    Toast.makeText(ItemDetailsActivity.this, "Report not found.", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                currentItem = items.get(0);
                showItem();
                loadSharedPhotos();
                setupButtons();
            }
            @Override public void onError(String message) {
                Toast.makeText(ItemDetailsActivity.this, "Could not load report: " + message,
                        Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void showItem() {
        name.setText(currentItem.getName());
        type.setText("Type: " + currentItem.getType());
        category.setText("Category: " + currentItem.getCategory());
        location.setText("Location: " + currentItem.getLocation());
        date.setText("Date: " + currentItem.getDate());
        time.setText("Time: " + currentItem.getTime());
        description.setText("Description: " + currentItem.getDescription());
        contact.setText("Contact: " + currentItem.getContact());
        status.setText("Status: " + currentItem.getStatus());
        owner.setText("Reported by: " + currentItem.getOwnerEmail());
        String image = currentItem.getImageUri();
        photo.setImageDrawable(null);
        if (image != null && !image.trim().isEmpty()) {
            if (image.startsWith("http://") || image.startsWith("https://")
                    || image.startsWith("content://") || image.startsWith("file://")
                    || image.startsWith("android.resource://")) {
                photo.setVisibility(ImageView.VISIBLE);
                Glide.with(this).load(Uri.parse(image)).centerCrop()
                        .listener(new RequestListener<Drawable>() {
                            @Override
                            public boolean onLoadFailed(GlideException e, Object model,
                                                        Target<Drawable> target, boolean first) {
                                photo.setImageDrawable(null);
                                photo.setVisibility(ImageView.GONE);
                                return false;
                            }

                            @Override
                            public boolean onResourceReady(Drawable resource, Object model,
                                                           Target<Drawable> target, DataSource source, boolean first) {
                                return false;
                            }
                        }).into(photo);
            } else {
                int imageId = getResources().getIdentifier(image, "drawable", getPackageName());
                if (imageId == 0) {
                    photo.setVisibility(ImageView.GONE);
                } else {
                    photo.setImageResource(imageId);
                    photo.setVisibility(ImageView.VISIBLE);
                }
            }
        } else {
            photo.setVisibility(ImageView.GONE);
        }
        boolean mine = FirebaseAuth.getInstance().getCurrentUser() != null
                && FirebaseAuth.getInstance().getCurrentUser().getUid().equals(currentItem.getOwnerId());
        boolean resolved = "Resolved".equalsIgnoreCase(currentItem.getStatus());
        editButton.setVisibility(mine && !resolved ? Button.VISIBLE : Button.GONE);
        // The owner can delete their post even after it has been resolved.
        deleteButton.setVisibility(mine ? Button.VISIBLE : Button.GONE);
        resolveButton.setVisibility(mine && !resolved ? Button.VISIBLE : Button.GONE);
        receivedButton.setVisibility(!mine && !resolved ? Button.VISIBLE : Button.GONE);
        if ("Found".equalsIgnoreCase(currentItem.getType())) {
            receivedButton.setText("This is my lost item");
        } else {
            receivedButton.setText("I found this item");
        }
    }

    private void loadSharedPhotos() {
        LinearLayout container = findViewById(R.id.detailPhotosContainer);
        container.removeAllViews();
        repository.getItemPhotos(itemId, new FirebaseRepository.PhotosCallback() {
            @Override public void onPhotosLoaded(java.util.List<String> encodedPhotos) {
                for (String encoded : encodedPhotos) {
                    try {
                        byte[] bytes = Base64.decode(encoded, Base64.DEFAULT);
                        android.graphics.Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                        if (bitmap == null) continue;
                        ImageView image = new ImageView(ItemDetailsActivity.this);
                        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                                (int) (getResources().getDisplayMetrics().density * 220),
                                (int) (getResources().getDisplayMetrics().density * 180));
                        params.setMargins(6, 8, 6, 12);
                        image.setLayoutParams(params);
                        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
                        image.setImageBitmap(bitmap);
                        image.setContentDescription("Shared photo of the reported item");
                        container.addView(image);
                    } catch (Exception ignored) { }
                }
            }
            @Override public void onError(String message) {
                Toast.makeText(ItemDetailsActivity.this, "Could not load report photos: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setupButtons() {
        editButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, ReportItemActivity.class);
            intent.putExtra("edit_firestore_item_id", itemId);
            startActivity(intent);
        });
        deleteButton.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Delete this report?")
                .setMessage("This will permanently delete your post and all photos attached to it. You can do this even after marking the item as safely returned or resolved.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> repository.deleteItem(itemId,
                        (ok, message) -> finishWithMessage(ok, message)))
                .show());
        resolveButton.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Item returned or received?")
                .setMessage("Delete the post to remove it and its photos for everyone, or keep it in My reports as Resolved.")
                .setPositiveButton("Delete post", (dialog, which) -> repository.deleteItem(itemId,
                        (ok, message) -> finishWithMessage(ok, message)))
                .setNeutralButton("Keep as resolved", (dialog, which) -> repository.markResolved(itemId,
                        (ok, message) -> {
                            Toast.makeText(this, message == null ? (ok ? "Marked as resolved." : "Could not update report.") : message, Toast.LENGTH_LONG).show();
                            if (ok) loadItem();
                        }))
                .setNegativeButton("Cancel", null)
                .show());
        receivedButton.setOnClickListener(v -> {
            String address = currentItem.getContact();
            if (address == null || address.trim().isEmpty()) {
                Toast.makeText(this, "No contact email was provided.", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent email = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + address));
            String subject = "Found".equalsIgnoreCase(currentItem.getType())
                    ? "I believe this is my lost item: " + currentItem.getName()
                    : "I found your lost item: " + currentItem.getName();
            email.putExtra(Intent.EXTRA_SUBJECT, subject);
            try { startActivity(email); }
            catch (Exception e) { Toast.makeText(this, "No email app is available.", Toast.LENGTH_SHORT).show(); }
        });
    }

    private void finishWithMessage(boolean success, String message) {
        Toast.makeText(this, message == null ? (success ? "Done." : "Action failed.") : message,
                Toast.LENGTH_LONG).show();
        if (success) finish();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) return onSupportNavigateUp();
        return super.onOptionsItemSelected(item);
    }
}
