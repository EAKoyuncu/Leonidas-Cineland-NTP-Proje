package com.leonidascineland.model;

/**
 * Auditorium / Screening Hall inside a Cinema complex.
 */
public class Hall {
    private int id;
    private int cinemaId;
    private String cinemaName;
    private String city;
    private String name;
    private int rowsCount;
    private int colsCount;
    private String hallType;

    public Hall() {}

    public Hall(int id, int cinemaId, String name, int rowsCount, int colsCount, String hallType) {
        this.id = id;
        this.cinemaId = cinemaId;
        this.name = name;
        this.rowsCount = rowsCount;
        this.colsCount = colsCount;
        this.hallType = hallType;
    }

    public int getCapacity() {
        return rowsCount * colsCount;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getCinemaId() { return cinemaId; }
    public void setCinemaId(int cinemaId) { this.cinemaId = cinemaId; }

    public String getCinemaName() { return cinemaName; }
    public void setCinemaName(String cinemaName) { this.cinemaName = cinemaName; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getRowsCount() { return rowsCount; }
    public void setRowsCount(int rowsCount) { this.rowsCount = rowsCount; }

    public int getColsCount() { return colsCount; }
    public void setColsCount(int colsCount) { this.colsCount = colsCount; }

    public String getHallType() { return hallType; }
    public void setHallType(String hallType) { this.hallType = hallType; }

    @Override
    public String toString() {
        if (cinemaName != null && city != null) {
            return city + " - " + cinemaName + " | " + name + " (" + hallType + ", " + getCapacity() + ")";
        }
        return name + " (" + hallType + ", " + rowsCount + "x" + colsCount + ")";
    }
}