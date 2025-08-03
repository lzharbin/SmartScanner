package com.smartscanner.db;

import android.database.Cursor;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.RawQuery;
import androidx.room.Transaction;
import androidx.room.Update;
import androidx.sqlite.db.SupportSQLiteQuery;

import java.util.List;

/**
 * Data Access Object for the scan_history table.
 * Provides methods to access and manage scan history data.
 */
@Dao
public interface ScanHistoryDao {
    //region Basic CRUD Operations
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(ScanHistory scanHistory);
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    List<Long> insertAll(List<ScanHistory> scans);

    @Update
    int update(ScanHistory scanHistory);
    
    @Update
    int updateAll(List<ScanHistory> scans);

    @Delete
    int delete(ScanHistory scanHistory);
    
    @Query("DELETE FROM scan_history WHERE id = :id")
    int deleteById(long id);
    
    @Query("DELETE FROM scan_history")
    int deleteAll();
    
    //endregion
    
    //region Query Methods
    
    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC")
    LiveData<List<ScanHistory>> getAll();

    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC")
    List<ScanHistory> getAllScanHistory();

    // HomeFragment: Get most recent N scans
    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC LIMIT :limit")
    LiveData<List<ScanHistory>> getRecentScans(int limit);

    // HomeFragment: Get total scan count
    @Query("SELECT COUNT(*) FROM scan_history")
    LiveData<Integer> getTotalScanCount();

    // HomeFragment: Get total unique code types (format/scan type)
    @Query("SELECT COUNT(DISTINCT format) FROM scan_history")
    LiveData<Integer> getUniqueCodeTypeCount();
    
    @Query("SELECT * FROM scan_history WHERE id = :id")
    LiveData<ScanHistory> getById(long id);
    
    @Query("SELECT * FROM scan_history WHERE id = :id")
    ScanHistory getScanById(int id);
    
    @Query("SELECT * FROM scan_history WHERE isFavorite = 1 ORDER BY timestamp DESC")
    LiveData<List<ScanHistory>> getFavorites();
    
    @Query("SELECT * FROM scan_history WHERE category = :category ORDER BY timestamp DESC")
    LiveData<List<ScanHistory>> getByCategory(String category);
    
    @Query("SELECT DISTINCT category FROM scan_history WHERE category IS NOT NULL ORDER BY category")
    LiveData<List<String>> getAllCategories();
    
    @Query("""
        SELECT * FROM scan_history 
        WHERE title LIKE '%' || :query || '%' 
           OR value LIKE '%' || :query || '%' 
           OR category LIKE '%' || :query || '%' 
           OR tags LIKE '%' || :query || '%'
        ORDER BY timestamp DESC
    """)
    LiveData<List<ScanHistory>> search(String query);
    
    //endregion
    
    //region Sync Methods
    
    /**
     * Get all scans that haven't been synced with the server
     */
    @Query("SELECT * FROM scan_history WHERE isSynced = 0 ORDER BY timestamp DESC")
    List<ScanHistory> getUnsyncedScans();
    
    /**
     * Mark a scan as synced with the server
     */
    @Query("UPDATE scan_history SET isSynced = 1, firebaseId = :firebaseId, lastUpdated = :lastUpdated WHERE id = :id")
    int markAsSynced(long id, String firebaseId, long lastUpdated);
    
    /**
     * Get the timestamp of the most recently updated scan
     */
    @Query("SELECT MAX(lastUpdated) FROM scan_history")
    long getLastUpdateTimestamp();
    
    //endregion
    
    //region Cursor-based methods for Content Provider
    
    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC")
    Cursor getScansCursor();
    
    @Query("SELECT * FROM scan_history WHERE id = :id")
    Cursor getScanByIdCursor(long id);
    
    @Query("""
        SELECT * FROM scan_history 
        WHERE title LIKE '%' || :query || '%' 
           OR value LIKE '%' || :query || '%' 
           OR category LIKE '%' || :query || '%'
        ORDER BY timestamp DESC
    """)
    Cursor searchScansCursor(String query);
    
    //endregion
    
    //region Batch Operations
    
    /**
     * Insert or update multiple scans in a transaction
     */
    @Transaction
    default void syncWithRemote(List<ScanHistory> remoteScans) {
        // First, mark all local scans as not synced
        // This helps identify scans that were deleted on the server
        // We'll update the ones that exist on the server in the next step
        
        // Then, insert or update each remote scan
        for (ScanHistory remoteScan : remoteScans) {
            // Check if this scan exists locally
            ScanHistory localScan = getById(remoteScan.getId()).getValue();
            
            if (localScan == null) {
                // New scan from server - insert it
                insert(remoteScan);
            } else if (remoteScan.getLastUpdated() > localScan.getLastUpdated()) {
                // Server version is newer - update local copy
                update(remoteScan);
            }
            // Else, local version is newer or same - keep local version
        }
    }
    
    //endregion
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertWithConflict(ScanHistory scan);
    
    @Update
    int updateScan(ScanHistory scan);
}
