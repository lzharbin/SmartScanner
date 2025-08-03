package com.smartscanner.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.util.Date;
import java.util.UUID;

@Entity(tableName = "scan_results")
public class ScanResult {
    @PrimaryKey
    @NonNull
    private String id;
    private String title;
    private String content;
    private String type;
    private String category;
    private Date createdAt;
    private String imagePath;
    private boolean isFavorite;

    public ScanResult() {
        this.id = UUID.randomUUID().toString();
        this.createdAt = new Date();
        this.isFavorite = false;
        this.category = null;
    }

    public ScanResult(String title, String content, String type, String category) {
        this();
        this.title = title;
        this.content = content;
        this.type = type;
        this.category = category;
    }

    // Getters and Setters
    @NonNull
    public String getId() {
        return id;
    }

    public void setId(@NonNull String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public boolean isFavorite() {
        return isFavorite;
    }

    public void setFavorite(boolean favorite) {
        isFavorite = favorite;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ScanResult that = (ScanResult) o;
        return isFavorite == that.isFavorite &&
                id.equals(that.id) &&
                (title != null ? title.equals(that.title) : that.title == null) &&
                (content != null ? content.equals(that.content) : that.content == null) &&
                (type != null ? type.equals(that.type) : that.type == null) &&
                (category != null ? category.equals(that.category) : that.category == null) &&
                (createdAt != null ? createdAt.equals(that.createdAt) : that.createdAt == null) &&
                (imagePath != null ? imagePath.equals(that.imagePath) : that.imagePath == null);
    }

    @Override
    public int hashCode() {
        int result = id.hashCode();
        result = 31 * result + (title != null ? title.hashCode() : 0);
        result = 31 * result + (content != null ? content.hashCode() : 0);
        result = 31 * result + (type != null ? type.hashCode() : 0);
        result = 31 * result + (category != null ? category.hashCode() : 0);
        result = 31 * result + (createdAt != null ? createdAt.hashCode() : 0);
        result = 31 * result + (imagePath != null ? imagePath.hashCode() : 0);
        result = 31 * result + (isFavorite ? 1 : 0);
        return result;
    }

    @Override
    public String toString() {
        return "ScanResult{" +
                "id='" + id + '\'' +
                ", title='" + title + '\'' +
                ", content='" + content + '\'' +
                ", type='" + type + '\'' +
                ", category='" + category + '\'' +
                ", createdAt=" + createdAt +
                ", imagePath='" + imagePath + '\'' +
                ", isFavorite=" + isFavorite +
                '}';
    }

    //implement an equals to method

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

}
