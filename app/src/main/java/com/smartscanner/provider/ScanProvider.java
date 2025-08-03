package com.smartscanner.provider;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.smartscanner.db.AppDatabase;
import com.smartscanner.db.ScanHistoryDao;
import com.smartscanner.db.ScanHistory;

import java.util.Objects;

/**
 * Content Provider for accessing scan history data.
 */
public class ScanProvider extends ContentProvider {
    // The URI Matcher used by this content provider
    private static final UriMatcher sUriMatcher = buildUriMatcher();
    
    // URI match codes
    private static final int SCANS = 100;
    private static final int SCAN_ID = 101;
    private static final int SCAN_SEARCH = 102;
    
    private AppDatabase mDb; // Database
    private ScanHistoryDao mDao;

    private static UriMatcher buildUriMatcher() {
        final UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        final String authority = ScanContract.AUTHORITY;
        
        // For each type of URI you want to add, create a corresponding code
        matcher.addURI(authority, ScanContract.PATH_SCANS, SCANS);
        matcher.addURI(authority, ScanContract.PATH_SCANS + "/#", SCAN_ID);
        matcher.addURI(authority, ScanContract.PATH_SCANS + "/search/*", SCAN_SEARCH);
        
        return matcher;
    }
    
    @Override
    public boolean onCreate() {
        mDb = AppDatabase.getInstance(getContext());
        mDao = mDb.scanHistoryDao();
        return true;
    }
    
    @Nullable
    @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] projection, 
                       @Nullable String selection, @Nullable String[] selectionArgs,
                       @Nullable String sortOrder) {
        
        final int match = sUriMatcher.match(uri);
        
        switch (match) {
            case SCANS:
                // Query all scans
                return mDao.getScansCursor();
                
            case SCAN_ID:
                // Query a specific scan by ID
                String id = uri.getLastPathSegment();
                if (TextUtils.isEmpty(id)) {
                    throw new IllegalArgumentException("Scan ID is required");
                }
                return mDao.getScanByIdCursor(Long.parseLong(id));
                
            case SCAN_SEARCH:
                // Search scans by query
                String query = uri.getLastPathSegment();
                if (TextUtils.isEmpty(query)) {
                    throw new IllegalArgumentException("Search query is required");
                }
                return mDao.searchScansCursor("%" + query + "%");
                
            default:
                throw new UnsupportedOperationException("Unknown uri: " + uri);
        }
    }
    
    @Nullable
    @Override
    public String getType(@NonNull Uri uri) {
        final int match = sUriMatcher.match(uri);
        
        switch (match) {
            case SCANS:
                return ScanContract.ScanEntry.CONTENT_TYPE;
            case SCAN_ID:
                return ScanContract.ScanEntry.CONTENT_ITEM_TYPE;
            case SCAN_SEARCH:
                return ScanContract.ScanEntry.CONTENT_TYPE;
            default:
                throw new UnsupportedOperationException("Unknown uri: " + uri);
        }
    }
    
    @Nullable
    @Override
    public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) {
        if (values == null) {
            throw new IllegalArgumentException("ContentValues cannot be null");
        }
        
        final int match = sUriMatcher.match(uri);
        
        if (match != SCANS) {
            throw new UnsupportedOperationException("Insert is not supported for " + uri);
        }
        
        // Insert into database using Room
        ScanHistory scan = fromContentValues(values);
        long id = mDao.insert(scan);
        
        if (id > 0) {
            // Notify observers of the change
            Objects.requireNonNull(getContext()).getContentResolver().notifyChange(uri, null);
            return ScanContract.ScanEntry.buildScanUri(id);
        }
        
        throw new SQLException("Failed to insert row into " + uri);
    }
    
    @Override
    public int delete(@NonNull Uri uri, @Nullable String selection,
                     @Nullable String[] selectionArgs) {
        
        final int match = sUriMatcher.match(uri);
        int rowsDeleted;
        
        switch (match) {
            case SCANS:
                // Delete all scans
                rowsDeleted = mDao.deleteAll();
                break;
                
            case SCAN_ID:
                // Delete a specific scan by ID
                String id = uri.getLastPathSegment();
                if (TextUtils.isEmpty(id)) {
                    throw new IllegalArgumentException("Scan ID is required");
                }
                rowsDeleted = mDao.deleteById(Long.parseLong(id));
                break;
                
            default:
                throw new UnsupportedOperationException("Unknown uri: " + uri);
        }
        
        // Notify observers of the change
        if (rowsDeleted > 0) {
            Objects.requireNonNull(getContext()).getContentResolver().notifyChange(uri, null);
        }
        
        return rowsDeleted;
    }
    
    @Override
    public int update(@NonNull Uri uri, @Nullable ContentValues values,
                     @Nullable String selection, @Nullable String[] selectionArgs) {
        
        final int match = sUriMatcher.match(uri);
        
        if (match != SCAN_ID || values == null) {
            throw new UnsupportedOperationException("Update is not supported for " + uri);
        }
        
        // Update the scan
        String id = uri.getLastPathSegment();
        if (TextUtils.isEmpty(id)) {
            throw new IllegalArgumentException("Scan ID is required");
        }
        
        ScanHistory scan = fromContentValues(values);
        scan.setId(Long.parseLong(id));
        int rowsUpdated = mDao.update(scan);
        
        // Notify observers of the change
        if (rowsUpdated > 0) {
            Objects.requireNonNull(getContext()).getContentResolver().notifyChange(uri, null);
        }
        
        return rowsUpdated;
    }
    
    // Helper method to convert ContentValues to ScanHistory
    private ScanHistory fromContentValues(ContentValues values) {
        ScanHistory scan = new ScanHistory();
        
        if (values.containsKey(ScanContract.ScanEntry.COLUMN_TITLE)) {
            scan.setTitle(values.getAsString(ScanContract.ScanEntry.COLUMN_TITLE));
        }
        
        if (values.containsKey(ScanContract.ScanEntry.COLUMN_CONTENT)) {
            scan.setValue(values.getAsString(ScanContract.ScanEntry.COLUMN_CONTENT));
        }
        
        if (values.containsKey(ScanContract.ScanEntry.COLUMN_CATEGORY)) {
            scan.setCategory(values.getAsString(ScanContract.ScanEntry.COLUMN_CATEGORY));
        }
        
        if (values.containsKey(ScanContract.ScanEntry.COLUMN_FORMAT)) {
            scan.setFormat(values.getAsString(ScanContract.ScanEntry.COLUMN_FORMAT));
        }
        
        if (values.containsKey(ScanContract.ScanEntry.COLUMN_TIMESTAMP)) {
            scan.setTimestamp(values.getAsLong(ScanContract.ScanEntry.COLUMN_TIMESTAMP));
        }
        
        if (values.containsKey(ScanContract.ScanEntry.COLUMN_IS_FAVORITE)) {
            scan.setFavorite(values.getAsInteger(ScanContract.ScanEntry.COLUMN_IS_FAVORITE) == 1);
        }
        
        if (values.containsKey(ScanContract.ScanEntry.COLUMN_EXTRA_DATA)) {
            scan.setExtraData(values.getAsString(ScanContract.ScanEntry.COLUMN_EXTRA_DATA));
        }
        
        return scan;
    }
}
