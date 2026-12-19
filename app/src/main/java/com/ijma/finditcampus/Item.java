package com.ijma.finditcampus;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.HashMap;
import java.util.Map;

// One item report. Numeric id keeps the existing SQLite screens compatible;
// firestoreId identifies the same record when it is stored in Firestore.
public class Item {
    private int id;
    private String firestoreId;
    private String name;
    private String type;
    private String category;
    private String location;
    private String date;
    private String time;
    private String description;
    private String imageUri;
    private String contact;
    private String ownerEmail;
    private String ownerId;
    private String status;

    // Empty constructor is required by Firestore.
    public Item() { }

    // Existing constructor used by the SQLite demo code.
    public Item(int id, String name, String type, String category,
                String location, String date, String time, String description,
                String imageUri, String contact, String ownerEmail, String status) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.category = category;
        this.location = location;
        this.date = date;
        this.time = time;
        this.description = description;
        this.imageUri = imageUri;
        this.contact = contact;
        this.ownerEmail = ownerEmail;
        this.status = status;
    }

    // Constructor for a report created for Firebase.
    public Item(String name, String type, String category, String location,
                String date, String time, String description, String imageUri,
                String contact, String ownerEmail, String ownerId, String status) {
        this(0, name, type, category, location, date, time, description,
                imageUri, contact, ownerEmail, status);
        this.ownerId = ownerId;
    }

    // Convert this object to fields Firestore can store.
    public Map<String, Object> toMap() {
        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("type", type);
        data.put("category", category);
        data.put("location", location);
        data.put("date", date);
        data.put("time", time);
        data.put("description", description);
        data.put("imageUri", imageUri);
        data.put("contact", contact);
        data.put("ownerEmail", ownerEmail);
        data.put("ownerId", ownerId);
        data.put("status", status);
        return data;
    }

    public static Item fromDocument(DocumentSnapshot document) {
        Item item = document.toObject(Item.class);
        if (item != null) item.setFirestoreId(document.getId());
        return item;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getFirestoreId() { return firestoreId; }
    public void setFirestoreId(String firestoreId) { this.firestoreId = firestoreId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getImageUri() { return imageUri; }
    public void setImageUri(String imageUri) { this.imageUri = imageUri; }
    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }
    public String getOwnerEmail() { return ownerEmail; }
    public void setOwnerEmail(String ownerEmail) { this.ownerEmail = ownerEmail; }
    public String getOwnerId() { return ownerId; }
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
