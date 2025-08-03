package com.smartscanner.utils;

import java.util.regex.Pattern;

/**
 * Utility class for automatically detecting the category of scanned content
 * based on patterns in the scanned text.
 */
public class CategoryUtils {
    
    // URL patterns
    private static final Pattern URL_PATTERN = Pattern.compile(
        "^(https?|ftp)://[^\\s/$.?#].[^\\s]*$", Pattern.CASE_INSENSITIVE);
    
    // Email patterns
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[A-Za-z0-9+_.-]+@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})$");
    
    // Phone patterns
    private static final Pattern PHONE_PATTERN = Pattern.compile(
        "^[+]?[1-9]?[0-9]{7,15}$");
    
    // WiFi patterns (WIFI:T:WPA;S:NetworkName;P:password;;)
    private static final Pattern WIFI_PATTERN = Pattern.compile(
        "^WIFI:T:[^;]*;S:[^;]*;P:[^;]*;.*$", Pattern.CASE_INSENSITIVE);
    
    // Contact patterns ("MECARD" or vCard)
    private static final Pattern CONTACT_PATTERN = Pattern.compile(
        "^(MECARD:|BEGIN:VCARD)", Pattern.CASE_INSENSITIVE);
    
    // Event patterns (calendar events)
    private static final Pattern EVENT_PATTERN = Pattern.compile(
        "^BEGIN:VEVENT", Pattern.CASE_INSENSITIVE);
    
    // Location patterns (geo coordinates)
    private static final Pattern LOCATION_PATTERN = Pattern.compile(
        "^geo:[-+]?([1-8]?\\d(\\.\\d+)?|90(\\.0+)?),\\s*[-+]?(180(\\.0+)?|((1[0-7]\\d)|([1-9]?\\d))(\\.\\d+)?)$",
        Pattern.CASE_INSENSITIVE);
    
    // SMS patterns
    private static final Pattern SMS_PATTERN = Pattern.compile(
        "^(sms|smsto):", Pattern.CASE_INSENSITIVE);
    
    /**
     * Automatically detect the category of scanned content based on its format and content.
     * 
     * @param content The scanned content to analyze
     * @return The detected category as a string
     */
    public static String detectCategory(String content) {
        if (content == null || content.trim().isEmpty()) {
            return "OTHER";
        }
        
        String trimmedContent = content.trim();
        
        // Check for WiFi QR codes
        if (WIFI_PATTERN.matcher(trimmedContent).matches()) {
            return "WIFI";
        }
        
        // Check for contact information
        if (CONTACT_PATTERN.matcher(trimmedContent).find()) {
            return "CONTACT";
        }
        
        // Check for calendar events
        if (EVENT_PATTERN.matcher(trimmedContent).find()) {
            return "EVENT";
        }
        
        // Check for URLs
        if (URL_PATTERN.matcher(trimmedContent).matches() || 
            trimmedContent.toLowerCase().startsWith("http://") ||
            trimmedContent.toLowerCase().startsWith("https://") ||
            trimmedContent.toLowerCase().startsWith("www.")) {
            return "URL";
        }
        
        // Check for email addresses
        if (EMAIL_PATTERN.matcher(trimmedContent).matches()) {
            return "EMAIL";
        }
        
        // Check for SMS
        if (SMS_PATTERN.matcher(trimmedContent).find()) {
            return "SMS";
        }
        
        // Check for location/geo coordinates
        if (LOCATION_PATTERN.matcher(trimmedContent).matches()) {
            return "LOCATION";
        }
        
        // Check for phone numbers (basic check)
        if (PHONE_PATTERN.matcher(trimmedContent.replaceAll("[\\s()-]", "")).matches()) {
            return "PHONE";
        }
        
        // Check for product codes (UPC, EAN, etc.)
        if (isProductCode(trimmedContent)) {
            return "PRODUCT";
        }
        
        // Default to TEXT for everything else
        return "TEXT";
    }
    
    /**
     * Check if the content appears to be a product code (UPC, EAN, etc.)
     * 
     * @param content The content to check
     * @return true if it appears to be a product code
     */
    private static boolean isProductCode(String content) {
        if (content == null || content.trim().isEmpty()) {
            return false;
        }
        
        String digits = content.replaceAll("[^0-9]", "");
        
        // Common product code lengths
        int length = digits.length();
        return length == 8 ||   // EAN-8
               length == 12 ||  // UPC-A
               length == 13 ||  // EAN-13
               length == 14;    // ITF-14
    }
    
    /**
     * Get a human-readable description of the category.
     * 
     * @param category The category code
     * @return Human-readable description
     */
    public static String getCategoryDescription(String category) {
        if (category == null) {
            return "Unknown";
        }
        
        switch (category.toUpperCase()) {
            case "URL":
                return "Website Link";
            case "EMAIL":
                return "Email Address";
            case "PHONE":
                return "Phone Number";
            case "SMS":
                return "Text Message";
            case "WIFI":
                return "WiFi Network";
            case "CONTACT":
                return "Contact Information";
            case "EVENT":
                return "Calendar Event";
            case "LOCATION":
                return "Location/GPS";
            case "PRODUCT":
                return "Product Code";
            case "TEXT":
                return "Plain Text";
            default:
                return "Other";
        }
    }
}
