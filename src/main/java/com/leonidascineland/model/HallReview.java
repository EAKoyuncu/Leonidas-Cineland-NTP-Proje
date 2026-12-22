package com.leonidascineland.model;

/**
 * Audience review and star rating (1-5) for a cinema hall previously visited by the user.
 */
public class HallReview {
    private int id;
    private int userId;
    private String username;
    private String userFullName;
    private String userAvatarPath;
    private int hallId;
    private String hallName;
    private String cinemaName;
    private String city;
    private int rating;
    private String comment;
    private String createdAt;

    public HallReview() {}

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

    public int getHallId() { return hallId; }
    public void setHallId(int hallId) { this.hallId = hallId; }

    public String getHallName() { return hallName; }
    public void setHallName(String hallName) { this.hallName = hallName; }

    public String getCinemaName() { return cinemaName; }
    public void setCinemaName(String cinemaName) { this.cinemaName = cinemaName; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
