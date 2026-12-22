package com.leonidascineland.db;

import com.leonidascineland.model.Hall;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SQL Data Access Object for Cinema Halls / Auditoriums.
 */
public class HallDAO implements Repository<Hall, Integer> {

    private static final String BASE_SELECT =
            "SELECT h.*, c.name AS cinema_name, c.city AS city " +
            "FROM halls h JOIN cinemas c ON h.cinema_id = c.id ";

    @Override
    public Optional<Hall> findById(Integer id) throws SQLException {
        String sql = BASE_SELECT + "WHERE h.id = ?";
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
    public List<Hall> findAll() throws SQLException {
        List<Hall> list = new ArrayList<>();
        String sql = BASE_SELECT + "ORDER BY c.city ASC, c.name ASC, h.name ASC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<Hall> findByCinemaId(int cinemaId) throws SQLException {
        List<Hall> list = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE h.cinema_id = ? ORDER BY h.name ASC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cinemaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    @Override
    public Integer save(Hall h) throws SQLException {
        String sql = "INSERT INTO halls(cinema_id, name, rows_count, cols_count, hall_type) VALUES(?,?,?,?,?)";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, h.getCinemaId());
            ps.setString(2, h.getName().trim());
            ps.setInt(3, h.getRowsCount());
            ps.setInt(4, h.getColsCount());
            ps.setString(5, h.getHallType().trim());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    h.setId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    @Override
    public boolean deleteById(Integer id) throws SQLException {
        String sql = "DELETE FROM halls WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private Hall mapRow(ResultSet rs) throws SQLException {
        Hall h = new Hall(
                rs.getInt("id"),
                rs.getInt("cinema_id"),
                rs.getString("name"),
                rs.getInt("rows_count"),
                rs.getInt("cols_count"),
                rs.getString("hall_type")
        );
        h.setCinemaName(rs.getString("cinema_name"));
        h.setCity(rs.getString("city"));
        return h;
    }
}