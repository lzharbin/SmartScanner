package com.smartscanner.db;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

import java.util.Objects;

/**
 * Entity class representing a scan history item.
 * Contains information about scanned barcodes, QR codes, and documents.
 */
@Entity(tableName = "scan_history")
public class ScanHistory {
    // Constants for scan types
    public static final String TYPE_BARCODE = "BARCODE";
    public static final String TYPE_QR_CODE = "QR_CODE";
    public static final String TYPE_DOCUMENT = "DOCUMENT";
    
    @PrimaryKey(autoGenerate = true)
    private long id;
    private String value;
    private String category;
    private String title;
    private String format;  // e.g., "QR_CODE", "EAN_13", "DOCUMENT"
    private String tags;
    private String notes;
    private String extraData; // JSON string for additional data
    private long timestamp;
    private boolean isFavorite;
    private boolean isSynced;
    private long lastUpdated; // Timestamp of last update (for sync purposes)
    private String firebaseId; // ID in Firebase (if synced)

    public ScanHistory() {
        // Default constructor required for Firestore
    }

    @Ignore
    public ScanHistory(String value, String category, String title, String format, 
                      String tags, String notes, String extraData, long timestamp) {
        this.value = value;
        this.category = category;
        this.title = title;
        this.format = format;
        this.tags = tags;
        this.notes = notes;
        this.extraData = extraData;
        this.timestamp = timestamp;
        this.isFavorite = false;
        this.isSynced = false;
        this.lastUpdated = System.currentTimeMillis();
    }

    // Getters and Setters
    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    // Alias method for setFormat - used by some activities
    public void setType(String type) {
        this.format = type;
    }

    // Alias method for getFormat - used by some activities
    public String getType() {
        return this.format;
    }

    public String getTags() {
        return tags;
    }

    public void setTags(String tags) {
        this.tags = tags;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getExtraData() {
        return extraData;
    }

    public void setExtraData(String extraData) {
        this.extraData = extraData;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isFavorite() {
        return isFavorite;
    }

    public void setFavorite(boolean favorite) {
        isFavorite = favorite;
    }

    public boolean isSynced() {
        return isSynced;
    }

    public void setSynced(boolean synced) {
        isSynced = synced;
    }

    public long getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(long lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    public String getFirebaseId() {
        return firebaseId;
    }

    public void setFirebaseId(String firebaseId) {
        this.firebaseId = firebaseId;
    }

    // Alias methods for backward compatibility
    public String getContent() {
        return getValue();
    }

    public void setContent(String content) {
        setValue(content);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ScanHistory that = (ScanHistory) o;
        return id == that.id &&
                timestamp == that.timestamp &&
                isFavorite == that.isFavorite &&
                isSynced == that.isSynced &&
                lastUpdated == that.lastUpdated &&
                Objects.equals(value, that.value) &&
                Objects.equals(category, that.category) &&
                Objects.equals(title, that.title) &&
                Objects.equals(format, that.format) &&
                Objects.equals(tags, that.tags) &&
                Objects.equals(notes, that.notes) &&
                Objects.equals(extraData, that.extraData) &&
                Objects.equals(firebaseId, that.firebaseId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, value, category, title, format, tags, notes, 
                          extraData, timestamp, isFavorite, isSynced, lastUpdated, firebaseId);
    }

    @NonNull
    @Override
    public String toString() {
        return "ScanHistory{" +
                "id=" + id +
                ", value='" + value + '\'' +
                ", category='" + category + '\'' +
                ", title='" + title + '\'' +
                ", format='" + format + '\'' +
                ", tags='" + tags + '\'' +
                ", isFavorite=" + isFavorite +
                ", isSynced=" + isSynced +
                ", lastUpdated=" + lastUpdated +
                ", firebaseId='" + firebaseId + '\'' +
                '}';
    }
}
