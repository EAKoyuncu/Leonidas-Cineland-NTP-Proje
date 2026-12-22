package com.leonidascineland.db;

import com.leonidascineland.model.Movie;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SQL Data Access Object for Movies with aggregated engagement metrics
 * (tickets sold, review count, saved count, average user rating).
 */
public class MovieDAO implements Repository<Movie, Integer> {

    private static final String BASE_SELECT =
            "SELECT m.*, " +
            "  (SELECT COUNT(*) FROM tickets t JOIN showtimes s ON t.showtime_id = s.id WHERE s.movie_id = m.id) AS ticket_count, " +
            "  (SELECT COUNT(*) FROM reviews r WHERE r.movie_id = m.id) AS review_count, " +
            "  (SELECT COUNT(*) FROM saved_movies sm WHERE sm.movie_id = m.id) AS saved_count, " +
            "  (SELECT COALESCE(AVG(r.rating), 0) FROM reviews r WHERE r.movie_id = m.id) AS avg_user_rating " +
            "FROM movies m ";

    @Override
    public Optional<Movie> findById(Integer id) throws SQLException {
        String sql = BASE_SELECT + "WHERE m.id = ?";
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
    public List<Movie> findAll() throws SQLException {
        List<Movie> list = new ArrayList<>();
        String sql = BASE_SELECT + "ORDER BY m.id DESC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<Movie> findViralAndTopInteracted() throws SQLException {
        List<Movie> list = new ArrayList<>();
        String sql = BASE_SELECT +
                "ORDER BY (m.is_viral * 25 + ticket_count * 5 + review_count * 4 + saved_count * 3) DESC, m.base_rating DESC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<Movie> findByStatus(String status) throws SQLException {
        List<Movie> list = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE m.status = ? ORDER BY m.is_viral DESC, m.id DESC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Movie> search(String query, String statusFilter) throws SQLException {
        List<Movie> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (statusFilter != null && !statusFilter.isEmpty() && !"ALL".equals(statusFilter)) {
            sql.append("AND m.status = ? ");
            params.add(statusFilter);
        }
        if (query != null && !query.trim().isEmpty()) {
            sql.append("AND (LOWER(m.title) LIKE ? OR LOWER(m.genre) LIKE ? OR LOWER(m.description) LIKE ?) ");
            String like = "%" + query.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        sql.append("ORDER BY m.is_viral DESC, ticket_count DESC, m.id DESC");
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    @Override
    public Integer save(Movie m) throws SQLException {
        String sql = "INSERT INTO movies(title, description, genre, duration_minutes, release_date, status, poster_path, is_viral, base_rating) " +
                     "VALUES(?,?,?,?,?,?,?,?,?)";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, m.getTitle().trim());
            ps.setString(2, m.getDescription().trim());
            ps.setString(3, m.getGenre().trim());
            ps.setInt(4, m.getDurationMinutes());
            ps.setString(5, m.getReleaseDate().trim());
            ps.setString(6, m.getStatus());
            ps.setString(7, m.getPosterPath());
            ps.setInt(8, m.isViral() ? 1 : 0);
            ps.setDouble(9, m.getBaseRating());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    m.setId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public boolean update(Movie m) throws SQLException {
        String sql = "UPDATE movies SET title=?, description=?, genre=?, duration_minutes=?, release_date=?, status=?, poster_path=?, is_viral=?, base_rating=? WHERE id=?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, m.getTitle().trim());
            ps.setString(2, m.getDescription().trim());
            ps.setString(3, m.getGenre().trim());
            ps.setInt(4, m.getDurationMinutes());
            ps.setString(5, m.getReleaseDate().trim());
            ps.setString(6, m.getStatus());
            ps.setString(7, m.getPosterPath());
            ps.setInt(8, m.isViral() ? 1 : 0);
            ps.setDouble(9, m.getBaseRating());
            ps.setInt(10, m.getId());
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean deleteById(Integer id) throws SQLException {
        String sql = "DELETE FROM movies WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private Movie mapRow(ResultSet rs) throws SQLException {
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
        m.setTicketCount(rs.getInt("ticket_count"));
        m.setReviewCount(rs.getInt("review_count"));
        m.setSavedCount(rs.getInt("saved_count"));
        m.setAverageUserRating(rs.getDouble("avg_user_rating"));
        return m;
    }
}