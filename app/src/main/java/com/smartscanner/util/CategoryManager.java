package com.smartscanner.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Patterns;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import com.smartscanner.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public class CategoryManager {
    private static final String PREFS_NAME = "CategoryPrefs";
    private static final String KEY_CUSTOM_CATEGORIES = "custom_categories";
    
    // Default categories with their string resource IDs and icons
    public enum DefaultCategory {
        URL(R.string.category_url, R.drawable.ic_web, "http://", "https://", "www."),
        PRODUCT(R.string.category_product, R.drawable.ic_barcode, "product", "barcode", "upc", "ean", "sku"),
        CONTACT(R.string.category_contact, R.drawable.ic_contact, "tel:", "mailto:", "contact", "phone"),
        EMAIL(R.string.category_email, R.drawable.ic_email, "@", "mailto:"),
        WIFI(R.string.category_wifi, R.drawable.ic_wifi, "WIFI:", "WEP", "WPA", "WPA2", "WPA3"),
        LOCATION(R.string.category_location, R.drawable.ic_location, "geo:", "maps.google.com", "goo.gl/maps"),
        EVENT(R.string.category_event, R.drawable.ic_event, "BEGIN:VEVENT", "DTSTART", "DTEND", "LOCATION"),
        ID(R.string.category_id, R.drawable.ic_id_card, "ID:", "LICENSE:", "PASSPORT:"),
        TEXT(R.string.category_text, R.drawable.ic_text_snippet, "TEXT:"),
        OTHER(R.string.category_other, R.drawable.ic_qr_code);
        
        private final int displayNameResId;

        private final int iconResId;
        private final Set<String> keywords;
        private String displayName; // Will be set when context is available

        DefaultCategory(@StringRes int displayNameResId, @DrawableRes int iconResId, String... keywords) {
            this.displayNameResId = displayNameResId;
            this.iconResId = iconResId;
            this.keywords = new HashSet<>(Arrays.asList(keywords));
        }

        /**
         * Initialize the display name using the application context
         * This should be called during app initialization
         */
        public static void initialize(Context context) {
            for (DefaultCategory category : values()) {
                try {
                    category.displayName = context.getString(category.displayNameResId);
                } catch (Exception e) {
                    category.displayName = category.name();
                }
            }
        }

        public String getDisplayName() {
            return displayName != null ? displayName : name();
        }

        public int getIconResId() {
            return iconResId;
        }

        public boolean matches(String input) {
            if (input == null) return false;
            String lowerInput = input.toLowerCase();
            return keywords.stream().anyMatch(keyword -> 
                lowerInput.toLowerCase().contains(keyword.toLowerCase())
            );
        }
    }

    private final SharedPreferences prefs;
    private final Set<String> customCategories;

    public CategoryManager(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.customCategories = prefs.getStringSet(KEY_CUSTOM_CATEGORIES, new HashSet<>());
    }

    /**
     * Detect the most likely category for a given input string
     */
    public String detectCategory(String input) {
        if (input == null || input.trim().isEmpty()) {
            return DefaultCategory.OTHER.name();
        }

        // Check for URL patterns
        if (Patterns.WEB_URL.matcher(input).matches() || input.startsWith("http") || input.contains("www.")) {
            return DefaultCategory.URL.name();
        }

        // Check for email patterns
        if (Patterns.EMAIL_ADDRESS.matcher(input).matches() || input.contains("@")) {
            return DefaultCategory.EMAIL.name();
        }

        // Check against default categories
        for (DefaultCategory category : DefaultCategory.values()) {
            if (category.matches(input)) {
                return category.name();
            }
        }

        return DefaultCategory.OTHER.name();
    }

    /**
     * Get all available category names (default + custom)
     */
    public List<String> getAllCategories() {
        List<String> categories = new ArrayList<>();
        
        // Add default categories
        for (DefaultCategory category : DefaultCategory.values()) {
            categories.add(category.getDisplayName());
        }
        
        // Add custom categories
        categories.addAll(customCategories);
        
        return categories;
    }

    /**
     * Add a new custom category
     */
    public boolean addCustomCategory(String categoryName) {
        if (categoryName == null || categoryName.trim().isEmpty()) {
            return false;
        }
        
        // Don't allow duplicates of default categories
        for (DefaultCategory cat : DefaultCategory.values()) {
            if (cat.getDisplayName().equalsIgnoreCase(categoryName.trim())) {
                return false;
            }
        }
        
        // Add to custom categories
        Set<String> updatedCategories = new HashSet<>(customCategories);
        boolean added = updatedCategories.add(categoryName.trim());
        
        if (added) {
            // Save to SharedPreferences
            prefs.edit()
                .putStringSet(KEY_CUSTOM_CATEGORIES, updatedCategories)
                .apply();
            customCategories.clear();
            customCategories.addAll(updatedCategories);
        }
        
        return added;
    }

    /**
     * Remove a custom category
     */
    public boolean removeCustomCategory(String categoryName) {
        if (categoryName == null || categoryName.trim().isEmpty()) {
            return false;
        }
        
        // Remove from custom categories
        Set<String> updatedCategories = new HashSet<>(customCategories);
        boolean removed = updatedCategories.remove(categoryName.trim());
        
        if (removed) {
            // Save to SharedPreferences
            prefs.edit()
                .putStringSet(KEY_CUSTOM_CATEGORIES, updatedCategories)
                .apply();
            customCategories.clear();
            customCategories.addAll(updatedCategories);
        }
        
        return removed;
    }

    /**
     * Get all custom categories
     */
    public Set<String> getCustomCategories() {
        return new HashSet<>(customCategories);
    }

    /**
     * Get the icon resource ID for a category
     */
    @DrawableRes
    public int getIconForCategory(String categoryName) {
        if (categoryName == null) {
            return DefaultCategory.OTHER.getIconResId();
        }
        
        // Check default categories
        for (DefaultCategory category : DefaultCategory.values()) {
            if (category.getDisplayName().equalsIgnoreCase(categoryName)) {
                return category.getIconResId();
            }
        }
        
        // Default icon for custom categories
        return R.drawable.ic_category;
    }

    /**
     * Get the category name by its display name (case-insensitive)
     */
    /**
     * Get the display name for a category
     */
    public String getDisplayNameForCategory(String categoryName) {
        if (categoryName == null) {
            return DefaultCategory.OTHER.getDisplayName();
        }
        
        // Check default categories
        for (DefaultCategory category : DefaultCategory.values()) {
            if (category.name().equalsIgnoreCase(categoryName) || 
                category.getDisplayName().equalsIgnoreCase(categoryName)) {
                return category.getDisplayName();
            }
        }
        
        // Check custom categories (use as-is)
        for (String customCat : customCategories) {
            if (customCat.equalsIgnoreCase(categoryName)) {
                return customCat;
            }
        }
        
        return DefaultCategory.OTHER.getDisplayName();
    }
    
    /**
     * Get the internal category name by its display name
     */
    public String getCategoryByName(String displayName) {
        if (displayName == null) {
            return DefaultCategory.OTHER.name();
        }
        
        // Check default categories
        for (DefaultCategory category : DefaultCategory.values()) {
            if (category.getDisplayName().equalsIgnoreCase(displayName)) {
                return category.name();
            }
        }
        
        // Check custom categories
        for (String customCat : customCategories) {
            if (customCat.equalsIgnoreCase(displayName)) {
                return customCat;
            }
        }
        
        return DefaultCategory.OTHER.name();
    }
}
