package com.ijma.finditcampus;

import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

// Small local tests for the Item model. These run on the computer, not a phone.
public class ItemTest {

    @Test
    public void constructorStoresReportDetails() {
        Item item = new Item("Blue Wallet", "Lost", "Personal Items",
                "Library", "2026-12-16", "10:30", "Small blue wallet",
                "", "student@uol.edu.pk", "student@uol.edu.pk", "user123", "Open");

        assertEquals("Blue Wallet", item.getName());
        assertEquals("Lost", item.getType());
        assertEquals("Library", item.getLocation());
        assertEquals("user123", item.getOwnerId());
    }

    @Test
    public void toMapContainsTheMainReportFields() {
        Item item = new Item("Blue Wallet", "Lost", "Personal Items",
                "Library", "2026-12-16", "10:30", "Small blue wallet",
                "", "student@uol.edu.pk", "student@uol.edu.pk", "user123", "Open");

        Map<String, Object> fields = item.toMap();

        assertNotNull(fields);
        assertEquals("Blue Wallet", fields.get("name"));
        assertEquals("Lost", fields.get("type"));
        assertEquals("Personal Items", fields.get("category"));
        assertEquals("Library", fields.get("location"));
        assertEquals("user123", fields.get("ownerId"));
    }
}
