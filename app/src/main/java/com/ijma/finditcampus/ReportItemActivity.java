package com.ijma.finditcampus;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.widget.LinearLayout;

import androidx.activity.result.PickVisualMediaRequest;

import java.io.File;
import java.io.FileOutputStream;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.widget.Toolbar;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;

import java.util.Calendar;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;

// Form for creating a new report or editing one of the user's Firestore reports.
public class ReportItemActivity extends BaseActivity {
    private EditText nameInput, locationInput, descriptionInput, contactInput, imageUrlInput;
    private LinearLayout photoContainer;
    private Spinner typeSpinner, categorySpinner;
    private Button dateButton, timeButton;
    private TextView noPhotoText;
    private FirebaseRepository repository;
    private String selectedDate = "", selectedTime = "";
    private String editingId;
    private Item itemBeingEdited;
    private final ArrayList<Uri> selectedPhotos = new ArrayList<>();

    private static final int MAX_PHOTOS = 5;
    private boolean photosChanged = false;
    private boolean photosReady = false;
    // An older report's single image value, kept unless it is successfully imported as a photo.
    private String legacyImage = "";

    // The system photo picker lets the user tick several photos. Each visit adds to the list.
    private final ActivityResultLauncher<PickVisualMediaRequest> galleryPicker = registerForActivityResult(
            new ActivityResultContracts.PickMultipleVisualMedia(MAX_PHOTOS), uris -> {
                for (Uri uri : uris) addPhoto(uri);
            });

