package com.ijma.finditcampus;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "find_it_campus.db";
    private static final int DATABASE_VERSION = 2;

    private static final String TABLE_USERS = "users";
    private static final String TABLE_ITEMS = "items";
    private static final String TABLE_FEEDBACK = "feedback";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_USERS + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, " +
                "email TEXT UNIQUE NOT NULL, " +
                "password TEXT NOT NULL)");

        db.execSQL("CREATE TABLE " + TABLE_ITEMS + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, " +
                "type TEXT NOT NULL, " +
                "category TEXT, " +
                "location TEXT, " +
                "date TEXT, " +
                "time TEXT, " +
                "description TEXT, " +
                "image_uri TEXT, " +
                "contact TEXT, " +
                "owner_email TEXT, " +
                "status TEXT)");

        db.execSQL("CREATE TABLE " + TABLE_FEEDBACK + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_email TEXT, " +
                "rating INTEGER, " +
                "message TEXT, " +
                "created_at TEXT)");

        addDemoItems(db);
        addDemoFeedback(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // This is a student demo database. Recreate it when its structure changes.
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_FEEDBACK);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ITEMS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }

    // Adds example listings so the home page is not empty on first launch.
    private void addDemoItems(SQLiteDatabase db) {
        addItemToDatabase(db, new Item(
                0, "Black Wallet", "Lost", "Accessories",
                "Library", "2026-12-10", "10:30",
                "Small black wallet. Please contact the owner if you found it.",
                "android.resource://com.ijma.finditcampus/drawable/item_wallet",
                "student@example.com", "student@example.com", "Open"));

        addItemToDatabase(db, new Item(
                0, "Silver Laptop", "Found", "Electronics",
                "Computer Lab", "2026-12-09", "14:15",
                "Laptop found on a desk. It has been reported to the campus office.",
                "android.resource://com.ijma.finditcampus/drawable/item_laptop",
                "campus@example.com", "campus@example.com", "Open"));

        addItemToDatabase(db, new Item(
                0, "Water Bottle", "Lost", "Personal Items",
                "Cafeteria", "2026-12-08", "12:00",
                "Reusable bottle left near a cafeteria table.",
                "android.resource://com.ijma.finditcampus/drawable/item_bottle",
                "student@example.com", "student@example.com", "Open"));

        addItemToDatabase(db, new Item(
                0, "Smartphone", "Found", "Electronics",
                "Main Building", "2026-12-07", "11:45",
                "Phone found near the entrance. Contact the finder to identify it.",
                "android.resource://com.ijma.finditcampus/drawable/item_phone",
                "campus@example.com", "campus@example.com", "Open"));

        addItemToDatabase(db, new Item(
                0, "Class Notebook", "Lost", "Study Materials",
                "Lecture Hall 2", "2026-12-06", "09:20",
                "Spiral notebook with course notes.",
                "android.resource://com.ijma.finditcampus/drawable/item_notebook",
                "student@example.com", "student@example.com", "Open"));

        addItemToDatabase(db, new Item(
                0, "Wrist Watch", "Found", "Accessories",
                "Sports Center", "2026-12-05", "16:00",
                "Watch found near the sports center entrance.",
                "android.resource://com.ijma.finditcampus/drawable/item_watch",
                "campus@example.com", "campus@example.com", "Open"));

        addItemToDatabase(db, new Item(
                0, "Headphones", "Lost", "Electronics",
                "Student Lounge", "2026-12-04", "13:10",
                "Black over-ear headphones left in the lounge.",
                "android.resource://com.ijma.finditcampus/drawable/item_headphones",
                "student@example.com", "student@example.com", "Open"));

        addItemToDatabase(db, new Item(
                0, "iPhone", "Found", "Electronics",
                "Parking Area", "2026-12-03", "15:25",
                "Phone found near the campus parking area.",
                "android.resource://com.ijma.finditcampus/drawable/item_iphone",
                "campus@example.com", "campus@example.com", "Open"));
    }

    // Inserts one item row. Used for both demo records and user reports.
    private void addItemToDatabase(SQLiteDatabase db, Item item) {
        ContentValues values = itemValues(item);
        db.insert(TABLE_ITEMS, null, values);
    }

    private ContentValues itemValues(Item item) {
        ContentValues values = new ContentValues();
        values.put("name", item.getName());
        values.put("type", item.getType());
        values.put("category", item.getCategory());
        values.put("location", item.getLocation());
        values.put("date", item.getDate());
        values.put("time", item.getTime());
        values.put("description", item.getDescription());
        values.put("image_uri", item.getImageUri());
        values.put("contact", item.getContact());
        values.put("owner_email", item.getOwnerEmail());
        values.put("status", item.getStatus());
        return values;
    }

    private void addDemoFeedback(SQLiteDatabase db) {
        addFeedbackToDatabase(db, "student@example.com", 5,
                "The app made it easy to report my missing item.", "2026-12-10");
        addFeedbackToDatabase(db, "campus@example.com", 4,
                "A helpful way to share found items around campus.", "2026-12-11");
    }

    public boolean registerUser(String name, String email, String password) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("email", email.trim().toLowerCase());
        values.put("password", password);
        return db.insert(TABLE_USERS, null, values) != -1;
    }

    public boolean loginUser(String email, String password) {
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT id FROM " + TABLE_USERS + " WHERE email = ? AND password = ?",
                new String[]{email.trim().toLowerCase(), password});
        boolean found = cursor.moveToFirst();
        cursor.close();
        return found;
    }

    public boolean emailExists(String email) {
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT id FROM " + TABLE_USERS + " WHERE email = ?",
                new String[]{email.trim().toLowerCase()});
        boolean exists = cursor.moveToFirst();
        cursor.close();
        return exists;
    }

    public String getUserName(String email) {
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT name FROM " + TABLE_USERS + " WHERE email = ?",
                new String[]{email.trim().toLowerCase()});
        String name = null;
        if (cursor.moveToFirst()) {
            name = cursor.getString(0);
        }
        cursor.close();
        return name;
    }

    // Demo password reset: updates the password for an existing email.
    public boolean updatePassword(String email, String newPassword) {
        ContentValues values = new ContentValues();
        values.put("password", newPassword);
        int rows = getWritableDatabase().update(
                TABLE_USERS, values, "email = ?",
                new String[]{email.trim().toLowerCase()});
        return rows > 0;
    }

    public boolean addItem(Item item) {
        return getWritableDatabase().insert(TABLE_ITEMS, null, itemValues(item)) != -1;
    }

    public boolean updateItem(Item item) {
        return getWritableDatabase().update(
                TABLE_ITEMS, itemValues(item), "id = ?",
                new String[]{String.valueOf(item.getId())}) > 0;
    }

    public boolean deleteItem(int itemId) {
        return getWritableDatabase().delete(
                TABLE_ITEMS, "id = ?",
                new String[]{String.valueOf(itemId)}) > 0;
    }

    public boolean markItemResolved(int itemId) {
        ContentValues values = new ContentValues();
        values.put("status", "Resolved");
        return getWritableDatabase().update(
                TABLE_ITEMS, values, "id = ?",
                new String[]{String.valueOf(itemId)}) > 0;
    }

    public ArrayList<Item> getAllItems() {
        return getItems("SELECT * FROM " + TABLE_ITEMS + " ORDER BY id DESC", null);
    }

    public ArrayList<Item> getItemsByOwner(String email) {
        return getItems("SELECT * FROM " + TABLE_ITEMS +
                        " WHERE owner_email = ? ORDER BY id DESC",
                new String[]{email.trim().toLowerCase()});
    }

    public Item getItemById(int itemId) {
        ArrayList<Item> found = getItems(
                "SELECT * FROM " + TABLE_ITEMS + " WHERE id = ?",
                new String[]{String.valueOf(itemId)});
        return found.isEmpty() ? null : found.get(0);
    }

    private ArrayList<Item> getItems(String query, String[] args) {
        ArrayList<Item> items = new ArrayList<>();
        Cursor cursor = getReadableDatabase().rawQuery(query, args);

        while (cursor.moveToNext()) {
            items.add(new Item(
                    cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                    cursor.getString(cursor.getColumnIndexOrThrow("name")),
                    cursor.getString(cursor.getColumnIndexOrThrow("type")),
                    cursor.getString(cursor.getColumnIndexOrThrow("category")),
                    cursor.getString(cursor.getColumnIndexOrThrow("location")),
                    cursor.getString(cursor.getColumnIndexOrThrow("date")),
                    cursor.getString(cursor.getColumnIndexOrThrow("time")),
                    cursor.getString(cursor.getColumnIndexOrThrow("description")),
                    cursor.getString(cursor.getColumnIndexOrThrow("image_uri")),
                    cursor.getString(cursor.getColumnIndexOrThrow("contact")),
                    cursor.getString(cursor.getColumnIndexOrThrow("owner_email")),
                    cursor.getString(cursor.getColumnIndexOrThrow("status"))
            ));
        }

        cursor.close();
        return items;
    }

    public boolean addFeedback(String email, int rating, String message, String date) {
        return addFeedbackToDatabase(getWritableDatabase(), email, rating, message, date);
    }

    private boolean addFeedbackToDatabase(SQLiteDatabase db, String email,
                                          int rating, String message, String date) {
        ContentValues values = new ContentValues();
        values.put("user_email", email);
        values.put("rating", rating);
        values.put("message", message);
        values.put("created_at", date);
        return db.insert(TABLE_FEEDBACK, null, values) != -1;
    }

    public ArrayList<String> getAllFeedback() {
        ArrayList<String> feedbackList = new ArrayList<>();
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT user_email, rating, message, created_at FROM " +
                        TABLE_FEEDBACK + " ORDER BY id DESC", null);

        while (cursor.moveToNext()) {
            String feedback = cursor.getString(0) + "  ★" + cursor.getInt(1) +
                    "\n\"" + cursor.getString(2) + "\"\n" + cursor.getString(3);
            feedbackList.add(feedback);
        }

        cursor.close();
        return feedbackList;
    }
}