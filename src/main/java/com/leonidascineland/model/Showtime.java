package com.leonidascineland.model;

/**
 * Scheduled movie screening in a specific hall at a specific date and time.
 */
public class Showtime {
    private int id;
    private int movieId;
    private String movieTitle;
    private int hallId;
    private String hallName;
    private String hallType;
    private int cinemaId;
    private String cinemaName;
    private String city;
    private String showDate;
    private String showTime;
    private double ticketPrice;
    private int rowsCount;
    private int colsCount;
    private int bookedSeatsCount;

    public Showtime() {}

    public int getTotalSeats() {
        return rowsCount * colsCount;
    }

    public int getAvailableSeatsCount() {
        return Math.max(0, getTotalSeats() - bookedSeatsCount);
    }

    public boolean isSoldOut() {
        return getAvailableSeatsCount() == 0;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getMovieId() { return movieId; }
    public void setMovieId(int movieId) { this.movieId = movieId; }

    public String getMovieTitle() { return movieTitle; }
    public void setMovieTitle(String movieTitle) { this.movieTitle = movieTitle; }

    public int getHallId() { return hallId; }
    public void setHallId(int hallId) { this.hallId = hallId; }

    public String getHallName() { return hallName; }
    public void setHallName(String hallName) { this.hallName = hallName; }

    public String getHallType() { return hallType; }
    public void setHallType(String hallType) { this.hallType = hallType; }

    public int getCinemaId() { return cinemaId; }
    public void setCinemaId(int cinemaId) { this.cinemaId = cinemaId; }

    public String getCinemaName() { return cinemaName; }
    public void setCinemaName(String cinemaName) { this.cinemaName = cinemaName; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getShowDate() { return showDate; }
    public void setShowDate(String showDate) { this.showDate = showDate; }

    public String getShowTime() { return showTime; }
    public void setShowTime(String showTime) { this.showTime = showTime; }

    public double getTicketPrice() { return ticketPrice; }
    public void setTicketPrice(double ticketPrice) { this.ticketPrice = ticketPrice; }

    public int getRowsCount() { return rowsCount; }
    public void setRowsCount(int rowsCount) { this.rowsCount = rowsCount; }

    public int getColsCount() { return colsCount; }
    public void setColsCount(int colsCount) { this.colsCount = colsCount; }

    public int getBookedSeatsCount() { return bookedSeatsCount; }
    public void setBookedSeatsCount(int bookedSeatsCount) { this.bookedSeatsCount = bookedSeatsCount; }

    @Override
    public String toString() {
        return String.format("%s | %s - %s (%s) | %s %s [%d/%d]",
                movieTitle != null ? movieTitle : "#" + movieId,
                city != null ? city : "",
                cinemaName != null ? cinemaName : "",
                hallName != null ? hallName : "",
                showDate, showTime, bookedSeatsCount, getTotalSeats());
    }
}
