package com.smartscanner.provider;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.util.Log;

import com.smartscanner.db.ScanHistory;

/**
 * Helper class for interacting with the ScanProvider.
 * Provides convenient methods for common operations.
 */
public class ScanProviderHelper {
    private static final String TAG = "ScanProviderHelper";
    
    private final ContentResolver mContentResolver;
    
    public ScanProviderHelper(Context context) {
        mContentResolver = context.getContentResolver();
    }
    
    /**
     * Query all scans, ordered by timestamp (newest first)
     */
    public Cursor queryAllScans() {
        try {
            return mContentResolver.query(
                ScanContract.ScanEntry.CONTENT_URI,
                null, // All columns
                null, // No selection
                null, // No selection args
                ScanContract.ScanEntry.COLUMN_TIMESTAMP + " DESC" // Sort order
            );
        } catch (Exception e) {
            Log.e(TAG, "Error querying all scans", e);
            return null;
        }
    }
    
    /**
     * Query a specific scan by ID
     */
    public Cursor queryScanById(long id) {
        try {
            return mContentResolver.query(
                ContentUris.withAppendedId(ScanContract.ScanEntry.CONTENT_URI, id),
                null, // All columns
                null, // No selection
                null, // No selection args
                null  // No sort order
            );
        } catch (Exception e) {
            Log.e(TAG, "Error querying scan by id: " + id, e);
            return null;
        }
    }
    
    /**
     * Search scans by query string (searches title, content, and category)
     */
    public Cursor searchScans(String query) {
        try {
            return mContentResolver.query(
                ScanContract.ScanEntry.buildSearchUri(query),
                null, // All columns
                null, // No selection
                null, // No selection args
                null  // No sort order
            );
        } catch (Exception e) {
            Log.e(TAG, "Error searching scans with query: " + query, e);
            return null;
        }
    }
    
    /**
     * Insert a new scan
     * @return The URI of the newly inserted scan, or null if failed
     */
    public Uri insertScan(ScanHistory scan) {
        try {
            ContentValues values = toContentValues(scan);
            return mContentResolver.insert(ScanContract.ScanEntry.CONTENT_URI, values);
        } catch (Exception e) {
            Log.e(TAG, "Error inserting scan", e);
            return null;
        }
    }
    
    /**
     * Update an existing scan
     * @return Number of rows updated
     */
    public int updateScan(ScanHistory scan) {
        if (scan.getId() <= 0) {
            throw new IllegalArgumentException("Cannot update scan with invalid ID");
        }
        
        try {
            ContentValues values = toContentValues(scan);
            return mContentResolver.update(
                ContentUris.withAppendedId(ScanContract.ScanEntry.CONTENT_URI, scan.getId()),
                values,
                null,
                null
            );
        } catch (Exception e) {
            Log.e(TAG, "Error updating scan with id: " + scan.getId(), e);
            return 0;
        }
    }
    
    /**
     * Delete a scan by ID
     * @return Number of rows deleted
     */
    public int deleteScan(long id) {
        try {
            return mContentResolver.delete(
                ContentUris.withAppendedId(ScanContract.ScanEntry.CONTENT_URI, id),
                null,
                null
            );
        } catch (Exception e) {
            Log.e(TAG, "Error deleting scan with id: " + id, e);
            return 0;
        }
    }
    
    /**
     * Delete all scans
     * @return Number of rows deleted
     */
    public int deleteAllScans() {
        try {
            return mContentResolver.delete(
                ScanContract.ScanEntry.CONTENT_URI,
                null,
                null
            );
        } catch (Exception e) {
            Log.e(TAG, "Error deleting all scans", e);
            return 0;
        }
    }
    
    /**
     * Convert a ScanHistory object to ContentValues for database operations
     */
    public static ContentValues toContentValues(ScanHistory scan) {
        ContentValues values = new ContentValues();
        
        // Don't include ID for inserts (auto-increment)
        if (scan.getId() > 0) {
            values.put(ScanContract.ScanEntry.COLUMN_ID, scan.getId());
        }
        
        values.put(ScanContract.ScanEntry.COLUMN_TITLE, scan.getTitle());
        values.put(ScanContract.ScanEntry.COLUMN_CONTENT, scan.getValue());
        values.put(ScanContract.ScanEntry.COLUMN_CATEGORY, scan.getCategory());
        values.put(ScanContract.ScanEntry.COLUMN_FORMAT, scan.getFormat());
        values.put(ScanContract.ScanEntry.COLUMN_TIMESTAMP, scan.getTimestamp());
        values.put(ScanContract.ScanEntry.COLUMN_IS_FAVORITE, scan.isFavorite() ? 1 : 0);
        values.put(ScanContract.ScanEntry.COLUMN_EXTRA_DATA, scan.getExtraData());
        
        return values;
    }
    
    /**
     * Convert a Cursor to a ScanHistory object
     */
    public static ScanHistory fromCursor(Cursor cursor) {
        if (cursor == null || cursor.isClosed() || cursor.getCount() == 0) {
            return null;
        }
        
        try {
            if (!cursor.moveToFirst()) {
                return null;
            }
            
            ScanHistory scan = new ScanHistory();
            scan.setId(cursor.getLong(cursor.getColumnIndexOrThrow(ScanContract.ScanEntry.COLUMN_ID)));
            scan.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(ScanContract.ScanEntry.COLUMN_TITLE)));
            scan.setValue(cursor.getString(cursor.getColumnIndexOrThrow(ScanContract.ScanEntry.COLUMN_CONTENT)));
            scan.setCategory(cursor.getString(cursor.getColumnIndexOrThrow(ScanContract.ScanEntry.COLUMN_CATEGORY)));
            scan.setFormat(cursor.getString(cursor.getColumnIndexOrThrow(ScanContract.ScanEntry.COLUMN_FORMAT)));
            scan.setTimestamp(cursor.getLong(cursor.getColumnIndexOrThrow(ScanContract.ScanEntry.COLUMN_TIMESTAMP)));
            scan.setFavorite(cursor.getInt(cursor.getColumnIndexOrThrow(ScanContract.ScanEntry.COLUMN_IS_FAVORITE)) == 1);
            scan.setExtraData(cursor.getString(cursor.getColumnIndexOrThrow(ScanContract.ScanEntry.COLUMN_EXTRA_DATA)));
            
            return scan;
        } catch (Exception e) {
            Log.e(TAG, "Error converting cursor to ScanHistory", e);
            return null;
        }
    }
}
