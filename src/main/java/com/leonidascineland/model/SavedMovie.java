package com.leonidascineland.model;

/**
 * Represents a movie bookmarked/saved to a user's watchlist.
 */
public class SavedMovie {
    private int id;
    private int userId;
    private int movieId;
    private String savedAt;
    private Movie movie;

    public SavedMovie() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public int getMovieId() { return movieId; }
    public void setMovieId(int movieId) { this.movieId = movieId; }

    public String getSavedAt() { return savedAt; }
    public void setSavedAt(String savedAt) { this.savedAt = savedAt; }

    public Movie getMovie() { return movie; }
    public void setMovie(Movie movie) { this.movie = movie; }
}
