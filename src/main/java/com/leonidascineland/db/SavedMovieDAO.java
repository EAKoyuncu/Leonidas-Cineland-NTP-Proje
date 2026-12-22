package com.leonidascineland.db;

import com.leonidascineland.model.Movie;
import com.leonidascineland.model.SavedMovie;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * SQL Data Access Object for User Watchlist / Saved Movies.
 */
public class SavedMovieDAO {

    public boolean isSaved(int userId, int movieId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM saved_movies WHERE user_id = ? AND movie_id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, movieId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public boolean toggleSave(int userId, int movieId) throws SQLException {
        if (isSaved(userId, movieId)) {
            remove(userId, movieId);
            return false;
        } else {
            add(userId, movieId);
            return true;
        }
    }

    public void add(int userId, int movieId) throws SQLException {
        String sql = "INSERT OR IGNORE INTO saved_movies(user_id, movie_id) VALUES(?,?)";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, movieId);
            ps.executeUpdate();
        }
    }

    public void remove(int userId, int movieId) throws SQLException {
        String sql = "DELETE FROM saved_movies WHERE user_id = ? AND movie_id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, movieId);
            ps.executeUpdate();
        }
    }

    public List<SavedMovie> findByUserId(int userId) throws SQLException {
        List<SavedMovie> list = new ArrayList<>();
        String sql =
                "SELECT sm.id AS saved_id, sm.user_id, sm.movie_id, sm.saved_at, m.* " +
                "FROM saved_movies sm JOIN movies m ON sm.movie_id = m.id " +
                "WHERE sm.user_id = ? ORDER BY sm.saved_at DESC, sm.id DESC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SavedMovie sm = new SavedMovie();
                    sm.setId(rs.getInt("saved_id"));
                    sm.setUserId(rs.getInt("user_id"));
                    sm.setMovieId(rs.getInt("movie_id"));
                    sm.setSavedAt(rs.getString("saved_at"));
                    Movie m = new Movie(
                            rs.getInt("id"),
                            rs.getString("title"),
                            rs.getString("description"),
                            rs.getString("genre"),
                            rs.getInt("duration_minutes"),
                            rs.getString("release_date"),
                            rs.getString("status"),
                            rs.getString("poster_path"),
                            rs.getInt("is_viral") == 1,
                            rs.getDouble("base_rating"),
                            rs.getString("created_at")
                    );
                    sm.setMovie(m);
                    list.add(sm);
                }
            }
        }
        return list;
    }
}