    private final ActivityResultLauncher<Intent> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String value = result.getData().getStringExtra("captured_photo_uri");
                    if (value != null) addPhoto(Uri.parse(value));
                }
            });

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_report_item);
        repository = new FirebaseRepository();

        Toolbar toolbar = findViewById(R.id.toolbarReport);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Report an item");
        }
        toolbar.setNavigationOnClickListener(v -> finish());
        nameInput = findViewById(R.id.editItemName);
        locationInput = findViewById(R.id.editItemLocation);
        descriptionInput = findViewById(R.id.editItemDescription);
        contactInput = findViewById(R.id.editContact);
        imageUrlInput = findViewById(R.id.editImageUrl);
        typeSpinner = findViewById(R.id.spinnerItemType);
        categorySpinner = findViewById(R.id.spinnerItemCategory);
        dateButton = findViewById(R.id.buttonChooseDate);
        timeButton = findViewById(R.id.buttonChooseTime);
        photoContainer = findViewById(R.id.selectedPhotosContainer);
        noPhotoText = findViewById(R.id.textNoPhoto);

        setSpinner(typeSpinner, new String[]{"Lost", "Found"});
        setSpinner(categorySpinner, new String[]{"Electronics", "Accessories", "Study Materials", "Personal Items", "Other"});
        if (FirebaseAuth.getInstance().getCurrentUser() != null)
            contactInput.setText(FirebaseAuth.getInstance().getCurrentUser().getEmail());

        findViewById(R.id.buttonChoosePhoto).setOnClickListener(v -> {
            if (isFull()) return;
            galleryPicker.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        });
        findViewById(R.id.buttonTakePhoto).setOnClickListener(v -> {
            if (!isFull()) cameraLauncher.launch(new Intent(this, CameraCaptureActivity.class));
        });
        findViewById(R.id.buttonPreviewImageUrl).setOnClickListener(v -> addPhotoFromLink());
        dateButton.setOnClickListener(v -> chooseDate());
        timeButton.setOnClickListener(v -> chooseTime());
        findViewById(R.id.buttonSubmitItem).setOnClickListener(v -> saveItem());

        editingId = getIntent().getStringExtra("edit_firestore_item_id");
        boolean restored = state != null && state.getBoolean("photos_ready");
        if (restored) {
            ArrayList<String> saved = state.getStringArrayList("photos");
            if (saved != null) for (String value : saved) selectedPhotos.add(Uri.parse(value));
            photosChanged = state.getBoolean("photos_changed");
            legacyImage = state.getString("legacy_image", "");
            selectedDate = state.getString("date", "");
            selectedTime = state.getString("time", "");
            if (!selectedDate.isEmpty()) dateButton.setText(selectedDate);
            if (!selectedTime.isEmpty()) timeButton.setText(selectedTime);
        }
        photosReady = restored || editingId == null;
        renderPhotos();
        if (editingId != null) {
            findViewById(R.id.buttonSubmitItem).setEnabled(false);
            loadForEditing(editingId, restored);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        ArrayList<String> values = new ArrayList<>();
        for (Uri uri : selectedPhotos) values.add(uri.toString());
        out.putStringArrayList("photos", values);
        out.putBoolean("photos_ready", photosReady);
        out.putBoolean("photos_changed", photosChanged);
        out.putString("legacy_image", legacyImage);
        out.putString("date", selectedDate);
        out.putString("time", selectedTime);
    }

    private void setSpinner(Spinner spinner, String[] values) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private boolean isFull() {
        if (!photosReady) {
            Toast.makeText(this, "Please wait, saved photos are still loading.", Toast.LENGTH_SHORT).show();
            return true;
        }
        if (selectedPhotos.size() < MAX_PHOTOS) return false;
        Toast.makeText(this, "You can add up to 5 photos. Remove one first.", Toast.LENGTH_LONG).show();
        return true;
    }

    private void addPhoto(Uri uri) {
        if (selectedPhotos.contains(uri) || isFull()) return;
        selectedPhotos.add(uri);
        photosChanged = true;
        renderPhotos();
    }

    // Draws one thumbnail with its own Remove button for every selected photo.
    private void renderPhotos() {
        photoContainer.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        for (Uri uri : selectedPhotos) {
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setPadding(0, (int) (8 * dp), (int) (8 * dp), 0);

            ImageView image = new ImageView(this);
            image.setContentDescription("Selected item photo");
            cell.addView(image, new LinearLayout.LayoutParams((int) (130 * dp), (int) (130 * dp)));
            Glide.with(this).load(uri).centerCrop().into(image);

            Button remove = new Button(this);
            remove.setText("\u2715 Remove");
            remove.setAllCaps(false);
            remove.setOnClickListener(v -> {
                selectedPhotos.remove(uri);
                photosChanged = true;
                renderPhotos();
            });
            cell.addView(remove, new LinearLayout.LayoutParams((int) (130 * dp),
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            photoContainer.addView(cell);
        }
        noPhotoText.setText(selectedPhotos.isEmpty() ? "No photo selected (optional)"
                : selectedPhotos.size() + " of " + MAX_PHOTOS + " photos selected");
    }

    private void addPhotoFromLink() {
        String link = imageUrlInput.getText().toString().trim();
        if (link.isEmpty()) {
            imageUrlInput.setError("Paste an image link first");
            return;
        }
        if (isFull()) return;
        importLink(link);
    }

    // Downloads the picture and adds it like any other photo, so it also works on other phones.
    private void importLink(String link) {
        Button add = findViewById(R.id.buttonPreviewImageUrl);
        Button submit = findViewById(R.id.buttonSubmitItem);
        add.setEnabled(false);
        submit.setEnabled(false);
        add.setText("Loading image\u2026");
        new Thread(() -> {
            Uri downloaded = null;
            String problem = null;
            try {
                downloaded = LinkImageLoader.download(this, link);
            } catch (Exception error) {
                problem = error.getMessage();
            }
            final Uri result = downloaded;
            final String message = problem;
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                add.setEnabled(true);
                submit.setEnabled(true);
                add.setText("Add photo from link");
                if (result == null) {
                    Toast.makeText(this, "Could not get an image from this link. " + (message == null ? "" : message),
                            Toast.LENGTH_LONG).show();
                    return;
                }
                if (link.equals(legacyImage)) legacyImage = "";
                imageUrlInput.setText("");
                addPhoto(result);
            });
        }).start();
    }

    // Copies the photos already saved with this report into the form so they can be removed.
    private void loadSavedPhotos(String id) {
        repository.getItemPhotos(id, new FirebaseRepository.PhotosCallback() {
            @Override public void onPhotosLoaded(List<String> encodedPhotos) {
                try {
                    for (int i = 0; i < encodedPhotos.size(); i++) {
                        File file = new File(getCacheDir(), "saved_" + id + "_" + i + ".jpg");
                        try (FileOutputStream out = new FileOutputStream(file)) {
                            out.write(Base64.decode(encodedPhotos.get(i), Base64.DEFAULT));
                        }
                        selectedPhotos.add(Uri.fromFile(file));
                    }
                } catch (Exception error) {
                    onError(error.getMessage());
                    return;
                }
                photosReady = true;
                findViewById(R.id.buttonSubmitItem).setEnabled(true);
                renderPhotos();
                if (legacyImage.startsWith("http://") || legacyImage.startsWith("https://")) importLink(legacyImage);
            }
            @Override public void onError(String message) {
                // Saving now could erase photos we failed to read, so close the form instead.
                Toast.makeText(ReportItemActivity.this, "Could not load saved photos: " + message,
                        Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void chooseDate() {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, (picker, year, month, day) -> {
            selectedDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, day);
            dateButton.setText(selectedDate);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void chooseTime() {
        Calendar c = Calendar.getInstance();
        new TimePickerDialog(this, (picker, hour, minute) -> {
            selectedTime = String.format(Locale.getDefault(), "%02d:%02d", hour, minute);
            timeButton.setText(selectedTime);
        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
    }

    private void loadForEditing(String id, boolean restored) {
        repository.getItem(id, new FirebaseRepository.ItemsCallback() {
            @Override public void onItemsLoaded(java.util.List<Item> items) {
                if (items.isEmpty()) { Toast.makeText(ReportItemActivity.this, "Report not found.", Toast.LENGTH_SHORT).show(); finish(); return; }
                itemBeingEdited = items.get(0);
                String uid = FirebaseAuth.getInstance().getUid();
                if (uid == null || !uid.equals(itemBeingEdited.getOwnerId())) {
                    Toast.makeText(ReportItemActivity.this, "You can edit only your own report.", Toast.LENGTH_SHORT).show(); finish(); return;
                }
                if (restored) {
                    findViewById(R.id.buttonSubmitItem).setEnabled(true);
                    return;
                }
                nameInput.setText(itemBeingEdited.getName());
                locationInput.setText(itemBeingEdited.getLocation());
                descriptionInput.setText(itemBeingEdited.getDescription());
                contactInput.setText(itemBeingEdited.getContact());
                selectedDate = itemBeingEdited.getDate();
                selectedTime = itemBeingEdited.getTime();
                legacyImage = itemBeingEdited.getImageUri() == null ? "" : itemBeingEdited.getImageUri();
                dateButton.setText(selectedDate);
                timeButton.setText(selectedTime);
                select(typeSpinner, itemBeingEdited.getType());
                select(categorySpinner, itemBeingEdited.getCategory());
                loadSavedPhotos(id);
            }
            @Override public void onError(String message) { Toast.makeText(ReportItemActivity.this, message, Toast.LENGTH_LONG).show(); finish(); }
        });
    }

    private void select(Spinner spinner, String value) {
        for (int i = 0; i < spinner.getCount(); i++)
            if (spinner.getItemAtPosition(i).toString().equalsIgnoreCase(value)) { spinner.setSelection(i); return; }
    }

    private void saveItem() {
        String itemName = nameInput.getText().toString().trim();
        String location = locationInput.getText().toString().trim();
        String description = descriptionInput.getText().toString().trim();
        String contact = contactInput.getText().toString().trim();
        if (!imageUrlInput.getText().toString().trim().isEmpty()) {
            imageUrlInput.setError("Tap \"Add photo from link\" first, or clear this box");
            imageUrlInput.requestFocus();
            return;
        }
        if (itemName.isEmpty() || location.isEmpty() || description.isEmpty()
                || selectedDate.isEmpty() || selectedTime.isEmpty()) {
            Toast.makeText(this, "Enter the item details, location, date, and time.", Toast.LENGTH_LONG).show();
            return;
        }
        if (FirebaseAuth.getInstance().getCurrentUser() == null) { finish(); return; }

        String email = FirebaseAuth.getInstance().getCurrentUser().getEmail();
        if (contact.isEmpty()) contact = email;
        String status = itemBeingEdited == null ? "Open" : itemBeingEdited.getStatus();
        String imageForReport = selectedPhotos.isEmpty() ? legacyImage : "";
        Item item = new Item(itemName, typeSpinner.getSelectedItem().toString(),
                categorySpinner.getSelectedItem().toString(), location, selectedDate,
                selectedTime, description, imageForReport, contact, email,
                FirebaseAuth.getInstance().getUid(), status);
        if (itemBeingEdited != null) item.setFirestoreId(itemBeingEdited.getFirestoreId());

        ArrayList<Uri> photosToCompress = new ArrayList<>(selectedPhotos);
        Button submitButton = findViewById(R.id.buttonSubmitItem);
        submitButton.setEnabled(false);
        if (!photosChanged) {
            // Saved photos are untouched; keep the old image value as it was.
            item.setImageUri(legacyImage);
            saveItemToFirebase(item, null, submitButton);
            return;
        }
        if (photosToCompress.isEmpty()) {
            legacyImage = "";
            item.setImageUri("");
            saveItemToFirebase(item, new ArrayList<>(), submitButton);
            return;
        }
        // Compress photos away from the UI thread so large gallery images do not freeze the form.
        new Thread(() -> {
            List<String> encodedPhotos = new ArrayList<>();
            String compressionError = null;
            try {
                for (Uri uri : photosToCompress) encodedPhotos.add(PhotoCompressor.toBase64(this, uri));
            } catch (Exception error) {
                compressionError = error.getMessage();
            }
            final String finalError = compressionError;
            runOnUiThread(() -> {
                if (finalError != null) {
                    submitButton.setEnabled(true);
                    Toast.makeText(this, "Could not prepare photos: " + finalError, Toast.LENGTH_LONG).show();
                } else {
                    saveItemToFirebase(item, encodedPhotos, submitButton);
                }
            });
        }).start();
    }

    private void saveItemToFirebase(Item item, List<String> encodedPhotos, Button submitButton) {
        FirebaseRepository.SaveCallback callback = (success, message) -> {
            if (!success) {
                submitButton.setEnabled(true);
                Toast.makeText(this, message == null ? "Could not save report." : message, Toast.LENGTH_LONG).show();
                return;
            }
            // Keep the generated document ID so a failed photo upload can be retried as an update.
            itemBeingEdited = item;
            // null means "photos unchanged"; an empty list removes all saved photos.
            if (encodedPhotos == null) {
                Toast.makeText(this, "Report saved successfully.", Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            repository.saveItemPhotos(item.getFirestoreId(), encodedPhotos, (photoOk, photoMessage) -> {
                if (!photoOk) submitButton.setEnabled(true);
                Toast.makeText(this, photoOk ? "Report and shared photos saved."
                        : "Report saved, but photos could not be saved: " + photoMessage, Toast.LENGTH_LONG).show();
                if (photoOk) {
                    ItemAdapter.forgetThumbnail(item.getFirestoreId());
                    finish();
                }
            });
        };
        if (itemBeingEdited == null) repository.addItem(item, callback);
        else repository.updateItem(item, callback);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() == android.R.id.home) return onSupportNavigateUp();
        return super.onOptionsItemSelected(item);
    }
}
