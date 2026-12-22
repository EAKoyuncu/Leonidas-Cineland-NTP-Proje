package com.leonidascineland.db;

import com.leonidascineland.model.HallReview;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SQL Data Access Object for User Hall Reviews (for halls previously visited by the user).
 */
public class HallReviewDAO implements Repository<HallReview, Integer> {

    private static final String BASE_SELECT =
            "SELECT hr.*, u.username, u.full_name AS user_full_name, u.avatar_path AS user_avatar_path, " +
            "       h.name AS hall_name, c.name AS cinema_name, c.city AS city " +
            "FROM hall_reviews hr " +
            "JOIN users u ON hr.user_id = u.id " +
            "JOIN halls h ON hr.hall_id = h.id " +
            "JOIN cinemas c ON h.cinema_id = c.id ";

    @Override
    public Optional<HallReview> findById(Integer id) throws SQLException {
        String sql = BASE_SELECT + "WHERE hr.id = ?";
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
    public List<HallReview> findAll() throws SQLException {
        List<HallReview> list = new ArrayList<>();
        String sql = BASE_SELECT + "ORDER BY hr.created_at DESC, hr.id DESC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<HallReview> findByHallId(int hallId) throws SQLException {
        List<HallReview> list = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE hr.hall_id = ? ORDER BY hr.created_at DESC, hr.id DESC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, hallId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<HallReview> findByUserId(int userId) throws SQLException {
        List<HallReview> list = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE hr.user_id = ? ORDER BY hr.created_at DESC, hr.id DESC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    public double getAverageRatingForHall(int hallId) throws SQLException {
        String sql = "SELECT COALESCE(AVG(rating), 0) FROM hall_reviews WHERE hall_id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, hallId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0.0;
            }
        }
    }

    @Override
    public Integer save(HallReview r) throws SQLException {
        String sql = "INSERT INTO hall_reviews(user_id, hall_id, rating, comment) VALUES(?,?,?,?)";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getUserId());
            ps.setInt(2, r.getHallId());
            ps.setInt(3, r.getRating());
            ps.setString(4, r.getComment().trim());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    r.setId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    @Override
    public boolean deleteById(Integer id) throws SQLException {
        String sql = "DELETE FROM hall_reviews WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private HallReview mapRow(ResultSet rs) throws SQLException {
        HallReview r = new HallReview();
        r.setId(rs.getInt("id"));
        r.setUserId(rs.getInt("user_id"));
        r.setUsername(rs.getString("username"));
        r.setUserFullName(rs.getString("user_full_name"));
        r.setUserAvatarPath(rs.getString("user_avatar_path"));
        r.setHallId(rs.getInt("hall_id"));
        r.setHallName(rs.getString("hall_name"));
        r.setCinemaName(rs.getString("cinema_name"));
        r.setCity(rs.getString("city"));
        r.setRating(rs.getInt("rating"));
        r.setComment(rs.getString("comment"));
        r.setCreatedAt(rs.getString("created_at"));
        return r;
    }
}
