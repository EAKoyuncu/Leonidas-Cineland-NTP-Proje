package com.leonidascineland.model;

/**
 * Movie entity including aggregated interaction metrics (tickets, reviews, saves)
 * used to rank viral and high-engagement films on the Home screen.
 */
public class Movie {
    public static final String STATUS_NOW_SHOWING = "NOW_SHOWING";
    public static final String STATUS_COMING_SOON = "COMING_SOON";

    private int id;
    private String title;
    private String description;
    private String genre;
    private int durationMinutes;
    private String releaseDate;
    private String status;
    private String posterPath;
    private boolean viral;
    private double baseRating;
    private String createdAt;

    // Aggregated interaction counts from SQL joins
    private int ticketCount;
    private int reviewCount;
    private int savedCount;
    private double averageUserRating;

    public Movie() {}

    public Movie(int id, String title, String description, String genre, int durationMinutes,
                 String releaseDate, String status, String posterPath, boolean viral,
                 double baseRating, String createdAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.genre = genre;
        this.durationMinutes = durationMinutes;
        this.releaseDate = releaseDate;
        this.status = status;
        this.posterPath = posterPath;
        this.viral = viral;
        this.baseRating = baseRating;
        this.createdAt = createdAt;
    }

    public int getInteractionScore() {
        return ticketCount * 5 + reviewCount * 4 + savedCount * 3 + (viral ? 25 : 0);
    }

    public double getDisplayRating() {
        if (reviewCount > 0 && averageUserRating > 0) {
            // Convert 1-5 review average to 10-point cinema scale blended with base rating
            return Math.round(((baseRating + averageUserRating * 2.0) / 2.0) * 10.0) / 10.0;
        }
        return baseRating;
    }

    public boolean isNowShowing() {
        return STATUS_NOW_SHOWING.equalsIgnoreCase(status);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getGenre() { return genre; }
    public void setGenre(String genre) { this.genre = genre; }

    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }

    public String getReleaseDate() { return releaseDate; }
    public void setReleaseDate(String releaseDate) { this.releaseDate = releaseDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPosterPath() { return posterPath; }
    public void setPosterPath(String posterPath) { this.posterPath = posterPath; }

    public boolean isViral() { return viral; }
    public void setViral(boolean viral) { this.viral = viral; }

    public double getBaseRating() { return baseRating; }
    public void setBaseRating(double baseRating) { this.baseRating = baseRating; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public int getTicketCount() { return ticketCount; }
    public void setTicketCount(int ticketCount) { this.ticketCount = ticketCount; }

    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }

    public int getSavedCount() { return savedCount; }
    public void setSavedCount(int savedCount) { this.savedCount = savedCount; }

    public double getAverageUserRating() { return averageUserRating; }
    public void setAverageUserRating(double averageUserRating) { this.averageUserRating = averageUserRating; }

    @Override
    public String toString() {
        return title + " (" + genre + ")";
    }
}
