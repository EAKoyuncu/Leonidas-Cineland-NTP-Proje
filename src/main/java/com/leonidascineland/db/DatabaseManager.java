package com.leonidascineland.db;

import com.leonidascineland.service.PasswordUtil;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

/**
 * Singleton SQLite JDBC DatabaseManager.
 * Handles connection creation, schema initialization, and initial realistic seed data.
 */
public final class DatabaseManager {
    private static DatabaseManager instance;
    private final String dbPath;
    private final String jdbcUrl;

    private DatabaseManager(String dbPath) {
        this.dbPath = dbPath;
        File f = new File(dbPath);
        if (f.getParentFile() != null && !f.getParentFile().exists()) {
            f.getParentFile().mkdirs();
        }
        this.jdbcUrl = "jdbc:sqlite:" + f.getAbsolutePath();
        initSchemaAndSeed();
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            String customPath = System.getProperty("leonidas.db.path", "data/leonidas_cineland.db");
            instance = new DatabaseManager(customPath);
        }
        return instance;
    }

    public Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(jdbcUrl);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    public String getDbPath() {
        return dbPath;
    }

    private void initSchemaAndSeed() {
        try (Connection conn = getConnection()) {
            runSchemaScript(conn);
            ensureUserStudentColumns(conn);
            if (isTableEmpty(conn, "users")) {
                seedInitialData(conn);
            }
            ensureRealisticHallsForEmptyCinemas(conn);
            ensureDefaultPhotosForEmptyHalls(conn);
            ensureArdahanOnly2033(conn);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize SQLite database at " + dbPath + ": " + e.getMessage(), e);
        }
    }

    /**
     * Safely migrates existing databases so users table supports student status and uploaded student certificate path.
     */
    private void ensureUserStudentColumns(Connection conn) throws SQLException {
        boolean hasIsStudent = false;
        boolean hasStudentDocPath = false;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA table_info(users)")) {
            while (rs.next()) {
                String col = rs.getString("name");
                if ("is_student".equalsIgnoreCase(col)) hasIsStudent = true;
                if ("student_doc_path".equalsIgnoreCase(col)) hasStudentDocPath = true;
            }
        }
        try (Statement st = conn.createStatement()) {
            if (!hasIsStudent) {
                st.execute("ALTER TABLE users ADD COLUMN is_student INTEGER NOT NULL DEFAULT 0");
            }
            if (!hasStudentDocPath) {
                st.execute("ALTER TABLE users ADD COLUMN student_doc_path TEXT DEFAULT NULL");
            }
        }
    }

    /**
     * Ensures cinemas in Ardahan only screen the movie "2033" by removing any other showtimes in Ardahan.
     */
    private void ensureArdahanOnly2033(Connection conn) throws SQLException {
        String check2033Sql = "SELECT COUNT(*) FROM movies WHERE TRIM(title) = '2033'";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(check2033Sql)) {
            if (!rs.next() || rs.getInt(1) == 0) {
                return;
            }
        }
        String cleanupSql =
                "DELETE FROM showtimes " +
                "WHERE hall_id IN (" +
                "    SELECT h.id FROM halls h JOIN cinemas c ON h.cinema_id = c.id " +
                "    WHERE LOWER(c.city) LIKE '%ardahan%' OR LOWER(c.name) LIKE '%ardahan%'" +
                ") AND movie_id NOT IN (" +
                "    SELECT id FROM movies WHERE TRIM(title) = '2033'" +
                ")";
        try (Statement st = conn.createStatement()) {
            st.executeUpdate(cleanupSql);
        }
    }

    /**
     * Populates realistic, city- and venue-appropriate halls & seat grids for any fixed cinema
     * that currently has zero halls, without modifying or removing existing cinemas or halls.
     */
    private void ensureRealisticHallsForEmptyCinemas(Connection conn) throws SQLException {
        String findEmptySql =
                "SELECT c.id, c.name, c.city FROM cinemas c " +
                "WHERE NOT EXISTS (SELECT 1 FROM halls h WHERE h.cinema_id = c.id) " +
                "ORDER BY c.id ASC";
        String hallSql = "INSERT INTO halls(cinema_id, name, rows_count, cols_count, hall_type) VALUES(?,?,?,?,?)";

        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(findEmptySql);
             PreparedStatement ps = conn.prepareStatement(hallSql)) {
            while (rs.next()) {
                int cinemaId = rs.getInt("id");
                String name = rs.getString("name") == null ? "" : rs.getString("name");
                String city = rs.getString("city") == null ? "" : rs.getString("city");
                String lowerName = name.toLowerCase(java.util.Locale.forLanguageTag("tr"));
                String lowerCity = city.toLowerCase(java.util.Locale.forLanguageTag("tr"));

                if (lowerName.contains("akasya")) {
                    // İstanbul Akasya AVM — flagship mega-mall with IMAX & Gold Class VIP
                    insertHall(ps, cinemaId, "Salon 1 - Akasya IMAX", 12, 16, "IMAX");
                    insertHall(ps, cinemaId, "Salon 2 - Gold Class VIP", 6, 10, "VIP");
                    insertHall(ps, cinemaId, "Salon 3 - Dolby Atmos 3D", 10, 14, "3D");
                    insertHall(ps, cinemaId, "Salon 4 - Büyük Salon", 10, 14, "2D");
                    insertHall(ps, cinemaId, "Salon 5 - Standart", 8, 12, "2D");
                    insertHall(ps, cinemaId, "Salon 6 - Butik VIP", 5, 8, "VIP");
                } else if (lowerName.contains("pelican")) {
                    // İstanbul Avcılar Pelican Mall AVM
                    insertHall(ps, cinemaId, "Salon 1 - Büyük 3D", 10, 14, "3D");
                    insertHall(ps, cinemaId, "Salon 2 - Avcılar 3D", 9, 12, "3D");
                    insertHall(ps, cinemaId, "Salon 3 - Standart", 8, 12, "2D");
                    insertHall(ps, cinemaId, "Salon 4 - Standart", 8, 11, "2D");
                    insertHall(ps, cinemaId, "Salon 5 - VIP Lounge", 5, 8, "VIP");
                } else if (lowerName.contains("ankamall")) {
                    // Ankara ANKAmall AVM — flagship capital mega-mall
                    insertHall(ps, cinemaId, "Salon 1 - Başkent IMAX", 12, 16, "IMAX");
                    insertHall(ps, cinemaId, "Salon 2 - Altın VIP", 6, 10, "VIP");
                    insertHall(ps, cinemaId, "Salon 3 - 3D Salon", 10, 14, "3D");
                    insertHall(ps, cinemaId, "Salon 4 - Büyük Salon", 9, 14, "2D");
                    insertHall(ps, cinemaId, "Salon 5 - Standart", 8, 12, "2D");
                    insertHall(ps, cinemaId, "Salon 6 - Standart", 7, 11, "2D");
                } else if (lowerName.contains("armada")) {
                    // Ankara Armada AVM — upscale Beştepe prestige mall
                    insertHall(ps, cinemaId, "Salon 1 - Armada IMAX", 10, 14, "IMAX");
                    insertHall(ps, cinemaId, "Salon 2 - Prestige VIP", 5, 9, "VIP");
                    insertHall(ps, cinemaId, "Salon 3 - 3D Salon", 9, 12, "3D");
                    insertHall(ps, cinemaId, "Salon 4 - Standart", 8, 11, "2D");
                    insertHall(ps, cinemaId, "Salon 5 - Butik Salon", 6, 10, "2D");
                } else if (lowerName.contains("arastapark")) {
                    // Kocaeli İzmit Arastapark AVM
                    insertHall(ps, cinemaId, "Salon 1 - İzmit 3D", 8, 12, "3D");
                    insertHall(ps, cinemaId, "Salon 2 - VIP Salon", 5, 8, "VIP");
                    insertHall(ps, cinemaId, "Salon 3 - Standart", 7, 11, "2D");
                    insertHall(ps, cinemaId, "Salon 4 - Standart", 6, 10, "2D");
                } else if (lowerName.contains("derince") || lowerName.contains("kipa")) {
                    // Kocaeli Derince Kipa AVM
                    insertHall(ps, cinemaId, "Salon 1 - Derince 3D", 8, 11, "3D");
                    insertHall(ps, cinemaId, "Salon 2 - Standart", 7, 10, "2D");
                    insertHall(ps, cinemaId, "Salon 3 - Standart", 6, 10, "2D");
                    insertHall(ps, cinemaId, "Salon 4 - Cep Salon", 5, 8, "2D");
                } else if (lowerName.contains("14 burda") || lowerName.contains("burda")) {
                    // Bolu 14 Burda AVM
                    insertHall(ps, cinemaId, "Salon 1 - 14 Burda 3D", 8, 12, "3D");
                    insertHall(ps, cinemaId, "Salon 2 - Konfor VIP", 5, 8, "VIP");
                    insertHall(ps, cinemaId, "Salon 3 - Standart", 7, 10, "2D");
                    insertHall(ps, cinemaId, "Salon 4 - Standart", 6, 9, "2D");
                } else if (lowerName.contains("cadde")) {
                    // Bolu Cadde AVM — central downtown boutique AVM
                    insertHall(ps, cinemaId, "Salon 1 - Cadde 3D", 7, 10, "3D");
                    insertHall(ps, cinemaId, "Salon 2 - Standart", 6, 9, "2D");
                    insertHall(ps, cinemaId, "Salon 3 - Butik Salon", 5, 8, "2D");
                } else if (lowerName.contains("suskap") || lowerCity.contains("ardahan")) {
                    // Ardahan Suskap AVM — cozy regional cinema
                    insertHall(ps, cinemaId, "Salon 1 - Merkez 3D", 6, 10, "3D");
                    insertHall(ps, cinemaId, "Salon 2 - Standart", 6, 8, "2D");
                    insertHall(ps, cinemaId, "Salon 3 - Butik Salon", 5, 8, "2D");
                } else if (lowerCity.contains("istanbul") || lowerCity.contains("ankara")) {
                    insertHall(ps, cinemaId, "Salon 1 - IMAX", 10, 14, "IMAX");
                    insertHall(ps, cinemaId, "Salon 2 - VIP", 5, 8, "VIP");
                    insertHall(ps, cinemaId, "Salon 3 - 3D", 8, 12, "3D");
                    insertHall(ps, cinemaId, "Salon 4 - Standart", 7, 11, "2D");
                } else if (lowerCity.contains("kocaeli")) {
                    insertHall(ps, cinemaId, "Salon 1 - 3D", 8, 11, "3D");
                    insertHall(ps, cinemaId, "Salon 2 - Standart", 7, 10, "2D");
                    insertHall(ps, cinemaId, "Salon 3 - Standart", 6, 9, "2D");
                } else {
                    insertHall(ps, cinemaId, "Salon 1 - 3D", 7, 10, "3D");
                    insertHall(ps, cinemaId, "Salon 2 - Standart", 6, 9, "2D");
                    insertHall(ps, cinemaId, "Salon 3 - Butik", 5, 8, "2D");
                }
            }
        }
    }

    /**
     * Ensures every auditorium/hall that currently has no interior photos receives one
     * context-appropriate interior photograph matching its hall type, name, and size.
     */
    private void ensureDefaultPhotosForEmptyHalls(Connection conn) throws SQLException {
        String findEmptyHallsSql =
                "SELECT h.id, h.cinema_id, h.name, h.hall_type, h.rows_count, h.cols_count " +
                "FROM halls h " +
                "WHERE NOT EXISTS (SELECT 1 FROM hall_photos hp WHERE hp.hall_id = h.id) " +
                "ORDER BY h.cinema_id ASC, h.id ASC";
        String insertPhotoSql = "INSERT INTO hall_photos(hall_id, photo_path, caption) VALUES(?,?,?)";

        java.util.Map<Integer, Integer> standardCountByCinema = new java.util.HashMap<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(findEmptyHallsSql);
             PreparedStatement ps = conn.prepareStatement(insertPhotoSql)) {
            while (rs.next()) {
                int hallId = rs.getInt("id");
                int cinemaId = rs.getInt("cinema_id");
                String hallName = rs.getString("name");
                String hallType = rs.getString("hall_type");
                int capacity = rs.getInt("rows_count") * rs.getInt("cols_count");

                int variant = standardCountByCinema.getOrDefault(cinemaId, 0);
                String[] photoAndCaption = resolveDefaultPhotoForHall(hallName, hallType, capacity, variant);
                if (photoAndCaption[0].contains("hall_standard_")) {
                    standardCountByCinema.put(cinemaId, variant + 1);
                }

                ps.setInt(1, hallId);
                ps.setString(2, photoAndCaption[0]);
                ps.setString(3, photoAndCaption[1]);
                ps.executeUpdate();
            }
        }
    }

    /**
     * Returns {photoResourcePath, TurkishCaption} tailored to the hall's type, name, and capacity.
     */
    public static String[] resolveDefaultPhotoForHall(String hallName, String hallType, int capacity, int variantIndex) {
        String lowerName = hallName == null ? "" : hallName.toLowerCase(java.util.Locale.forLanguageTag("tr"));
        String upperType = hallType == null ? "2D" : hallType.toUpperCase(java.util.Locale.ROOT);

        if ("IMAX".equals(upperType) || lowerName.contains("imax")) {
            return new String[]{
                    "resource:/assets/halls/hall_imax.jpg",
                    "Dev kavisli IMAX perdesi ve dik stadyum oturma düzeni"
            };
        }
        if ("VIP".equals(upperType) || lowerName.contains("vip")) {
            if (lowerName.contains("gold") || lowerName.contains("altın")
                    || lowerName.contains("prestige") || lowerName.contains("konfor")) {
                return new String[]{
                        "resource:/assets/halls/hall_vip_gold.jpg",
                        "Geniş deri yatırılabilir VIP koltuklar ve özel yan sehpalar"
                };
            }
            return new String[]{
                    "resource:/assets/halls/hall_vip_lounge.jpg",
                    "Kadife çift kişilik özel VIP lounge oturma alanı"
            };
        }
        if ("3D".equals(upperType) || lowerName.contains("3d")) {
            if (lowerName.contains("dolby") || lowerName.contains("atmos")
                    || lowerName.contains("büyük") || lowerName.contains("14 burda")
                    || lowerName.contains("izmit")) {
                return new String[]{
                        "resource:/assets/halls/hall_dolby_3d.jpg",
                        "Dolby Atmos surround ses sistemi ve yüksek parlaklıklı 3D perde"
                };
            }
            return new String[]{
                    "resource:/assets/halls/hall_3d_modern.jpg",
                    "Modern akustik panelli kademeli 3D sinema salonu"
            };
        }
        if (lowerName.contains("büyük")) {
            return new String[]{
                    "resource:/assets/halls/hall_grand_2d.jpg",
                    "Geniş kapasiteli klasik kırmızı kadife büyük salon"
            };
        }
        if (lowerName.contains("butik") || lowerName.contains("cep")) {
            return new String[]{
                    "resource:/assets/halls/hall_boutique.jpg",
                    "Ahşap akustik dokulu samimi butik gösterim salonu"
            };
        }
        if (variantIndex % 2 == 0) {
            return new String[]{
                    "resource:/assets/halls/hall_standard_red.jpg",
                    "Klasik bordo kadife koltuklu konforlu standart salon"
            };
        }
        return new String[]{
                "resource:/assets/halls/hall_standard_navy.jpg",
                "Lacivert kadife koltuklu modern standart gösterim salonu"
        };
    }

    private void runSchemaScript(Connection conn) throws SQLException {
        String sql = loadSchemaSql();
        String[] statements = sql.split(";");
        try (Statement st = conn.createStatement()) {
            for (String raw : statements) {
                String trimmed = raw.trim();
                if (!trimmed.isEmpty()) {
                    st.execute(trimmed);
                }
            }
        }
    }

    private String loadSchemaSql() {
        try (InputStream is = getClass().getResourceAsStream("/sql/schema.sql")) {
            if (is != null) {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                    return br.lines()
                            .filter(line -> !line.trim().startsWith("--"))
                            .collect(Collectors.joining("\n"));
                }
            }
        } catch (Exception ignored) {
        }
        throw new IllegalStateException("Could not load /sql/schema.sql from classpath.");
    }

    private boolean isTableEmpty(Connection conn, String tableName) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + tableName)) {
            return rs.next() && rs.getInt(1) == 0;
        }
    }

    private void seedInitialData(Connection conn) throws SQLException {
        // 1. Seed Users (Admin + Demo Customers)
        String userSql = "INSERT INTO users(username, full_name, email, password_hash, role, avatar_path) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(userSql)) {
            insertUser(ps, "admin", "Leonidas Yönetici", "admin@leonidascineland.com", PasswordUtil.hash("admin123"), "ADMIN", "resource:/assets/avatars/avatar_spartan.png");
            insertUser(ps, "ali", "Ali Demir", "ali.demir@mail.com", PasswordUtil.hash("123456"), "USER", "resource:/assets/avatars/avatar_laci.png");
            insertUser(ps, "zeynep", "Zeynep Kaya", "zeynep.kaya@mail.com", PasswordUtil.hash("123456"), "USER", "resource:/assets/avatars/avatar_efla.png");
            insertUser(ps, "mert", "Mert Yılmaz", "mert.yilmaz@mail.com", PasswordUtil.hash("123456"), "USER", "resource:/assets/avatars/avatar_gold.png");
        }

        // 2. Seed Movies (6 Now Showing + 2 Coming Soon)
        String movieSql = "INSERT INTO movies(title, description, genre, duration_minutes, release_date, status, poster_path, is_viral, base_rating) VALUES(?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(movieSql)) {
            insertMovie(ps, "300: Sparta'nın Doğuşu",
                    "Kral Leonidas ve 300 cesur Spartalı savaşçının Thermopylae geçidinde özgürlük uğruna verdiği destansı mücadeleyi beyazperdeye taşıyan nefes kesici epik başyapıt.",
                    "Aksiyon / Tarih", 132, "2026-11-20", "NOW_SHOWING",
                    "resource:/assets/posters/poster_sparta.png", 1, 9.2);

            insertMovie(ps, "Yıldızlararası Ufuk",
                    "İnsanlığın geleceğini kurtarmak için bilinmeyen bir galaksiye açılan keşif ekibi, zamanın ve yerçekiminin sınırlarında unutulmaz bir hayatta kalma sınavı verir.",
                    "Bilim Kurgu / Macera", 158, "2026-11-28", "NOW_SHOWING",
                    "resource:/assets/posters/poster_cosmos.png", 1, 9.0);

            insertMovie(ps, "İstanbul Geceleri",
                    "Boğaz'ın neon ışıkları altında kesişen üç farklı hayat, tek bir gece içinde şehrin en büyük gizemini çözmek zorunda kalır.",
                    "Gerilim / Suç", 119, "2026-12-01", "NOW_SHOWING",
                    "resource:/assets/posters/poster_istanbul.png", 1, 8.7);

            insertMovie(ps, "Kum Fırtınası: Bölüm II",
                    "Çöl gezegeninde yükselen yeni ittifaklar ve kadim kehanetler, galaksinin kaderini belirleyecek büyük savaşın kapısını aralar.",
                    "Bilim Kurgu / Dram", 164, "2026-11-14", "NOW_SHOWING",
                    "resource:/assets/posters/poster_dune.png", 1, 8.9);

            insertMovie(ps, "Gölge Samuray",
                    "Onurunu geri kazanmak için yola çıkan yalnız bir savaşçı, sisli dağ köylerinden imparatorluk sarayına uzanan soluksuz bir mücadeleye atılır.",
                    "Aksiyon / Macera", 126, "2026-11-22", "NOW_SHOWING",
                    "resource:/assets/posters/poster_shadow.png", 0, 8.4);

            insertMovie(ps, "Son Senfoni",
                    "Efsanevi bir orkestra şefinin son konseri öncesinde geçmişiyle yüzleşmesini ve müziğin birleştirici gücünü anlatan duygu yüklü bir sinema şöleni.",
                    "Dram / Müzikal", 114, "2026-12-04", "NOW_SHOWING",
                    "resource:/assets/posters/poster_melody.png", 0, 8.3);

            insertMovie(ps, "Neon 2099: Uçurum",
                    "Yapay zekanın yönettiği dev bir metropolde, kayıp bir belleğin peşine düşen dedektif gerçeklik ile simülasyon arasındaki ince çizgiyi sorgular.",
                    "Siberpunk / Bilim Kurgu", 141, "2027-01-15", "COMING_SOON",
                    "resource:/assets/posters/poster_cyber.png", 1, 8.8);

            insertMovie(ps, "Kuzey Işıkları",
                    "Kuzey kutup dairesinin büyülü gökyüzü altında kaybolan bir haritanın sırrını çözen genç kaşiflerin fantastik yolculuğu.",
                    "Macera / Fantastik", 118, "2027-02-05", "COMING_SOON",
                    "resource:/assets/posters/poster_glacier.png", 0, 8.5);
        }

        // 3. Seed Fixed Cinemas across 5 Turkish cities (Bolu, Ardahan, İstanbul, Kocaeli, Ankara)
        String cinemaSql = "INSERT INTO cinemas(name, city, address) VALUES(?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(cinemaSql)) {
            insertCinema(ps, "Leonidas Cineland Bolu Cadde AVM", "Bolu", "Tabaklar, İzzet Baysal Cd. No:19, 14100 Bolu Merkez/Bolu");
            insertCinema(ps, "Leonidas Cineland Bolu 14 Burda AVM", "Bolu", "Paşaköy, Burda Avm No:14, 14100 Bolu Merkez/Bolu");
            insertCinema(ps, "Leonidas Cineland Ardahan Suskap AVM", "Ardahan", "Halilefendi, Şehitler Cd. No:24, 75000 Ardahan Merkez/Ardahan");
            insertCinema(ps, "Leonidas Cineland İstanbul Pelican Mall AVM", "İstanbul", "Üniversite, D-100 Kuzey Yanyolu No:42, 34320 Avcılar/İstanbul");
            insertCinema(ps, "Leonidas Cineland İstanbul Akasya Avm", "İstanbul", "Acıbadem, Derin Sok. No:8, 34660 Üsküdar/İstanbul");
            insertCinema(ps, "Leonidas Cineland Kocaeli Arastapark AVM", "Kocaeli", "Yahyakaptan, Akasyalar Cd. No:24, 41000 İzmit/Kocaeli");
            insertCinema(ps, "Leonidas Cineland Kocaeli Derince Kipa Avm", "Kocaeli", "Deniz, N:2, Kipa Avm, Deniz, Ergenekon Cd., 41900 Derince/Kocaeli");
            insertCinema(ps, "Leonidas Cineland Ankara ANKAmall AVM", "Ankara", "Konya Devlet Yolu, Gazi, Mevlana Blv. No:2, 06560 Yenimahalle/Ankara");
            insertCinema(ps, "Leonidas Cineland Ankara Armada AVM", "Ankara", "Beştepe, Dumlupınar Blv. No:6, 06560 Yenimahalle/Ankara");
        }

        // 4. Populate realistic halls for all 9 fixed cinemas
        ensureRealisticHallsForEmptyCinemas(conn);
        ensureDefaultPhotosForEmptyHalls(conn);

        // 5. Seed Showtimes across today & tomorrow
        LocalDate today = LocalDate.now();
        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE;
        String d0 = today.format(fmt);
        String d1 = today.plusDays(1).format(fmt);

        String stSql = "INSERT INTO showtimes(movie_id, hall_id, show_date, show_time, ticket_price) VALUES(?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(stSql)) {
            // Movie 1: 300 Sparta'nın Doğuşu
            insertShowtime(ps, 1, 1, d0, "14:30", 260.0);
            insertShowtime(ps, 1, 1, d0, "20:00", 290.0);
            insertShowtime(ps, 1, 5, d0, "19:30", 260.0);
            insertShowtime(ps, 1, 7, d1, "18:00", 230.0);
            insertShowtime(ps, 1, 9, d1, "21:00", 250.0);

            // Movie 2: Yıldızlararası Ufuk
            insertShowtime(ps, 2, 2, d0, "17:00", 340.0);
            insertShowtime(ps, 2, 3, d0, "21:15", 220.0);
            insertShowtime(ps, 2, 5, d1, "16:30", 260.0);
            insertShowtime(ps, 2, 8, d1, "20:30", 310.0);

            // Movie 3: İstanbul Geceleri
            insertShowtime(ps, 3, 3, d0, "15:15", 210.0);
            insertShowtime(ps, 3, 4, d0, "19:00", 195.0);
            insertShowtime(ps, 3, 6, d1, "20:00", 195.0);
            insertShowtime(ps, 3, 10, d1, "18:45", 190.0);

            // Movie 4: Kum Fırtınası II
            insertShowtime(ps, 4, 1, d1, "15:00", 275.0);
            insertShowtime(ps, 4, 5, d0, "15:45", 255.0);
            insertShowtime(ps, 4, 7, d0, "21:00", 230.0);

            // Movie 5: Gölge Samuray
            insertShowtime(ps, 5, 4, d0, "16:00", 190.0);
            insertShowtime(ps, 5, 6, d0, "21:30", 195.0);
            insertShowtime(ps, 5, 9, d0, "17:30", 240.0);

            // Movie 6: Son Senfoni
            insertShowtime(ps, 6, 2, d1, "19:15", 320.0);
            insertShowtime(ps, 6, 8, d0, "18:00", 300.0);
            insertShowtime(ps, 6, 10, d0, "20:15", 185.0);
        }

        // 6. Seed Sample Tickets so Admin Occupancy & User History & Viral ranking are populated
        String tSql = "INSERT INTO tickets(user_id, showtime_id, seat_row, seat_col, seat_label, price_paid) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(tSql)) {
            insertTicket(ps, 2, 1, 2, 4, "C5", 260.0);
            insertTicket(ps, 2, 1, 2, 5, "C6", 260.0);
            insertTicket(ps, 3, 1, 3, 4, "D5", 260.0);
            insertTicket(ps, 4, 2, 3, 5, "D6", 290.0);
            insertTicket(ps, 3, 6, 2, 3, "C4", 340.0);
            insertTicket(ps, 4, 6, 2, 4, "C5", 340.0);
            insertTicket(ps, 2, 10, 1, 4, "B5", 210.0);
            insertTicket(ps, 3, 14, 4, 5, "E6", 275.0);
        }

        // 7. Seed Sample Reviews
        String rSql = "INSERT INTO reviews(user_id, movie_id, rating, comment) VALUES(?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(rSql)) {
            insertReview(ps, 2, 1, 5, "IMAX perdede inanılmaz bir atmosfer! Ses ve görsel efektler kusursuzdu.");
            insertReview(ps, 3, 1, 5, "Leonidas Cineland salonları çok rahat, film baştan sona nefes kesiciydi.");
            insertReview(ps, 4, 2, 5, "Bilim kurgu severlerin kesinlikle kaçırmaması gereken bir başyapıt.");
            insertReview(ps, 2, 3, 4, "İstanbul çekimleri harika olmuş, temposu hiç düşmüyor.");
            insertReview(ps, 3, 4, 5, "İlk filmden bile daha görkemli, müzikleri tüyler ürpertici.");
            insertReview(ps, 4, 5, 4, "Aksiyon koreografileri çok başarılı, keyifli bir akşam geçirdik.");
        }

        // 8. Seed Sample Saved Movies
        String sSql = "INSERT INTO saved_movies(user_id, movie_id) VALUES(?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sSql)) {
            insertSaved(ps, 2, 2);
            insertSaved(ps, 2, 7);
            insertSaved(ps, 3, 1);
            insertSaved(ps, 3, 8);
            insertSaved(ps, 4, 1);
            insertSaved(ps, 4, 3);
        }
    }

    private void insertUser(PreparedStatement ps, String u, String name, String email, String hash, String role, String avatar) throws SQLException {
        ps.setString(1, u); ps.setString(2, name); ps.setString(3, email);
        ps.setString(4, hash); ps.setString(5, role); ps.setString(6, avatar);
        ps.executeUpdate();
    }

    private void insertMovie(PreparedStatement ps, String title, String desc, String genre, int dur, String rel, String status, String poster, int viral, double rating) throws SQLException {
        ps.setString(1, title); ps.setString(2, desc); ps.setString(3, genre);
        ps.setInt(4, dur); ps.setString(5, rel); ps.setString(6, status);
        ps.setString(7, poster); ps.setInt(8, viral); ps.setDouble(9, rating);
        ps.executeUpdate();
    }

    private void insertCinema(PreparedStatement ps, String name, String city, String addr) throws SQLException {
        ps.setString(1, name); ps.setString(2, city); ps.setString(3, addr);
        ps.executeUpdate();
    }

    private void insertHall(PreparedStatement ps, int cinemaId, String name, int rows, int cols, String type) throws SQLException {
        ps.setInt(1, cinemaId); ps.setString(2, name); ps.setInt(3, rows);
        ps.setInt(4, cols); ps.setString(5, type);
        ps.executeUpdate();
    }

    private void insertShowtime(PreparedStatement ps, int movieId, int hallId, String date, String time, double price) throws SQLException {
        ps.setInt(1, movieId); ps.setInt(2, hallId); ps.setString(3, date);
        ps.setString(4, time); ps.setDouble(5, price);
        ps.executeUpdate();
    }

    private void insertTicket(PreparedStatement ps, int userId, int stId, int r, int c, String label, double price) throws SQLException {
        ps.setInt(1, userId); ps.setInt(2, stId); ps.setInt(3, r);
        ps.setInt(4, c); ps.setString(5, label); ps.setDouble(6, price);
        ps.executeUpdate();
    }

    private void insertReview(PreparedStatement ps, int userId, int movieId, int rating, String comment) throws SQLException {
        ps.setInt(1, userId); ps.setInt(2, movieId); ps.setInt(3, rating); ps.setString(4, comment);
        ps.executeUpdate();
    }

    private void insertSaved(PreparedStatement ps, int userId, int movieId) throws SQLException {
        ps.setInt(1, userId); ps.setInt(2, movieId);
        ps.executeUpdate();
    }
}