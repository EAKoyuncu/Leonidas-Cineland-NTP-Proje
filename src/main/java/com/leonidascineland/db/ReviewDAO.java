package com.leonidascineland.db;

import com.leonidascineland.model.Review;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SQL Data Access Object for User Movie Reviews.
 */
public class ReviewDAO implements Repository<Review, Integer> {

    private static final String BASE_SELECT =
            "SELECT r.*, u.username, u.full_name AS user_full_name, u.avatar_path AS user_avatar_path, m.title AS movie_title " +
            "FROM reviews r " +
            "JOIN users u ON r.user_id = u.id " +
            "JOIN movies m ON r.movie_id = m.id ";

    @Override
    public Optional<Review> findById(Integer id) throws SQLException {
        String sql = BASE_SELECT + "WHERE r.id = ?";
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
    public List<Review> findAll() throws SQLException {
        List<Review> list = new ArrayList<>();
        String sql = BASE_SELECT + "ORDER BY r.created_at DESC, r.id DESC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<Review> findByMovieId(int movieId) throws SQLException {
        List<Review> list = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE r.movie_id = ? ORDER BY r.created_at DESC, r.id DESC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, movieId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Review> findByUserId(int userId) throws SQLException {
        List<Review> list = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE r.user_id = ? ORDER BY r.created_at DESC, r.id DESC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    @Override
    public Integer save(Review r) throws SQLException {
        String sql = "INSERT INTO reviews(user_id, movie_id, rating, comment) VALUES(?,?,?,?)";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getUserId());
            ps.setInt(2, r.getMovieId());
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
        String sql = "DELETE FROM reviews WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private Review mapRow(ResultSet rs) throws SQLException {
        Review r = new Review();
        r.setId(rs.getInt("id"));
        r.setUserId(rs.getInt("user_id"));
        r.setUsername(rs.getString("username"));
        r.setUserFullName(rs.getString("user_full_name"));
        r.setUserAvatarPath(rs.getString("user_avatar_path"));
        r.setMovieId(rs.getInt("movie_id"));
        r.setMovieTitle(rs.getString("movie_title"));
        r.setRating(rs.getInt("rating"));
        r.setComment(rs.getString("comment"));
        r.setCreatedAt(rs.getString("created_at"));
        return r;
    }
}