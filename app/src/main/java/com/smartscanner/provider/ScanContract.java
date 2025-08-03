package com.smartscanner.provider;

import android.net.Uri;
import android.provider.BaseColumns;

/**
 * Contract class for the Scan Content Provider.
 * Defines the URIs, column names, and MIME types for accessing scan data.
 */
public final class ScanContract {
    // The authority, which is how your code knows which Content Provider to access
    public static final String AUTHORITY = "com.smartscanner.provider";
    
    // The base content URI = "content://" + <authority>
    public static final Uri BASE_CONTENT_URI = Uri.parse("content://" + AUTHORITY);
    
    // Define the possible paths for accessing data in this contract
    public static final String PATH_SCANS = "scans";
    
    // Prevent instantiation
    private ScanContract() {}
    
    /**
     * Inner class that defines the table contents of the scans table
     */
    public static final class ScanEntry implements BaseColumns {
        // Content URI represents the base location for the table
        public static final Uri CONTENT_URI = 
            BASE_CONTENT_URI.buildUpon().appendPath(PATH_SCANS).build();
        
        // Table name
        public static final String TABLE_NAME = "scan_history";
        
        // Column names
        public static final String COLUMN_ID = BaseColumns._ID;
        public static final String COLUMN_TITLE = "title";
        public static final String COLUMN_CONTENT = "content";
        public static final String COLUMN_CATEGORY = "category";
        public static final String COLUMN_FORMAT = "format";
        public static final String COLUMN_TIMESTAMP = "timestamp";
        public static final String COLUMN_IS_FAVORITE = "is_favorite";
        public static final String COLUMN_EXTRA_DATA = "extra_data";
        
        // MIME type for a directory of scans
        public static final String CONTENT_TYPE = 
            "vnd.android.cursor.dir/vnd." + AUTHORITY + "." + PATH_SCANS;
            
        // MIME type for a single scan
        public static final String CONTENT_ITEM_TYPE = 
            "vnd.android.cursor.item/vnd." + AUTHORITY + "." + PATH_SCANS;
        
        // For building URIs on insertion
        public static Uri buildScanUri(long id) {
            return CONTENT_URI.buildUpon()
                .appendPath(String.valueOf(id))
                .build();
        }
        
        // For building search URIs
        public static Uri buildSearchUri(String query) {
            return CONTENT_URI.buildUpon()
                .appendPath("search")
                .appendPath(query)
                .build();
        }
    }
}
