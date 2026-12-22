package com.leonidascineland.db;

import com.leonidascineland.model.Showtime;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SQL Data Access Object for Showtimes with joined Movie, Hall, Cinema info and live booked seat counts.
 */
public class ShowtimeDAO implements Repository<Showtime, Integer> {

    private static final String BASE_SELECT =
            "SELECT s.*, m.title AS movie_title, h.name AS hall_name, h.hall_type, h.rows_count, h.cols_count, " +
            "       c.id AS cinema_id, c.name AS cinema_name, c.city, " +
            "       (SELECT COUNT(*) FROM tickets t WHERE t.showtime_id = s.id) AS booked_seats " +
            "FROM showtimes s " +
            "JOIN movies m ON s.movie_id = m.id " +
            "JOIN halls h ON s.hall_id = h.id " +
            "JOIN cinemas c ON h.cinema_id = c.id ";

    @Override
    public Optional<Showtime> findById(Integer id) throws SQLException {
        String sql = BASE_SELECT + "WHERE s.id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Showtime> findAll() throws SQLException {
        List<Showtime> list = new ArrayList<>();
        String sql = BASE_SELECT + "ORDER BY s.show_date ASC, s.show_time ASC, c.city ASC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<Showtime> findFiltered(Integer movieId, String city, Integer cinemaId, boolean onlyAvailable) throws SQLException {
        List<Showtime> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (movieId != null && movieId > 0) {
            sql.append("AND s.movie_id = ? ");
            params.add(movieId);
        }
        if (city != null && !city.isEmpty() && !"ALL".equals(city)) {
            sql.append("AND c.city = ? ");
            params.add(city);
        }
        if (cinemaId != null && cinemaId > 0) {
            sql.append("AND c.id = ? ");
            params.add(cinemaId);
        }
        sql.append("ORDER BY s.show_date ASC, s.show_time ASC, c.city ASC, c.name ASC");

        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Showtime s = mapRow(rs);
                    if (!onlyAvailable || !s.isSoldOut()) {
                        list.add(s);
                    }
                }
            }
        }
        return list;
    }

    public List<Showtime> findByHallId(int hallId) throws SQLException {
        List<Showtime> list = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE s.hall_id = ? ORDER BY s.show_date ASC, s.show_time ASC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, hallId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    @Override
    public Integer save(Showtime s) throws SQLException {
        String sql = "INSERT INTO showtimes(movie_id, hall_id, show_date, show_time, ticket_price) VALUES(?,?,?,?,?)";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, s.getMovieId());
            ps.setInt(2, s.getHallId());
            ps.setString(3, s.getShowDate().trim());
            ps.setString(4, s.getShowTime().trim());
            ps.setDouble(5, s.getTicketPrice());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    s.setId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    @Override
    public boolean deleteById(Integer id) throws SQLException {
        String sql = "DELETE FROM showtimes WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private Showtime mapRow(ResultSet rs) throws SQLException {
        Showtime s = new Showtime();
        s.setId(rs.getInt("id"));
        s.setMovieId(rs.getInt("movie_id"));
        s.setMovieTitle(rs.getString("movie_title"));
        s.setHallId(rs.getInt("hall_id"));
        s.setHallName(rs.getString("hall_name"));
        s.setHallType(rs.getString("hall_type"));
        s.setRowsCount(rs.getInt("rows_count"));
        s.setColsCount(rs.getInt("cols_count"));
        s.setCinemaId(rs.getInt("cinema_id"));
        s.setCinemaName(rs.getString("cinema_name"));
        s.setCity(rs.getString("city"));
        s.setShowDate(rs.getString("show_date"));
        s.setShowTime(rs.getString("show_time"));
        s.setTicketPrice(rs.getDouble("ticket_price"));
        s.setBookedSeatsCount(rs.getInt("booked_seats"));
        return s;
    }
}