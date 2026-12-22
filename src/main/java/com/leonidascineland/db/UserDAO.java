package com.leonidascineland.db;

import com.leonidascineland.model.AbstractUser;
import com.leonidascineland.service.PasswordUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SQL Data Access Object for User accounts (customers and admins).
 */
public class UserDAO implements Repository<AbstractUser, Integer> {

    @Override
    public Optional<AbstractUser> findById(Integer id) throws SQLException {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        }
        return Optional.empty();
    }

    public Optional<AbstractUser> findByUsername(String username) throws SQLException {
        String sql = "SELECT * FROM users WHERE LOWER(username) = LOWER(?)";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        }
        return Optional.empty();
    }

    public Optional<AbstractUser> authenticate(String usernameOrEmail, String plainPassword) throws SQLException {
        String sql = "SELECT * FROM users WHERE LOWER(username) = LOWER(?) OR LOWER(email) = LOWER(?)";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            String key = usernameOrEmail.trim();
            ps.setString(1, key);
            ps.setString(2, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    AbstractUser u = mapRow(rs);
                    if (PasswordUtil.verify(plainPassword, u.getPasswordHash())) {
                        return Optional.of(u);
                    }
                }
            }
        }
        return Optional.empty();
    }

    public boolean existsByUsernameOrEmail(String username, String email) throws SQLException {
        String sql = "SELECT COUNT(*) FROM users WHERE LOWER(username) = LOWER(?) OR LOWER(email) = LOWER(?)";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, email.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    @Override
    public List<AbstractUser> findAll() throws SQLException {
        List<AbstractUser> list = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY id ASC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    @Override
    public Integer save(AbstractUser user) throws SQLException {
        String sql = "INSERT INTO users(username, full_name, email, password_hash, role, avatar_path, is_student, student_doc_path) VALUES(?,?,?,?,?,?,?,?)";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername().trim());
            ps.setString(2, user.getFullName().trim());
            ps.setString(3, user.getEmail().trim());
            ps.setString(4, user.getPasswordHash());
            ps.setString(5, user.getRole());
            ps.setString(6, user.getAvatarPath());
            ps.setInt(7, user.isStudent() ? 1 : 0);
            if (user.getStudentDocPath() != null && !user.getStudentDocPath().isBlank()) {
                ps.setString(8, user.getStudentDocPath().trim());
            } else {
                ps.setNull(8, Types.VARCHAR);
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    user.setId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public boolean updateProfile(int userId, String newFullName, String newAvatarPath) throws SQLException {
        String sql = "UPDATE users SET full_name = ?, avatar_path = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newFullName.trim());
            ps.setString(2, newAvatarPath);
            ps.setInt(3, userId);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean deleteById(Integer id) throws SQLException {
        String sql = "DELETE FROM users WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private AbstractUser mapRow(ResultSet rs) throws SQLException {
        boolean isStudent = false;
        String studentDocPath = null;
        try {
            isStudent = rs.getInt("is_student") == 1;
            studentDocPath = rs.getString("student_doc_path");
        } catch (SQLException ignored) {
        }
        return AbstractUser.fromRole(
                rs.getInt("id"),
                rs.getString("username"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getString("role"),
                rs.getString("avatar_path"),
                isStudent,
                studentDocPath,
                rs.getString("created_at")
        );
    }
}