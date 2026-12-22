package com.leonidascineland.model;

/**
 * Purchased cinema ticket linking a User, a Showtime, and a specific Seat.
 */
public class Ticket {
    private int id;
    private int userId;
    private String username;
    private String userFullName;
    private String userEmail;
    private boolean userStudent;
    private int showtimeId;
    private int movieId;
    private String movieTitle;
    private String posterPath;
    private String city;
    private String cinemaName;
    private String hallName;
    private String hallType;
    private String showDate;
    private String showTime;
    private int seatRow;
    private int seatCol;
    private String seatLabel;
    private double pricePaid;
    private String purchasedAt;

    public Ticket() {}

    public static String formatSeatLabel(int rowZeroBased, int colZeroBased) {
        char rowChar = (char) ('A' + rowZeroBased);
        return rowChar + String.valueOf(colZeroBased + 1);
    }

    public static String formatPrice(double price) {
        double rounded = Math.round(price * 100.0) / 100.0;
        if (Math.abs(rounded - Math.rint(rounded)) < 0.001) {
            return String.format("%.0f ₺", rounded);
        }
        return String.format("%.2f ₺", rounded);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getUserFullName() { return userFullName; }
    public void setUserFullName(String userFullName) { this.userFullName = userFullName; }

    public String getUserEmail() { return userEmail; }
    public void setUserEmail(String userEmail) { this.userEmail = userEmail; }

    public boolean isUserStudent() { return userStudent; }
    public void setUserStudent(boolean userStudent) { this.userStudent = userStudent; }

    public int getShowtimeId() { return showtimeId; }
    public void setShowtimeId(int showtimeId) { this.showtimeId = showtimeId; }

    public int getMovieId() { return movieId; }
    public void setMovieId(int movieId) { this.movieId = movieId; }

    public String getMovieTitle() { return movieTitle; }
    public void setMovieTitle(String movieTitle) { this.movieTitle = movieTitle; }

    public String getPosterPath() { return posterPath; }
    public void setPosterPath(String posterPath) { this.posterPath = posterPath; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getCinemaName() { return cinemaName; }
    public void setCinemaName(String cinemaName) { this.cinemaName = cinemaName; }

    public String getHallName() { return hallName; }
    public void setHallName(String hallName) { this.hallName = hallName; }

    public String getHallType() { return hallType; }
    public void setHallType(String hallType) { this.hallType = hallType; }

    public String getShowDate() { return showDate; }
    public void setShowDate(String showDate) { this.showDate = showDate; }

    public String getShowTime() { return showTime; }
    public void setShowTime(String showTime) { this.showTime = showTime; }

    public int getSeatRow() { return seatRow; }
    public void setSeatRow(int seatRow) { this.seatRow = seatRow; }

    public int getSeatCol() { return seatCol; }
    public void setSeatCol(int seatCol) { this.seatCol = seatCol; }

    public String getSeatLabel() { return seatLabel; }
    public void setSeatLabel(String seatLabel) { this.seatLabel = seatLabel; }

    public double getPricePaid() { return pricePaid; }
    public void setPricePaid(double pricePaid) { this.pricePaid = pricePaid; }

    public String getPurchasedAt() { return purchasedAt; }
    public void setPurchasedAt(String purchasedAt) { this.purchasedAt = purchasedAt; }
}