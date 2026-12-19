package com.ijma.finditcampus;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

// Handles item report reads and writes in Firestore.
public class FirebaseRepository {
    private final FirebaseFirestore firestore;
    private final FirebaseAuth auth;
    private ListenerRegistration itemListener;

    public FirebaseRepository() {
        firestore = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
    }

    public interface SaveCallback {
        void onComplete(boolean success, String message);
    }

    public interface ItemsCallback {
        void onItemsLoaded(List<Item> items);
        void onError(String message);
    }

    // Add a new report. The signed-in user's ID is stored as its owner.
    public void addItem(Item item, SaveCallback callback) {
        if (auth.getCurrentUser() == null) {
            callback.onComplete(false, "Please log in again.");
            return;
        }

        item.setOwnerId(auth.getCurrentUser().getUid());
        item.setOwnerEmail(auth.getCurrentUser().getEmail());

        try {
            firestore.collection("items")
                    .add(item.toMap())
                    .addOnSuccessListener(document -> {
                        item.setFirestoreId(document.getId());
                        callback.onComplete(true, "Report added.");
                    })
                    .addOnFailureListener(error ->
                            callback.onComplete(false, error.getMessage()));
        } catch (Exception error) {
            callback.onComplete(false, error.getMessage());
        }
    }

    // Update a report. Firestore rules allow only its owner to change it.
    public void updateItem(Item item, SaveCallback callback) {
        if (item.getFirestoreId() == null || item.getFirestoreId().isEmpty()) {
            callback.onComplete(false, "This report has no ID.");
            return;
        }

        try {
            firestore.collection("items")
                    .document(item.getFirestoreId())
                    .update(item.toMap())
                    .addOnSuccessListener(result ->
                            callback.onComplete(true, "Report updated."))
                    .addOnFailureListener(error ->
                            callback.onComplete(false, error.getMessage()));
        } catch (Exception error) {
            callback.onComplete(false, error.getMessage());
        }
    }

