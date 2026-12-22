package com.leonidascineland.db;

import com.leonidascineland.model.Ticket;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * SQL Data Access Object for Cinema Tickets.
 * Supports atomic multi-seat booking transactions and detailed occupancy inspection.
 */
public class TicketDAO implements Repository<Ticket, Integer> {

    private static final String BASE_SELECT =
            "SELECT t.*, u.username, u.full_name AS user_full_name, u.email AS user_email, u.is_student AS user_is_student, " +
            "       m.id AS movie_id, m.title AS movie_title, m.poster_path, " +
            "       c.city, c.name AS cinema_name, h.name AS hall_name, h.hall_type, " +
            "       s.show_date, s.show_time " +
            "FROM tickets t " +
            "JOIN users u ON t.user_id = u.id " +
            "JOIN showtimes s ON t.showtime_id = s.id " +
            "JOIN movies m ON s.movie_id = m.id " +
            "JOIN halls h ON s.hall_id = h.id " +
            "JOIN cinemas c ON h.cinema_id = c.id ";

    @Override
    public Optional<Ticket> findById(Integer id) throws SQLException {
        String sql = BASE_SELECT + "WHERE t.id = ?";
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
    public List<Ticket> findAll() throws SQLException {
        List<Ticket> list = new ArrayList<>();
        String sql = BASE_SELECT + "ORDER BY t.purchased_at DESC, t.id DESC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<Ticket> findByUserId(int userId) throws SQLException {
        List<Ticket> list = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE t.user_id = ? ORDER BY t.purchased_at DESC, t.id DESC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Ticket> findByShowtimeId(int showtimeId) throws SQLException {
        List<Ticket> list = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE t.showtime_id = ? ORDER BY t.seat_row ASC, t.seat_col ASC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, showtimeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    /**
     * Returns a map of "row,col" -> Ticket for quick seat map lookup.
     */
    public Map<String, Ticket> getOccupiedSeatMap(int showtimeId) throws SQLException {
        Map<String, Ticket> map = new HashMap<>();
        for (Ticket t : findByShowtimeId(showtimeId)) {
            map.put(t.getSeatRow() + "," + t.getSeatCol(), t);
        }
        return map;
    }

    /**
     * Atomically purchases one or more seats inside a single SQL transaction.
     */
    public List<Ticket> purchaseSeats(int userId, int showtimeId, List<int[]> rowColPairs, double unitPrice) throws SQLException {
        String sql = "INSERT INTO tickets(user_id, showtime_id, seat_row, seat_col, seat_label, price_paid) VALUES(?,?,?,?,?,?)";
        List<Ticket> created = new ArrayList<>();
        try (Connection conn = DatabaseManager.getInstance().getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                for (int[] rc : rowColPairs) {
                    String label = Ticket.formatSeatLabel(rc[0], rc[1]);
                    ps.setInt(1, userId);
                    ps.setInt(2, showtimeId);
                    ps.setInt(3, rc[0]);
                    ps.setInt(4, rc[1]);
                    ps.setString(5, label);
                    ps.setDouble(6, unitPrice);
                    ps.executeUpdate();
                    Ticket t = new Ticket();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) t.setId(keys.getInt(1));
                    }
                    t.setUserId(userId);
                    t.setShowtimeId(showtimeId);
                    t.setSeatRow(rc[0]);
                    t.setSeatCol(rc[1]);
                    t.setSeatLabel(label);
                    t.setPricePaid(unitPrice);
                    created.add(t);
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
        return created;
    }

    @Override
    public Integer save(Ticket t) throws SQLException {
        String sql = "INSERT INTO tickets(user_id, showtime_id, seat_row, seat_col, seat_label, price_paid) VALUES(?,?,?,?,?,?)";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, t.getUserId());
            ps.setInt(2, t.getShowtimeId());
            ps.setInt(3, t.getSeatRow());
            ps.setInt(4, t.getSeatCol());
            ps.setString(5, t.getSeatLabel());
            ps.setDouble(6, t.getPricePaid());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    t.setId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    @Override
    public boolean deleteById(Integer id) throws SQLException {
        String sql = "DELETE FROM tickets WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public double getTotalRevenue() throws SQLException {
        String sql = "SELECT COALESCE(SUM(price_paid), 0) FROM tickets";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getDouble(1) : 0.0;
        }
    }

    /**
     * Checks whether the given user has ever purchased a ticket for any showtime in the given hall.
     */
    public boolean hasUserVisitedHall(int userId, int hallId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM tickets t JOIN showtimes s ON t.showtime_id = s.id " +
                     "WHERE t.user_id = ? AND s.hall_id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, hallId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /**
     * Returns the set of hall IDs for which the given user has previously purchased tickets.
     */
    public java.util.Set<Integer> findVisitedHallIds(int userId) throws SQLException {
        java.util.Set<Integer> ids = new java.util.HashSet<>();
        String sql = "SELECT DISTINCT s.hall_id FROM tickets t JOIN showtimes s ON t.showtime_id = s.id WHERE t.user_id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt(1));
            }
        }
        return ids;
    }

    private Ticket mapRow(ResultSet rs) throws SQLException {
        Ticket t = new Ticket();
        t.setId(rs.getInt("id"));
        t.setUserId(rs.getInt("user_id"));
        t.setUsername(rs.getString("username"));
        t.setUserFullName(rs.getString("user_full_name"));
        t.setUserEmail(rs.getString("user_email"));
        t.setUserStudent(rs.getInt("user_is_student") == 1);
        t.setShowtimeId(rs.getInt("showtime_id"));
        t.setMovieId(rs.getInt("movie_id"));
        t.setMovieTitle(rs.getString("movie_title"));
        t.setPosterPath(rs.getString("poster_path"));
        t.setCity(rs.getString("city"));
        t.setCinemaName(rs.getString("cinema_name"));
        t.setHallName(rs.getString("hall_name"));
        t.setHallType(rs.getString("hall_type"));
        t.setShowDate(rs.getString("show_date"));
        t.setShowTime(rs.getString("show_time"));
        t.setSeatRow(rs.getInt("seat_row"));
        t.setSeatCol(rs.getInt("seat_col"));
        t.setSeatLabel(rs.getString("seat_label"));
        t.setPricePaid(rs.getDouble("price_paid"));
        t.setPurchasedAt(rs.getString("purchased_at"));
        return t;
    }
}