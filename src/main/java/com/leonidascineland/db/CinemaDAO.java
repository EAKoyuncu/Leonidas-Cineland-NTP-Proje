package com.leonidascineland.db;

import com.leonidascineland.model.Cinema;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SQL Data Access Object for Cinema complexes across cities.
 */
public class CinemaDAO implements Repository<Cinema, Integer> {

    @Override
    public Optional<Cinema> findById(Integer id) throws SQLException {
        String sql = "SELECT * FROM cinemas WHERE id = ?";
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
    public List<Cinema> findAll() throws SQLException {
        List<Cinema> list = new ArrayList<>();
        String sql = "SELECT * FROM cinemas ORDER BY city ASC, name ASC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<String> findAllCities() throws SQLException {
        List<String> cities = new ArrayList<>();
        String sql = "SELECT DISTINCT city FROM cinemas ORDER BY city ASC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) cities.add(rs.getString("city"));
        }
        return cities;
    }

    public List<Cinema> findByCity(String city) throws SQLException {
        List<Cinema> list = new ArrayList<>();
        String sql = "SELECT * FROM cinemas WHERE city = ? ORDER BY name ASC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, city);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    @Override
    public Integer save(Cinema c) throws SQLException {
        String sql = "INSERT INTO cinemas(name, city, address) VALUES(?,?,?)";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.getName().trim());
            ps.setString(2, c.getCity().trim());
            ps.setString(3, c.getAddress().trim());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    c.setId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    @Override
    public boolean deleteById(Integer id) throws SQLException {
        String sql = "DELETE FROM cinemas WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private Cinema mapRow(ResultSet rs) throws SQLException {
        return new Cinema(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("city"),
                rs.getString("address")
        );
    }
}