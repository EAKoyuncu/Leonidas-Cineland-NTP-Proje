package com.leonidascineland.model;

/**
 * Scene still / frame photograph belonging to a movie.
 */
public class MoviePhoto {
    private int id;
    private int movieId;
    private String photoPath;
    private String caption;
    private String createdAt;

    public MoviePhoto() {}

    public MoviePhoto(int id, int movieId, String photoPath, String caption, String createdAt) {
        this.id = id;
        this.movieId = movieId;
        this.photoPath = photoPath;
        this.caption = caption == null ? "" : caption;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getMovieId() { return movieId; }
    public void setMovieId(int movieId) { this.movieId = movieId; }

    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }

    public String getCaption() { return caption == null ? "" : caption; }
    public void setCaption(String caption) { this.caption = caption == null ? "" : caption; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