    // Save compressed Base64 photos as separate Firestore documents.
    // Each photo is kept below Firestore's 1 MiB document limit.
    public void saveItemPhotos(String itemId, List<String> encodedPhotos, SaveCallback callback) {
        if (auth.getCurrentUser() == null) {
            callback.onComplete(false, "Please log in again.");
            return;
        }
        String uid = auth.getCurrentUser().getUid();
        firestore.collection("itemPhotos").whereEqualTo("reportId", itemId).get()
                .addOnSuccessListener(existing -> {
                    com.google.firebase.firestore.WriteBatch batch = firestore.batch();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : existing.getDocuments()) {
                        batch.delete(doc.getReference());
                    }
                    for (int i = 0; i < encodedPhotos.size(); i++) {
                        Map<String, Object> photo = new HashMap<>();
                        photo.put("reportId", itemId);
                        photo.put("ownerId", uid);
                        photo.put("position", i);
                        photo.put("mimeType", "image/jpeg");
                        photo.put("imageBase64", encodedPhotos.get(i));
                        photo.put("createdAt", System.currentTimeMillis());
                        batch.set(firestore.collection("itemPhotos").document(), photo);
                    }
                    batch.commit().addOnSuccessListener(done ->
                            callback.onComplete(true, "Report photos saved and shared."))
                            .addOnFailureListener(error -> callback.onComplete(false, error.getMessage()));
                }).addOnFailureListener(error -> callback.onComplete(false, error.getMessage()));
    }

    public interface PhotosCallback {
        void onPhotosLoaded(List<String> encodedPhotos);
        void onError(String message);
    }

    public void getItemPhotos(String itemId, PhotosCallback callback) {
        firestore.collection("itemPhotos").whereEqualTo("reportId", itemId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    java.util.TreeMap<Long, String> ordered = new java.util.TreeMap<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshot.getDocuments()) {
                        String encoded = doc.getString("imageBase64");
                        Long position = doc.getLong("position");
                        if (encoded != null && !encoded.isEmpty())
                            ordered.put(position == null ? (long) ordered.size() : position, encoded);
                    }
                    callback.onPhotosLoaded(new ArrayList<>(ordered.values()));
                }).addOnFailureListener(error -> callback.onError(error.getMessage()));
    }

    // Delete photo documents first, then delete the report itself.
    public void deleteItem(String itemId, SaveCallback callback) {
        if (auth.getCurrentUser() == null) {
            callback.onComplete(false, "Please log in again.");
            return;
        }
        firestore.collection("itemPhotos").whereEqualTo("reportId", itemId).get()
                .addOnSuccessListener(snapshot -> {
                    com.google.firebase.firestore.WriteBatch batch = firestore.batch();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshot.getDocuments()) {
                        batch.delete(doc.getReference());
                    }
                    batch.commit().addOnSuccessListener(done ->
                            firestore.collection("items").document(itemId).delete()
                                    .addOnSuccessListener(result -> callback.onComplete(true, "Your report and its photos have been deleted."))
                                    .addOnFailureListener(error -> callback.onComplete(false, error.getMessage())))
                            .addOnFailureListener(error -> callback.onComplete(false, error.getMessage()));
                }).addOnFailureListener(error -> callback.onComplete(false, error.getMessage()));
    }

    // Mark the report as resolved after the item is returned.
    public void markResolved(String itemId, SaveCallback callback) {
        try {
            firestore.collection("items")
                    .document(itemId)
                    .update("status", "Resolved")
                    .addOnSuccessListener(result ->
                            callback.onComplete(true, "Report marked as resolved."))
                    .addOnFailureListener(error ->
                            callback.onComplete(false, error.getMessage()));
        } catch (Exception error) {
            callback.onComplete(false, error.getMessage());
        }
    }

    // Listen for live changes so the list updates when reports change.
    public void listenForAllItems(ItemsCallback callback) {
        removeItemListener();
        try {
            itemListener = firestore.collection("items")
                    .addSnapshotListener((snapshot, error) -> {
                        if (error != null) {
                            callback.onError(error.getMessage());
                            return;
                        }

                        List<Item> items = new ArrayList<>();
                        if (snapshot != null) {
                            for (QueryDocumentSnapshot document : snapshot) {
                                Item item = Item.fromDocument(document);
                                if (item != null) items.add(item);
                            }
                        }
                        callback.onItemsLoaded(items);
                    });
        } catch (Exception error) {
            callback.onError(error.getMessage());
        }
    }

    // Listen only to reports created by the currently signed-in user.
    public void listenForMyItems(ItemsCallback callback) {
        if (auth.getCurrentUser() == null) {
            callback.onError("Please log in again.");
            return;
        }

        removeItemListener();
        String userId = auth.getCurrentUser().getUid();

        try {
            itemListener = firestore.collection("items")
                    .whereEqualTo("ownerId", userId)
                    .addSnapshotListener((snapshot, error) -> {
                        if (error != null) {
                            callback.onError(error.getMessage());
                            return;
                        }

                        List<Item> items = new ArrayList<>();
                        if (snapshot != null) {
                            for (QueryDocumentSnapshot document : snapshot) {
                                Item item = Item.fromDocument(document);
                                if (item != null) items.add(item);
                            }
                        }
                        callback.onItemsLoaded(items);
                    });
        } catch (Exception error) {
            callback.onError(error.getMessage());
        }
    }

    // Stop the live listener when its screen is closed.
    public void removeItemListener() {
        if (itemListener != null) {
            itemListener.remove();
            itemListener = null;
        }
    }

    // Read one report by its Firestore document ID.
    public void getItem(String itemId, ItemsCallback callback) {
        try {
            DocumentReference document = firestore.collection("items").document(itemId);
            document.get()
                    .addOnSuccessListener(snapshot -> {
                        List<Item> result = new ArrayList<>();
                        if (snapshot.exists()) {
                            Item item = Item.fromDocument(snapshot);
                            if (item != null) result.add(item);
                        }
                        callback.onItemsLoaded(result);
                    })
                    .addOnFailureListener(error ->
                            callback.onError(error.getMessage()));
        } catch (Exception error) {
            callback.onError(error.getMessage());
        }
    }
}
