package com.leonidascineland.db;

import com.leonidascineland.model.HallPhoto;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SQL Data Access Object for Hall Interior Photos.
 */
public class HallPhotoDAO implements Repository<HallPhoto, Integer> {

    @Override
    public Optional<HallPhoto> findById(Integer id) throws SQLException {
        String sql = "SELECT * FROM hall_photos WHERE id = ?";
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
    public List<HallPhoto> findAll() throws SQLException {
        List<HallPhoto> list = new ArrayList<>();
        String sql = "SELECT * FROM hall_photos ORDER BY created_at DESC, id DESC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<HallPhoto> findByHallId(int hallId) throws SQLException {
        List<HallPhoto> list = new ArrayList<>();
        String sql = "SELECT * FROM hall_photos WHERE hall_id = ? ORDER BY created_at DESC, id DESC";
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
    public Integer save(HallPhoto p) throws SQLException {
        String sql = "INSERT INTO hall_photos(hall_id, photo_path, caption) VALUES(?,?,?)";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getHallId());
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
        String sql = "DELETE FROM hall_photos WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private HallPhoto mapRow(ResultSet rs) throws SQLException {
        return new HallPhoto(
                rs.getInt("id"),
                rs.getInt("hall_id"),
                rs.getString("photo_path"),
                rs.getString("caption"),
                rs.getString("created_at")
        );
    }
}