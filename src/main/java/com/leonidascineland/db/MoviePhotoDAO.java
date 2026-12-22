package com.leonidascineland.db;

import com.leonidascineland.model.MoviePhoto;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SQL Data Access Object for Movie Scene Stills / Frames.
 */
public class MoviePhotoDAO implements Repository<MoviePhoto, Integer> {

    @Override
    public Optional<MoviePhoto> findById(Integer id) throws SQLException {
        String sql = "SELECT * FROM movie_photos WHERE id = ?";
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
    public List<MoviePhoto> findAll() throws SQLException {
        List<MoviePhoto> list = new ArrayList<>();
        String sql = "SELECT * FROM movie_photos ORDER BY created_at DESC, id DESC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<MoviePhoto> findByMovieId(int movieId) throws SQLException {
        List<MoviePhoto> list = new ArrayList<>();
        String sql = "SELECT * FROM movie_photos WHERE movie_id = ? ORDER BY created_at DESC, id DESC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, movieId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    @Override
    public Integer save(MoviePhoto p) throws SQLException {
        String sql = "INSERT INTO movie_photos(movie_id, photo_path, caption) VALUES(?,?,?)";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getMovieId());
            ps.setString(2, p.getPhotoPath());
            ps.setString(3, p.getCaption());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    p.setId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    @Override
    public boolean deleteById(Integer id) throws SQLException {
        String sql = "DELETE FROM movie_photos WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private MoviePhoto mapRow(ResultSet rs) throws SQLException {
        return new MoviePhoto(
                rs.getInt("id"),
                rs.getInt("movie_id"),
                rs.getString("photo_path"),
                rs.getString("caption"),
                rs.getString("created_at")
        );
    }
}
