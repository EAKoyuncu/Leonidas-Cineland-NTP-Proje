package com.leonidascineland.model;

/**
 * User review and star rating (1-5) for a movie.
 */
public class Review {
    private int id;
    private int userId;
    private String username;
    private String userFullName;
    private String userAvatarPath;
    private int movieId;
    private String movieTitle;
    private int rating;
    private String comment;
    private String createdAt;

    public Review() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getUserFullName() { return userFullName; }
    public void setUserFullName(String userFullName) { this.userFullName = userFullName; }

    public String getUserAvatarPath() { return userAvatarPath; }
    public void setUserAvatarPath(String userAvatarPath) { this.userAvatarPath = userAvatarPath; }

    public int getMovieId() { return movieId; }
    public void setMovieId(int movieId) { this.movieId = movieId; }

    public String getMovieTitle() { return movieTitle; }
    public void setMovieTitle(String movieTitle) { this.movieTitle = movieTitle; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}