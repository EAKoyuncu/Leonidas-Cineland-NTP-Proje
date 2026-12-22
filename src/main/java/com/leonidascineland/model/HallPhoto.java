package com.leonidascineland.model;

/**
 * Interior photograph belonging to a cinema auditorium / hall.
 */
public class HallPhoto {
    private int id;
    private int hallId;
    private String photoPath;
    private String caption;
    private String createdAt;

    public HallPhoto() {}

    public HallPhoto(int id, int hallId, String photoPath, String caption, String createdAt) {
        this.id = id;
        this.hallId = hallId;
        this.photoPath = photoPath;
        this.caption = caption == null ? "" : caption;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getHallId() { return hallId; }
    public void setHallId(int hallId) { this.hallId = hallId; }

    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }

    public String getCaption() { return caption == null ? "" : caption; }
    public void setCaption(String caption) { this.caption = caption == null ? "" : caption; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}